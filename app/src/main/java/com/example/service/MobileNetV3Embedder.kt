package com.example.service

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * On-device semantic visual embedding extractor powered by MobileNetV3-Small
 * (timm/mobilenetv3_small_100.lamb_in1k, classifier removed -> 1024-dim L2-normalized vector,
 * FP16 weights with FP32 I/O, ~3.0 MB, Apache-2.0, ~5-15 ms/crop on mobile CPU).
 *
 * Replaces fragile color/HOG histograms with real deep semantic features that recognize
 * custom user objects across changing backgrounds, angles, lighting, and distances.
 */
class MobileNetV3Embedder private constructor(
    private val env: OrtEnvironment,
    private val session: OrtSession,
    private val inputName: String
) {
    private val inputBitmap = Bitmap.createBitmap(INPUT_SIZE, INPUT_SIZE, Bitmap.Config.ARGB_8888)
    private val inputCanvas = Canvas(inputBitmap)
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
    private val srcRect = Rect()
    private val dstRect = Rect(0, 0, INPUT_SIZE, INPUT_SIZE)
    private val pixels = IntArray(INPUT_SIZE * INPUT_SIZE)
    private val inputArray = FloatArray(3 * INPUT_SIZE * INPUT_SIZE)

    private val inputFloatBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(4 * 3 * INPUT_SIZE * INPUT_SIZE)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()

    private val inputShape = longArrayOf(1L, 3L, INPUT_SIZE.toLong(), INPUT_SIZE.toLong())

    /**
     * Extracts an L2-normalized 1024-dim semantic embedding from [bitmap].
     * If [cropRect] is supplied (in pixel coords), extracts directly from that crop without allocating a copy.
     */
    @Synchronized
    fun extractEmbedding(bitmap: Bitmap, cropRect: Rect? = null): FloatArray? {
        if (bitmap.isRecycled || bitmap.width <= 1 || bitmap.height <= 1) return null
        return try {
            prepareInput(bitmap, cropRect)
            OnnxTensor.createTensor(env, inputFloatBuffer, inputShape).use { tensor ->
                session.run(mapOf(inputName to tensor)).use { result ->
                    val outTensor = result[0] as? OnnxTensor ?: return null
                    val fb = outTensor.floatBuffer
                    val size = fb.remaining()
                    if (size <= 0) return null
                    val vec = FloatArray(size)
                    fb.get(vec)
                    normalizeL2(vec)
                    vec
                }
            }
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Generates clean, semantically faithful augmented training views for a user photo
     * (no destructive heavy blur or extreme gray-triangle rotations that degrade deep centroids).
     */
    @Synchronized
    fun extractTrainingEmbeddings(sourceBitmap: Bitmap): Pair<List<String>, List<FloatArray>> {
        if (sourceBitmap.isRecycled || sourceBitmap.width <= 1 || sourceBitmap.height <= 1) {
            return emptyList<String>() to emptyList()
        }
        val names = mutableListOf<String>()
        val vectors = mutableListOf<FloatArray>()

        val w = sourceBitmap.width
        val h = sourceBitmap.height
        val baseSide = min(w, h)

        fun addCrop(name: String, frac: Float, dxFrac: Float = 0f, dyFrac: Float = 0f) {
            val side = (baseSide * frac).toInt().coerceAtLeast(16)
            val maxL = max(0, w - side)
            val maxT = max(0, h - side)
            val l = ((w - side) / 2 + (w * dxFrac).toInt()).coerceIn(0, maxL)
            val t = ((h - side) / 2 + (h * dyFrac).toInt()).coerceIn(0, maxT)
            extractEmbedding(sourceBitmap, Rect(l, t, l + side, t + side))?.let {
                names.add(name)
                vectors.add(it)
            }
        }

        // 1-3: Multi-scale center framing (strips surrounding background)
        addCrop("اصلی", 0.90f)
        addCrop("برش نزدیک", 0.68f)
        addCrop("برش خیلی نزدیک", 0.50f)

        // 4: Horizontal mirror flip
        val centerSide = (baseSide * 0.86f).toInt().coerceAtLeast(16)
        val cLeft = (w - centerSide) / 2
        val cTop = (h - centerSide) / 2
        val croppedCenter = try {
            Bitmap.createBitmap(sourceBitmap, cLeft, cTop, centerSide, centerSide)
        } catch (_: Exception) {
            null
        }

        if (croppedCenter != null) {
            try {
                // Flip
                val flipped = transformBitmap(croppedCenter, flipX = true, degrees = 0f, brightness = 1f)
                extractEmbedding(flipped)?.let { names.add("آینه‌ای"); vectors.add(it) }
                flipped.recycle()

                // Gentle rotations preserving object silhouette
                val rotNeg = transformBitmap(croppedCenter, flipX = false, degrees = -12f, brightness = 1f)
                extractEmbedding(rotNeg)?.let { names.add("چرخش ۱۲-"); vectors.add(it) }
                rotNeg.recycle()

                val rotPos = transformBitmap(croppedCenter, flipX = false, degrees = 12f, brightness = 1f)
                extractEmbedding(rotPos)?.let { names.add("چرخش ۱۲+"); vectors.add(it) }
                rotPos.recycle()

                // Lighting invariance
                val bright = transformBitmap(croppedCenter, flipX = false, degrees = 0f, brightness = 1.18f)
                extractEmbedding(bright)?.let { names.add("روشنایی بالا"); vectors.add(it) }
                bright.recycle()

                val dim = transformBitmap(croppedCenter, flipX = false, degrees = 0f, brightness = 0.80f)
                extractEmbedding(dim)?.let { names.add("کم‌نور"); vectors.add(it) }
                dim.recycle()
            } catch (_: Exception) {
            } finally {
                try {
                    croppedCenter.recycle()
                } catch (_: Exception) {
                }
            }
        }

        return names to vectors
    }

    /**
     * Fast 4-view extractor used during multi-angle burst capture (3-5 real photos).
     * Because the user already gives multiple real viewpoints, 4 clean views per shot
     * delivers stronger generalization in half the CPU time of single-photo mode.
     */
    @Synchronized
    fun extractFastAngleEmbeddings(sourceBitmap: Bitmap): Pair<List<String>, List<FloatArray>> {
        if (sourceBitmap.isRecycled || sourceBitmap.width <= 1 || sourceBitmap.height <= 1) {
            return emptyList<String>() to emptyList()
        }
        val names = mutableListOf<String>()
        val vectors = mutableListOf<FloatArray>()

        val w = sourceBitmap.width
        val h = sourceBitmap.height
        val baseSide = min(w, h)

        fun addCrop(name: String, frac: Float) {
            val side = (baseSide * frac).toInt().coerceAtLeast(16)
            val l = (w - side) / 2
            val t = (h - side) / 2
            extractEmbedding(sourceBitmap, Rect(l, t, l + side, t + side))?.let {
                names.add(name)
                vectors.add(it)
            }
        }

        // 1-2: Primary & tight center framing
        addCrop("اصلی", 0.90f)
        addCrop("برش نزدیک", 0.64f)

        // 3-4: Mirror flip & gentle brightness shift
        val centerSide = (baseSide * 0.86f).toInt().coerceAtLeast(16)
        val cLeft = (w - centerSide) / 2
        val cTop = (h - centerSide) / 2
        val croppedCenter = try {
            Bitmap.createBitmap(sourceBitmap, cLeft, cTop, centerSide, centerSide)
        } catch (_: Exception) {
            null
        }
        if (croppedCenter != null) {
            try {
                val flipped = transformBitmap(croppedCenter, flipX = true, degrees = 0f, brightness = 1f)
                extractEmbedding(flipped)?.let { names.add("آینه‌ای"); vectors.add(it) }
                flipped.recycle()

                val lit = transformBitmap(croppedCenter, flipX = false, degrees = 0f, brightness = 1.12f)
                extractEmbedding(lit)?.let { names.add("روشنایی"); vectors.add(it) }
                lit.recycle()
            } catch (_: Exception) {
            } finally {
                try {
                    croppedCenter.recycle()
                } catch (_: Exception) {
                }
            }
        }

        return names to vectors
    }

    /**
     * Fast 4-view extractor used during multi-angle burst capture (3-5 real photos).
     * Because the user already gives multiple real viewpoints, 4 clean views per shot
     * delivers stronger generalization in half the CPU time of single-photo mode.
     */
    @Synchronized
    fun extractFastAngleEmbeddings(sourceBitmap: Bitmap): Pair<List<String>, List<FloatArray>> {
        if (sourceBitmap.isRecycled || sourceBitmap.width <= 1 || sourceBitmap.height <= 1) {
            return emptyList<String>() to emptyList()
        }
        val names = mutableListOf<String>()
        val vectors = mutableListOf<FloatArray>()

        val w = sourceBitmap.width
        val h = sourceBitmap.height
        val baseSide = min(w, h)

        fun addCrop(name: String, frac: Float) {
            val side = (baseSide * frac).toInt().coerceAtLeast(16)
            val l = (w - side) / 2
            val t = (h - side) / 2
            extractEmbedding(sourceBitmap, Rect(l, t, l + side, t + side))?.let {
                names.add(name)
                vectors.add(it)
            }
        }

        // 1-2: Primary & tight center framing
        addCrop("اصلی", 0.90f)
        addCrop("برش نزدیک", 0.64f)

        // 3-4: Mirror flip & gentle brightness shift
        val centerSide = (baseSide * 0.86f).toInt().coerceAtLeast(16)
        val cLeft = (w - centerSide) / 2
        val cTop = (h - centerSide) / 2
        val croppedCenter = try {
            Bitmap.createBitmap(sourceBitmap, cLeft, cTop, centerSide, centerSide)
        } catch (_: Exception) {
            null
        }
        if (croppedCenter != null) {
            try {
                val flipped = transformBitmap(croppedCenter, flipX = true, degrees = 0f, brightness = 1f)
                extractEmbedding(flipped)?.let { names.add("آینه‌ای"); vectors.add(it) }
                flipped.recycle()

                val lit = transformBitmap(croppedCenter, flipX = false, degrees = 0f, brightness = 1.12f)
                extractEmbedding(lit)?.let { names.add("روشنایی"); vectors.add(it) }
                lit.recycle()
            } catch (_: Exception) {
            } finally {
                try {
                    croppedCenter.recycle()
                } catch (_: Exception) {
                }
            }
        }

        return names to vectors
    }

    /**
     * Extracts object-centric multi-region probe embeddings from a live camera frame:
     *  - Up to 4 strongest YOLOv8n detected bounding boxes (strips background completely!)
     *  - Center framing crops (82%, 58%, 40%) for objects YOLO doesn't have a box class for
     *  - Offset quadrant crops when YOLO found fewer than 3 boxes
     */
    @Synchronized
    fun extractLiveFrameProbes(
        frameBitmap: Bitmap,
        candidateBoxes: List<RectF> = emptyList()
    ): List<FloatArray> {
        if (frameBitmap.isRecycled || frameBitmap.width <= 1 || frameBitmap.height <= 1) {
            return emptyList()
        }
        val w = frameBitmap.width
        val h = frameBitmap.height
        val probes = ArrayList<FloatArray>(8)

        // 1. Center multi-scale crops (always cover centered handheld object!)
        val baseSide = min(w, h)
        for (frac in floatArrayOf(0.84f, 0.58f, 0.40f)) {
            val side = (baseSide * frac).toInt().coerceAtLeast(16)
            val l = (w - side) / 2
            val t = (h - side) / 2
            extractEmbedding(frameBitmap, Rect(l, t, l + side, t + side))?.let { probes.add(it) }
        }

        // 2. YOLOv8n-guided object bounding boxes (exact tight crop with +10% padding)
        for (box in candidateBoxes.take(4)) {
            val bw = (box.right - box.left) * w
            val bh = (box.bottom - box.top) * h
            if (bw < 32f || bh < 32f) continue
            val padX = bw * 0.10f
            val padY = bh * 0.10f
            val l = (box.left * w - padX).toInt().coerceIn(0, w - 1)
            val t = (box.top * h - padY).toInt().coerceIn(0, h - 1)
            val r = (box.right * w + padX).toInt().coerceIn(l + 1, w)
            val b = (box.bottom * h + padY).toInt().coerceIn(t + 1, h)
            if (r - l >= 24 && b - t >= 24) {
                extractEmbedding(frameBitmap, Rect(l, t, r, b))?.let { probes.add(it) }
            }
        }

        // 3. When few YOLO boxes exist, scan 4 overlapping quadrant crops for off-center objects
        if (candidateBoxes.size < 2) {
            val qSide = (baseSide * 0.58f).toInt().coerceAtLeast(16)
            val offsets = arrayOf(
                0f to 0f,
                1f to 0f,
                0f to 1f,
                1f to 1f
            )
            val maxL = max(0, w - qSide)
            val maxT = max(0, h - qSide)
            for ((fx, fy) in offsets) {
                val l = (maxL * fx).toInt().coerceIn(0, maxL)
                val t = (maxT * fy).toInt().coerceIn(0, maxT)
                extractEmbedding(frameBitmap, Rect(l, t, l + qSide, t + qSide))?.let { probes.add(it) }
            }
        }

        return probes
    }

    private fun prepareInput(bitmap: Bitmap, cropRect: Rect?) {
        inputCanvas.drawColor(Color.BLACK)
        if (cropRect != null) {
            srcRect.set(
                cropRect.left.coerceIn(0, bitmap.width - 1),
                cropRect.top.coerceIn(0, bitmap.height - 1),
                cropRect.right.coerceIn(1, bitmap.width),
                cropRect.bottom.coerceIn(1, bitmap.height)
            )
        } else {
            srcRect.set(0, 0, bitmap.width, bitmap.height)
        }
        inputCanvas.drawBitmap(bitmap, srcRect, dstRect, paint)
        inputBitmap.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)

        val planeSize = INPUT_SIZE * INPUT_SIZE
        val gOffset = planeSize
        val bOffset = planeSize * 2
        for (i in 0 until planeSize) {
            val px = pixels[i]
            val r = ((px ushr 16) and 0xFF) * INV_255
            val g = ((px ushr 8) and 0xFF) * INV_255
            val b = (px and 0xFF) * INV_255
            inputArray[i] = (r - MEAN_R) * INV_STD_R
            inputArray[gOffset + i] = (g - MEAN_G) * INV_STD_G
            inputArray[bOffset + i] = (b - MEAN_B) * INV_STD_B
        }

        inputFloatBuffer.clear()
        inputFloatBuffer.put(inputArray)
        inputFloatBuffer.position(0)
    }

    private fun transformBitmap(
        src: Bitmap,
        flipX: Boolean,
        degrees: Float,
        brightness: Float
    ): Bitmap {
        val w = src.width
        val h = src.height
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val m = Matrix()
        if (flipX) {
            m.postScale(-1f, 1f, w * 0.5f, h * 0.5f)
        }
        if (degrees != 0f) {
            m.postRotate(degrees, w * 0.5f, h * 0.5f)
        }
        val p = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        if (brightness != 1f) {
            val cm = android.graphics.ColorMatrix().apply {
                setScale(brightness, brightness, brightness, 1f)
            }
            p.colorFilter = android.graphics.ColorMatrixColorFilter(cm)
        }
        canvas.drawColor(Color.rgb(114, 114, 114))
        canvas.drawBitmap(src, m, p)
        return out
    }

    fun close() {
        try {
            session.close()
        } catch (_: Exception) {
        }
        try {
            inputBitmap.recycle()
        } catch (_: Exception) {
        }
    }

    companion object {
        const val MODEL_ASSET_NAME = "mobilenetv3_embedder.onnx"
        const val ENGINE_ID = "mnv3_1024"
        const val EMBEDDING_DIM = 1024
        const val DEFAULT_NEURAL_THRESHOLD = 0.56f
        const val MIN_NEURAL_THRESHOLD = 0.38f
        const val MAX_NEURAL_THRESHOLD = 0.85f

        private const val INPUT_SIZE = 224
        private const val INV_255 = 1f / 255f
        private const val MEAN_R = 0.485f
        private const val MEAN_G = 0.456f
        private const val MEAN_B = 0.406f
        private const val INV_STD_R = 1f / 0.229f
        private const val INV_STD_G = 1f / 0.224f
        private const val INV_STD_B = 1f / 0.225f

        fun normalizeL2(vec: FloatArray) {
            var sq = 0f
            for (v in vec) sq += v * v
            val norm = sqrt(sq)
            if (norm > 1e-6f) {
                val inv = 1f / norm
                for (i in vec.indices) {
                    vec[i] *= inv
                }
            }
        }

        fun tryLoad(context: Context): MobileNetV3Embedder? {
            return try {
                val assetExists = context.assets.list("")?.contains(MODEL_ASSET_NAME) == true
                if (!assetExists) return null

                val modelBytes = context.assets.open(MODEL_ASSET_NAME).use { it.readBytes() }
                if (modelBytes.size < 100_000) return null

                val env = OrtEnvironment.getEnvironment()
                val opts = OrtSession.SessionOptions().apply {
                    setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
                    setIntraOpNumThreads(2)
                    setInterOpNumThreads(1)
                }
                val session = env.createSession(modelBytes, opts)
                val inputName = session.inputNames.firstOrNull() ?: "image"
                MobileNetV3Embedder(env, session, inputName)
            } catch (_: Throwable) {
                null
            }
        }
    }
}
