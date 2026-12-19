package com.example.service

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Generates augmented training views (rotations, mirror flip, crops, lighting/color shifts)
 * from 1-2 user photos and extracts compact, L2-normalized 144-dim visual prototypes
 * combining center-weighted HSV histograms, Sobel edge-orientation (HOG) descriptors,
 * and a 4x4 opponent-color spatial layout.
 *
 * Designed to run fast on mobile CPUs (~1ms per frame) with zero overheating.
 */
object CustomObjectFeatureExtractor {

    const val FEATURE_DIM = 144
    private const val DESCRIPTOR_SIZE = 64
    private const val MIN_EDGE_ENERGY = 0.018f
    private const val MIN_COLOR_STD = 0.035f

    data class AugmentationResult(
        val augmentationNames: List<String>,
        val prototypes: List<FloatArray>,
        val thumbnailBitmap: Bitmap
    )

    data class FrameProbeResult(
        val hasEnoughDetail: Boolean,
        val descriptors: List<FloatArray>
    )

    private class PixelBuffer(
        val width: Int,
        val height: Int,
        val pixels: IntArray
    )

    fun extractTrainingAugmentations(sourceBitmap: Bitmap): AugmentationResult {
        val src = bitmapToPixelBuffer(sourceBitmap)
        val baseSquare = createCenterCropScaled(src, cropFraction = 0.92f, targetSize = DESCRIPTOR_SIZE)
        val names = mutableListOf<String>()
        val prototypes = mutableListOf<FloatArray>()

        val variants = buildAugmentedBuffers(baseSquare)
        for ((name, buf) in variants) {
            val (ok, descriptor) = computeDescriptorFromPixels(buf.pixels, buf.width, buf.height)
            if (ok) {
                names.add(name)
                prototypes.add(descriptor)
            }
        }

        // Guarantee at least one prototype even if user image had soft contrast
        if (prototypes.isEmpty()) {
            val (_, fallback) = computeDescriptorFromPixels(baseSquare.pixels, baseSquare.width, baseSquare.height)
            names.add("اصلی")
            prototypes.add(fallback)
        }

        val thumbBuf = createCenterCropScaled(src, cropFraction = 0.92f, targetSize = 160)
        val thumb = Bitmap.createBitmap(thumbBuf.width, thumbBuf.height, Bitmap.Config.ARGB_8888)
        thumb.setPixels(thumbBuf.pixels, 0, thumbBuf.width, 0, 0, thumbBuf.width, thumbBuf.height)

        return AugmentationResult(
            augmentationNames = names,
            prototypes = prototypes,
            thumbnailBitmap = thumb
        )
    }

    fun extractLiveFrameProbes(frameBitmap: Bitmap): FrameProbeResult {
        val src = bitmapToPixelBuffer(frameBitmap)
        val descriptors = ArrayList<FloatArray>(3)

        // Probe 1: Center 82% (matches handheld framing best)
        val center = createCenterCropScaled(src, cropFraction = 0.82f, targetSize = DESCRIPTOR_SIZE)
        val centerStats = computeDescriptorFromPixels(center.pixels, center.width, center.height)

        if (!centerStats.first) {
            return FrameProbeResult(hasEnoughDetail = false, descriptors = emptyList())
        }
        descriptors.add(centerStats.second)

        // Probe 2: Tight center 60% (handles objects slightly farther away)
        val tight = createCenterCropScaled(src, cropFraction = 0.60f, targetSize = DESCRIPTOR_SIZE)
        descriptors.add(computeDescriptorFromPixels(tight.pixels, tight.width, tight.height).second)

        // Probe 3: Full 96% (handles close-up objects filling frame)
        val wide = createCenterCropScaled(src, cropFraction = 0.96f, targetSize = DESCRIPTOR_SIZE)
        descriptors.add(computeDescriptorFromPixels(wide.pixels, wide.width, wide.height).second)

        return FrameProbeResult(hasEnoughDetail = true, descriptors = descriptors)
    }

    fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        if (a.size != b.size || a.isEmpty()) return 0f
        var dot = 0f
        for (i in a.indices) {
            dot += a[i] * b[i]
        }
        return dot.coerceIn(-1f, 1f)
    }

    /**
     * Scores a live frame's multi-crop probe descriptors against one custom object's
     * augmented prototype bank using prototypical top-K averaging so a single noisy
     * crop doesn't cause false positives.
     */
    fun scorePrototypes(
        frameDescriptors: List<FloatArray>,
        objectPrototypes: List<FloatArray>
    ): Float {
        if (frameDescriptors.isEmpty() || objectPrototypes.isEmpty()) return 0f

        var bestProbeScore = 0f
        for (probe in frameDescriptors) {
            val topScores = FloatArray(min(3, objectPrototypes.size)) { -1f }
            for (proto in objectPrototypes) {
                val sim = cosineSimilarity(probe, proto)
                if (sim > topScores[topScores.lastIndex]) {
                    topScores[topScores.lastIndex] = sim
                    var j = topScores.lastIndex
                    while (j > 0 && topScores[j] > topScores[j - 1]) {
                        val tmp = topScores[j]
                        topScores[j] = topScores[j - 1]
                        topScores[j - 1] = tmp
                        j--
                    }
                }
            }
            var sum = 0f
            var count = 0
            for (s in topScores) {
                if (s > -0.5f) {
                    sum += s
                    count++
                }
            }
            if (count > 0) {
                val avg = sum / count
                if (avg > bestProbeScore) bestProbeScore = avg
            }
        }
        return bestProbeScore.coerceIn(0f, 1f)
    }

    private fun buildAugmentedBuffers(base: PixelBuffer): List<Pair<String, PixelBuffer>> {
        return listOf(
            "اصلی" to base,
            "چرخش ۱۲- درجه" to rotateBuffer(base, -12f),
            "چرخش ۱۲+ درجه" to rotateBuffer(base, 12f),
            "چرخش ۲۵- درجه" to rotateBuffer(base, -25f),
            "چرخش ۲۵+ درجه" to rotateBuffer(base, 25f),
            "آینه‌ای" to flipHorizontalBuffer(base),
            "برش نزدیک" to createCenterCropScaled(base, cropFraction = 0.76f, targetSize = base.width),
            "برش جابه‌جا" to createOffsetCropScaled(base, cropFraction = 0.82f, offsetXFrac = 0.07f, offsetYFrac = -0.05f, targetSize = base.width),
            "روشنایی بالا" to applyColorAdjustBuffer(base, brightness = 28f, contrast = 1.14f, warmShift = 0f),
            "روشنایی کم و گرم" to applyColorAdjustBuffer(base, brightness = -26f, contrast = 1.05f, warmShift = 16f)
        )
    }

    private fun bitmapToPixelBuffer(bitmap: Bitmap): PixelBuffer {
        val w = bitmap.width.coerceAtLeast(1)
        val h = bitmap.height.coerceAtLeast(1)
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        return PixelBuffer(w, h, pixels)
    }

    internal fun computeDescriptorFromPixels(
        pixels: IntArray,
        width: Int,
        height: Int
    ): Pair<Boolean, FloatArray> {
        val count = width * height
        if (count == 0) return false to FloatArray(FEATURE_DIM)

        val gray = FloatArray(count)
        val hsv = FloatArray(3)
        val vec = FloatArray(FEATURE_DIM)

        // Layout:
        // [0..23]   24-bin saturation-weighted Hue histogram (center Gaussian weighted)
        // [24..31]   8-bin Saturation histogram
        // [32..39]   8-bin Value histogram
        // [40..47]   8-bin contrast-normalized luminance histogram
        // [48..79]   2x2 grid x 8-bin Sobel gradient orientation histogram (HOG)
        // [80..87]   Global center-weighted 8-bin gradient orientation histogram
        // [88..95]   Edge energy stats across 2x2 quadrants + global mean/std
        // [96..143]  4x4 spatial opponent-color layout (L, a=R-G, b=0.5(R+G)-B)

        val cx = width * 0.5f
        val cy = height * 0.5f
        val invSigmaSq = 1f / (2f * (min(width, height) * 0.36f) * (min(width, height) * 0.36f))

        var lumaSum = 0f
        var lumaSqSum = 0f
        var weightSum = 0f

        for (y in 0 until height) {
            val dy = y - cy
            for (x in 0 until width) {
                val dx = x - cx
                val idx = y * width + x
                val px = pixels[idx]
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF

                val luma = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                gray[idx] = luma
                lumaSum += luma
                lumaSqSum += luma * luma

                val spatialW = exp(-(dx * dx + dy * dy) * invSigmaSq)
                weightSum += spatialW

                rgbToHsvFast(r, g, b, hsv)
                val hBin = ((hsv[0] / 360f) * 24f).toInt().coerceIn(0, 23)
                val sBin = (hsv[1] * 8f).toInt().coerceIn(0, 7)
                val vBin = (hsv[2] * 8f).toInt().coerceIn(0, 7)

                // Weight hue heavily by saturation so neutral gray/white walls don't hijack hue
                vec[hBin] += spatialW * (0.15f + 0.85f * hsv[1])
                vec[24 + sBin] += spatialW
                vec[32 + vBin] += spatialW

                // 4x4 spatial opponent-color layout
                val gx = (x * 4 / width).coerceIn(0, 3)
                val gy = (y * 4 / height).coerceIn(0, 3)
                val cellOffset = 96 + (gy * 4 + gx) * 3
                val rf = r / 255f
                val gf = g / 255f
                val bf = b / 255f
                vec[cellOffset] += luma
                vec[cellOffset + 1] += (rf - gf)
                vec[cellOffset + 2] += (0.5f * (rf + gf) - bf)
            }
        }

        val lumaMean = lumaSum / count
        val lumaVar = max(0f, lumaSqSum / count - lumaMean * lumaMean)
        val lumaStd = sqrt(lumaVar)
        val invStd = if (lumaStd > 0.01f) 1f / (2.5f * lumaStd) else 0f

        for (i in 0 until count) {
            val normL = ((gray[i] - lumaMean) * invStd + 0.5f).coerceIn(0f, 0.999f)
            val bin = (normL * 8f).toInt().coerceIn(0, 7)
            vec[40 + bin] += 1f
        }

        // Sobel gradient orientation histograms (shape/edge robustness)
        val quadEnergy = FloatArray(4)
        val quadCount = IntArray(4)
        var totalEnergy = 0f

        for (y in 1 until height - 1) {
            val qy = if (y < height / 2) 0 else 1
            for (x in 1 until width - 1) {
                val qx = if (x < width / 2) 0 else 1
                val qIdx = qy * 2 + qx

                val gx = -gray[(y - 1) * width + (x - 1)] + gray[(y - 1) * width + (x + 1)] -
                    2f * gray[y * width + (x - 1)] + 2f * gray[y * width + (x + 1)] -
                    gray[(y + 1) * width + (x - 1)] + gray[(y + 1) * width + (x + 1)]

                val gy = -gray[(y - 1) * width + (x - 1)] - 2f * gray[(y - 1) * width + x] -
                    gray[(y - 1) * width + (x + 1)] +
                    gray[(y + 1) * width + (x - 1)] + 2f * gray[(y + 1) * width + x] +
                    gray[(y + 1) * width + (x + 1)]

                val mag = sqrt(gx * gx + gy * gy)
                totalEnergy += mag
                quadEnergy[qIdx] += mag
                quadCount[qIdx]++

                var angle = atan2(gy, gx)
                if (angle < 0f) angle += PI.toFloat()
                val bin = ((angle / PI.toFloat()) * 8f).toInt().coerceIn(0, 7)
                vec[48 + qIdx * 8 + bin] += mag
                vec[80 + bin] += mag
            }
        }

        val innerCount = max(1, (width - 2) * (height - 2))
        val meanEdgeEnergy = totalEnergy / innerCount

        val hasEnoughDetail = meanEdgeEnergy >= MIN_EDGE_ENERGY || lumaStd >= MIN_COLOR_STD

        // Normalize each block independently so color, shape, and layout carry balanced weight
        normalizeSlice(vec, 0, 24, weight = 1.15f)     // Hue
        normalizeSlice(vec, 24, 8, weight = 0.50f)     // Saturation
        normalizeSlice(vec, 32, 8, weight = 0.35f)     // Value
        normalizeSlice(vec, 40, 8, weight = 0.45f)     // Normalized luma
        normalizeSlice(vec, 48, 32, weight = 1.25f)    // 2x2 HOG shape
        normalizeSlice(vec, 80, 8, weight = 0.85f)     // Global HOG shape

        for (q in 0..3) {
            vec[88 + q] = if (quadCount[q] > 0) quadEnergy[q] / quadCount[q] else 0f
        }
        vec[92] = meanEdgeEnergy
        vec[93] = lumaStd
        vec[94] = lumaMean
        vec[95] = weightSum / count
        normalizeSlice(vec, 88, 8, weight = 0.40f)

        val cellPixels = max(1f, count / 16f)
        for (c in 0 until 16) {
            val base = 96 + c * 3
            vec[base] = (vec[base] / cellPixels) - lumaMean // Mean-centered luminance layout
            vec[base + 1] /= cellPixels
            vec[base + 2] /= cellPixels
        }
        normalizeSlice(vec, 96, 48, weight = 1.05f)    // 4x4 opponent color layout

        // Final full-vector L2 normalization for fast cosine dot-product
        normalizeSlice(vec, 0, FEATURE_DIM, weight = 1f)
        return hasEnoughDetail to vec
    }

    private fun normalizeSlice(vec: FloatArray, start: Int, len: Int, weight: Float) {
        var sq = 0f
        val end = start + len
        for (i in start until end) {
            sq += vec[i] * vec[i]
        }
        val norm = sqrt(sq)
        if (norm > 1e-6f) {
            val scale = weight / norm
            for (i in start until end) {
                vec[i] *= scale
            }
        }
    }

    private fun rgbToHsvFast(rInt: Int, gInt: Int, bInt: Int, out: FloatArray) {
        val r = rInt / 255f
        val g = gInt / 255f
        val b = bInt / 255f
        val cMax = max(r, max(g, b))
        val cMin = min(r, min(g, b))
        val delta = cMax - cMin

        val h = when {
            delta < 1e-5f -> 0f
            cMax == r -> 60f * (((g - b) / delta) % 6f)
            cMax == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }
        out[0] = if (h < 0f) h + 360f else h
        out[1] = if (cMax <= 1e-5f) 0f else delta / cMax
        out[2] = cMax
    }

    private fun createCenterCropScaled(source: PixelBuffer, cropFraction: Float, targetSize: Int): PixelBuffer {
        val w = source.width.coerceAtLeast(1)
        val h = source.height.coerceAtLeast(1)
        val baseSide = min(w, h)
        val cropSide = (baseSide * cropFraction.coerceIn(0.3f, 1f)).toInt().coerceAtLeast(1)
        val left = (w - cropSide) / 2
        val top = (h - cropSide) / 2
        return cropAndScaleBilinear(source, left, top, cropSide, cropSide, targetSize)
    }

    private fun createOffsetCropScaled(
        source: PixelBuffer,
        cropFraction: Float,
        offsetXFrac: Float,
        offsetYFrac: Float,
        targetSize: Int
    ): PixelBuffer {
        val w = source.width.coerceAtLeast(1)
        val h = source.height.coerceAtLeast(1)
        val baseSide = min(w, h)
        val cropSide = (baseSide * cropFraction.coerceIn(0.3f, 1f)).toInt().coerceAtLeast(1)
        val maxLeft = max(0, w - cropSide)
        val maxTop = max(0, h - cropSide)
        val left = ((w - cropSide) / 2 + (w * offsetXFrac).toInt()).coerceIn(0, maxLeft)
        val top = ((h - cropSide) / 2 + (h * offsetYFrac).toInt()).coerceIn(0, maxTop)
        return cropAndScaleBilinear(source, left, top, cropSide, cropSide, targetSize)
    }

    private fun cropAndScaleBilinear(
        source: PixelBuffer,
        left: Int,
        top: Int,
        cropW: Int,
        cropH: Int,
        targetSize: Int
    ): PixelBuffer {
        val out = IntArray(targetSize * targetSize)
        val srcW = source.width
        val srcH = source.height
        val src = source.pixels
        val scaleX = if (targetSize > 1) (cropW - 1).coerceAtLeast(0).toFloat() / (targetSize - 1) else 0f
        val scaleY = if (targetSize > 1) (cropH - 1).coerceAtLeast(0).toFloat() / (targetSize - 1) else 0f

        for (dy in 0 until targetSize) {
            val sy = (top + dy * scaleY).coerceIn(0f, (srcH - 1).toFloat())
            val y0 = sy.toInt()
            val y1 = min(y0 + 1, srcH - 1)
            val fy = sy - y0
            val rowOffset = dy * targetSize
            val row0 = y0 * srcW
            val row1 = y1 * srcW

            for (dx in 0 until targetSize) {
                val sx = (left + dx * scaleX).coerceIn(0f, (srcW - 1).toFloat())
                val x0 = sx.toInt()
                val x1 = min(x0 + 1, srcW - 1)
                val fx = sx - x0

                val p00 = src[row0 + x0]
                val p10 = src[row0 + x1]
                val p01 = src[row1 + x0]
                val p11 = src[row1 + x1]

                out[rowOffset + dx] = bilerpArgb(p00, p10, p01, p11, fx, fy)
            }
        }
        return PixelBuffer(targetSize, targetSize, out)
    }

    private fun rotateBuffer(source: PixelBuffer, degrees: Float): PixelBuffer {
        val w = source.width
        val h = source.height
        val out = IntArray(w * h)
        val padColor = Color.rgb(114, 114, 114)
        val rad = (-degrees * PI / 180.0)
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val cx = (w - 1) * 0.5f
        val cy = (h - 1) * 0.5f
        val src = source.pixels

        for (y in 0 until h) {
            val dy = y - cy
            val rowOffset = y * w
            for (x in 0 until w) {
                val dx = x - cx
                val sx = dx * cosA - dy * sinA + cx
                val sy = dx * sinA + dy * cosA + cy
                if (sx < 0f || sx > w - 1f || sy < 0f || sy > h - 1f) {
                    out[rowOffset + x] = padColor
                } else {
                    val x0 = sx.toInt()
                    val y0 = sy.toInt()
                    val x1 = min(x0 + 1, w - 1)
                    val y1 = min(y0 + 1, h - 1)
                    val fx = sx - x0
                    val fy = sy - y0
                    out[rowOffset + x] = bilerpArgb(
                        src[y0 * w + x0],
                        src[y0 * w + x1],
                        src[y1 * w + x0],
                        src[y1 * w + x1],
                        fx,
                        fy
                    )
                }
            }
        }
        return PixelBuffer(w, h, out)
    }

    private fun flipHorizontalBuffer(source: PixelBuffer): PixelBuffer {
        val w = source.width
        val h = source.height
        val out = IntArray(w * h)
        val src = source.pixels
        for (y in 0 until h) {
            val rowOffset = y * w
            for (x in 0 until w) {
                out[rowOffset + x] = src[rowOffset + (w - 1 - x)]
            }
        }
        return PixelBuffer(w, h, out)
    }

    private fun applyColorAdjustBuffer(
        source: PixelBuffer,
        brightness: Float,
        contrast: Float,
        warmShift: Float
    ): PixelBuffer {
        val src = source.pixels
        val out = IntArray(src.size)
        val t = (-0.5f * contrast + 0.5f) * 255f + brightness
        for (i in src.indices) {
            val px = src[i]
            val r = (((px ushr 16) and 0xFF) * contrast + t + warmShift).toInt().coerceIn(0, 255)
            val g = (((px ushr 8) and 0xFF) * contrast + t).toInt().coerceIn(0, 255)
            val b = ((px and 0xFF) * contrast + t - warmShift * 0.6f).toInt().coerceIn(0, 255)
            out[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        return PixelBuffer(source.width, source.height, out)
    }

    private fun bilerpArgb(p00: Int, p10: Int, p01: Int, p11: Int, fx: Float, fy: Float): Int {
        val w00 = (1f - fx) * (1f - fy)
        val w10 = fx * (1f - fy)
        val w01 = (1f - fx) * fy
        val w11 = fx * fy

        val r = (
            ((p00 ushr 16) and 0xFF) * w00 +
                ((p10 ushr 16) and 0xFF) * w10 +
                ((p01 ushr 16) and 0xFF) * w01 +
                ((p11 ushr 16) and 0xFF) * w11
            ).toInt().coerceIn(0, 255)
        val g = (
            ((p00 ushr 8) and 0xFF) * w00 +
                ((p10 ushr 8) and 0xFF) * w10 +
                ((p01 ushr 8) and 0xFF) * w01 +
                ((p11 ushr 8) and 0xFF) * w11
            ).toInt().coerceIn(0, 255)
        val b = (
            (p00 and 0xFF) * w00 +
                (p10 and 0xFF) * w10 +
                (p01 and 0xFF) * w01 +
                (p11 and 0xFF) * w11
            ).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}
