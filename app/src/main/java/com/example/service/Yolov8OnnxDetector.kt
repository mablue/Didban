package com.example.service

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.max
import kotlin.math.min

/**
 * Lightweight, thermally-throttled YOLOv8n ONNX detector.
 * Uses pre-allocated direct FloatBuffer + 2 CPU threads to avoid GC churn and thermal spikes.
 */
class Yolov8OnnxDetector private constructor(
    private val env: OrtEnvironment,
    private val session: OrtSession,
    private val inputName: String
) {
    private val letterboxBitmap = Bitmap.createBitmap(INPUT_SIZE, INPUT_SIZE, Bitmap.Config.ARGB_8888)
    private val letterboxCanvas = Canvas(letterboxBitmap)
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val srcRect = Rect()
    private val dstRect = Rect()
    private val pixels = IntArray(INPUT_SIZE * INPUT_SIZE)

    private val inputArray = FloatArray(3 * INPUT_SIZE * INPUT_SIZE)

    private val inputFloatBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(4 * 3 * INPUT_SIZE * INPUT_SIZE)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()

    private val inputShape = longArrayOf(1L, 3L, INPUT_SIZE.toLong(), INPUT_SIZE.toLong())

    data class DetectedObjectBox(
        val label: String,
        val confidence: Float,
        val normalizedRect: RectF
    )

    @Synchronized
    fun detect(bitmap: Bitmap, minConfidence: Float = 0.28f): List<Pair<String, Float>> {
        return detectWithBoxes(bitmap, minConfidence).map { it.label to it.confidence }
    }

    /**
     * Runs YOLOv8n inference and returns deduplicated labels plus normalized [0..1]
     * bounding boxes mapped accurately back from the 640x640 letterbox frame.
     */
    @Synchronized
    fun detectWithBoxes(
        bitmap: Bitmap,
        minConfidence: Float = 0.28f
    ): List<DetectedObjectBox> {
        val srcW = bitmap.width.coerceAtLeast(1)
        val srcH = bitmap.height.coerceAtLeast(1)
        val scale = min(INPUT_SIZE.toFloat() / srcW, INPUT_SIZE.toFloat() / srcH)
        val newW = (srcW * scale).toInt().coerceIn(1, INPUT_SIZE)
        val newH = (srcH * scale).toInt().coerceIn(1, INPUT_SIZE)
        val padLeft = (INPUT_SIZE - newW) / 2f
        val padTop = (INPUT_SIZE - newH) / 2f

        prepareLetterboxInput(bitmap, newW, newH, padLeft.toInt(), padTop.toInt())
        OnnxTensor.createTensor(env, inputFloatBuffer, inputShape).use { tensor ->
            session.run(mapOf(inputName to tensor)).use { result ->
                val outTensor = result[0] as? OnnxTensor ?: return emptyList()
                val shape = outTensor.info.shape
                val fb = outTensor.floatBuffer
                val raw = FloatArray(fb.remaining())
                fb.get(raw)
                val boxes = decodeYolov8Boxes(raw, shape, minConfidence)
                return boxes.map { box ->
                    val x1 = ((box.x1 - padLeft) / (scale * srcW)).coerceIn(0f, 1f)
                    val y1 = ((box.y1 - padTop) / (scale * srcH)).coerceIn(0f, 1f)
                    val x2 = ((box.x2 - padLeft) / (scale * srcW)).coerceIn(0f, 1f)
                    val y2 = ((box.y2 - padTop) / (scale * srcH)).coerceIn(0f, 1f)
                    DetectedObjectBox(
                        label = COCO_LABELS[box.classIndex],
                        confidence = box.confidence,
                        normalizedRect = RectF(x1, y1, x2, y2)
                    )
                }.sortedByDescending { it.confidence }
            }
        }
    }

    private fun prepareLetterboxInput(
        bitmap: Bitmap,
        newW: Int,
        newH: Int,
        padLeft: Int,
        padTop: Int
    ) {
        val srcW = bitmap.width.coerceAtLeast(1)
        val srcH = bitmap.height.coerceAtLeast(1)
        letterboxCanvas.drawColor(LETTERBOX_BG)
        srcRect.set(0, 0, srcW, srcH)
        dstRect.set(padLeft, padTop, padLeft + newW, padTop + newH)
        letterboxCanvas.drawBitmap(bitmap, srcRect, dstRect, paint)

        letterboxBitmap.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)
        packRgbPixelsToChw(pixels, inputArray, INPUT_SIZE * INPUT_SIZE)
        inputFloatBuffer.clear()
        inputFloatBuffer.put(inputArray)
        inputFloatBuffer.position(0)
    }

    fun close() {
        try {
            session.close()
        } catch (_: Exception) {
        }
        try {
            letterboxBitmap.recycle()
        } catch (_: Exception) {
        }
    }

    data class DetectionBox(
        val classIndex: Int,
        val confidence: Float,
        val x1: Float,
        val y1: Float,
        val x2: Float,
        val y2: Float
    )

    companion object {
        const val MODEL_ASSET_NAME = "yolov8n.onnx"
        private const val INPUT_SIZE = 640
        private const val INV_255 = 1f / 255f
        private const val NMS_IOU_THRESHOLD = 0.45f
        private val LETTERBOX_BG = Color.rgb(114, 114, 114)

        val COCO_LABELS = arrayOf(
            "person", "bicycle", "car", "motorcycle", "airplane", "bus", "train", "truck", "boat",
            "traffic light", "fire hydrant", "stop sign", "parking meter", "bench", "bird", "cat",
            "dog", "horse", "sheep", "cow", "elephant", "bear", "zebra", "giraffe", "backpack",
            "umbrella", "handbag", "tie", "suitcase", "frisbee", "skis", "snowboard", "sports ball",
            "kite", "baseball bat", "baseball glove", "skateboard", "surfboard", "tennis racket",
            "bottle", "wine glass", "cup", "fork", "knife", "spoon", "bowl", "banana", "apple",
            "sandwich", "orange", "broccoli", "carrot", "hot dog", "pizza", "donut", "cake",
            "chair", "couch", "potted plant", "bed", "dining table", "toilet", "tv", "laptop",
            "mouse", "remote", "keyboard", "cell phone", "microwave", "oven", "toaster", "sink",
            "refrigerator", "book", "clock", "vase", "scissors", "teddy bear", "hair drier", "toothbrush"
        )

        fun tryLoad(context: Context): Yolov8OnnxDetector? {
            return try {
                val assetExists = context.assets.list("")?.contains(MODEL_ASSET_NAME) == true
                if (!assetExists) return null

                val modelBytes = context.assets.open(MODEL_ASSET_NAME).use { it.readBytes() }
                if (modelBytes.size < 100_000) return null

                val env = OrtEnvironment.getEnvironment()
                val opts = OrtSession.SessionOptions().apply {
                    setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
                    // Restrict threads to 2 so big CPU cores stay cool and avoid thermal throttling
                    setIntraOpNumThreads(2)
                    setInterOpNumThreads(1)
                }
                val session = env.createSession(modelBytes, opts)
                val inputName = session.inputNames.firstOrNull() ?: "images"
                Yolov8OnnxDetector(env, session, inputName)
            } catch (_: Throwable) {
                null
            }
        }

        internal fun packRgbPixelsToChw(
            pixels: IntArray,
            outChw: FloatArray,
            planeSize: Int
        ) {
            val gOffset = planeSize
            val bOffset = planeSize * 2
            for (i in 0 until planeSize) {
                val px = pixels[i]
                outChw[i] = ((px ushr 16) and 0xFF) * INV_255
                outChw[gOffset + i] = ((px ushr 8) and 0xFF) * INV_255
                outChw[bOffset + i] = (px and 0xFF) * INV_255
            }
        }

        internal fun decodeYolov8Output(
            raw: FloatArray,
            shape: LongArray,
            minConfidence: Float = 0.28f
        ): List<Pair<String, Float>> {
            val kept = decodeYolov8Boxes(raw, shape, minConfidence)
            if (kept.isEmpty()) return emptyList()
            val bestByLabel = LinkedHashMap<String, Float>()
            for (box in kept) {
                val label = COCO_LABELS[box.classIndex]
                val existing = bestByLabel[label]
                if (existing == null || box.confidence > existing) {
                    bestByLabel[label] = box.confidence
                }
            }
            return bestByLabel.entries
                .sortedByDescending { it.value }
                .map { it.key to it.value }
        }

        internal fun decodeYolov8Boxes(
            raw: FloatArray,
            shape: LongArray,
            minConfidence: Float = 0.28f
        ): List<DetectionBox> {
            if (shape.size < 3) return emptyList()
            val dim1 = shape[1].toInt()
            val dim2 = shape[2].toInt()
            val expectedChannels = 4 + COCO_LABELS.size // 84

            val channelsFirst: Boolean
            val numBoxes: Int
            val channels: Int

            when {
                dim1 == expectedChannels && dim2 > 0 -> {
                    channelsFirst = true
                    channels = dim1
                    numBoxes = dim2
                }
                dim2 == expectedChannels && dim1 > 0 -> {
                    channelsFirst = false
                    channels = dim2
                    numBoxes = dim1
                }
                else -> return emptyList()
            }

            if (raw.size < channels * numBoxes) return emptyList()

            val candidates = ArrayList<DetectionBox>(32)

            for (i in 0 until numBoxes) {
                var bestClass = -1
                var bestScore = minConfidence

                if (channelsFirst) {
                    for (c in COCO_LABELS.indices) {
                        val score = raw[(4 + c) * numBoxes + i]
                        if (score > bestScore) {
                            bestScore = score
                            bestClass = c
                        }
                    }
                    if (bestClass >= 0) {
                        val cx = raw[i]
                        val cy = raw[numBoxes + i]
                        val w = raw[2 * numBoxes + i]
                        val h = raw[3 * numBoxes + i]
                        candidates.add(
                            DetectionBox(
                                classIndex = bestClass,
                                confidence = bestScore.coerceIn(0f, 1f),
                                x1 = cx - w * 0.5f,
                                y1 = cy - h * 0.5f,
                                x2 = cx + w * 0.5f,
                                y2 = cy + h * 0.5f
                            )
                        )
                    }
                } else {
                    val base = i * channels
                    for (c in COCO_LABELS.indices) {
                        val score = raw[base + 4 + c]
                        if (score > bestScore) {
                            bestScore = score
                            bestClass = c
                        }
                    }
                    if (bestClass >= 0) {
                        val cx = raw[base]
                        val cy = raw[base + 1]
                        val w = raw[base + 2]
                        val h = raw[base + 3]
                        candidates.add(
                            DetectionBox(
                                classIndex = bestClass,
                                confidence = bestScore.coerceIn(0f, 1f),
                                x1 = cx - w * 0.5f,
                                y1 = cy - h * 0.5f,
                                x2 = cx + w * 0.5f,
                                y2 = cy + h * 0.5f
                            )
                        )
                    }
                }
            }

            if (candidates.isEmpty()) return emptyList()

            // Class-wise Non-Maximum Suppression (NMS)
            candidates.sortByDescending { it.confidence }
            val kept = ArrayList<DetectionBox>(candidates.size)
            for (cand in candidates) {
                var suppressed = false
                for (prev in kept) {
                    if (prev.classIndex == cand.classIndex && computeIou(prev, cand) > NMS_IOU_THRESHOLD) {
                        suppressed = true
                        break
                    }
                }
                if (!suppressed) {
                    kept.add(cand)
                }
            }
            return kept
        }

        private fun computeIou(a: DetectionBox, b: DetectionBox): Float {
            val interX1 = max(a.x1, b.x1)
            val interY1 = max(a.y1, b.y1)
            val interX2 = min(a.x2, b.x2)
            val interY2 = min(a.y2, b.y2)
            val interW = max(0f, interX2 - interX1)
            val interH = max(0f, interY2 - interY1)
            val interArea = interW * interH
            if (interArea <= 0f) return 0f
            val areaA = max(0f, a.x2 - a.x1) * max(0f, a.y2 - a.y1)
            val areaB = max(0f, b.x2 - b.x1) * max(0f, b.y2 - b.y1)
            val union = areaA + areaB - interArea
            return if (union > 0f) interArea / union else 0f
        }
    }
}
