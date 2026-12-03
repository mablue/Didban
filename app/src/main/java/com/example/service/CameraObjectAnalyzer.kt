package com.example.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Size
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.model.ModelResolutionPreset
import com.example.model.TorchMode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeler
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class CameraObjectAnalyzer(private val context: Context) {

    private var camera: Camera? = null

    @Volatile
    private var isTorchOn: Boolean = false

    @Volatile
    private var currentTorchMode: TorchMode = TorchMode.OFF

    @Volatile
    private var darkFramesCount: Int = 0

    @Volatile
    private var lastAutoTorchSwitchMs: Long = 0L

    @Volatile
    var isPaused: Boolean = false

    @Volatile
    var scanIntervalMs: Long = 1000L

    @Volatile
    private var lastAnalyzedTimestampMs: Long = 0L

    private var onTorchStateChangedCallback: ((Boolean) -> Unit)? = null

    private val isProcessingFrame = AtomicBoolean(false)
    private val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val imageLabeler: ImageLabeler

    init {
        ensureMlKitAccelerationStorage(context)
        imageLabeler = ImageLabeling.getClient(
            ImageLabelerOptions.Builder()
                .setConfidenceThreshold(0.30f)
                .build()
        )
    }

    fun bindCamera(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView?,
        modelResolution: ModelResolutionPreset = ModelResolutionPreset.STANDARD,
        onLabelsDetected: (List<Pair<String, Float>>, () -> ByteArray?) -> Unit,
        onTorchStateChanged: (Boolean) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        onTorchStateChangedCallback = onTorchStateChanged
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val cameraSelector = when {
                    cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) ->
                        CameraSelector.DEFAULT_BACK_CAMERA
                    cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) ->
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    else -> {
                        onError("دوربینی روی دستگاه یافت نشد")
                        return@addListener
                    }
                }

                val resolutionSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(modelResolution.width, modelResolution.height),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                        )
                    )
                    .build()

                val imageAnalysis = ImageAnalysis.Builder()
                    .setResolutionSelector(resolutionSelector)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                    analyzeFrame(imageProxy, onLabelsDetected)
                }

                cameraProvider.unbindAll()

                camera = if (previewView != null) {
                    val preview = Preview.Builder()
                        .setResolutionSelector(resolutionSelector)
                        .build()
                        .also { it.setSurfaceProvider(previewView.surfaceProvider) }

                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        imageAnalysis
                    )
                } else {
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        imageAnalysis
                    )
                }

                applyTorchMode(currentTorchMode)
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "خطا در راه‌اندازی دوربین")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun setTorchMode(mode: TorchMode) {
        currentTorchMode = mode
        darkFramesCount = 0
        applyTorchMode(mode)
    }

    private fun applyTorchMode(mode: TorchMode) {
        when (mode) {
            TorchMode.OFF -> setHardwareTorch(false)
            TorchMode.ON -> setHardwareTorch(true)
            TorchMode.AUTO_DARK -> {
                // Keep current state until next luminance reading, or turn off if paused
                if (isPaused) setHardwareTorch(false)
            }
        }
    }

    private fun evaluateAutoDarkTorch(luminance: Double, nowMs: Long) {
        if (currentTorchMode != TorchMode.AUTO_DARK) return
        if (isPaused) {
            setHardwareTorch(false)
            return
        }

        if (!isTorchOn) {
            if (luminance < 26.0) {
                darkFramesCount++
                if (luminance < 16.0 || darkFramesCount >= 2) {
                    darkFramesCount = 0
                    lastAutoTorchSwitchMs = nowMs
                    setHardwareTorch(true)
                }
            } else {
                darkFramesCount = 0
            }
        } else {
            // Avoid strobing: only turn off auto-torch if ambient environment becomes genuinely bright
            if (luminance > 165.0 && (nowMs - lastAutoTorchSwitchMs) > 4000L) {
                lastAutoTorchSwitchMs = nowMs
                setHardwareTorch(false)
            }
        }
    }

    private fun setHardwareTorch(enable: Boolean) {
        val cam = camera ?: run {
            if (!enable && isTorchOn) {
                isTorchOn = false
                onTorchStateChangedCallback?.invoke(false)
            }
            return
        }
        if (!cam.cameraInfo.hasFlashUnit()) {
            if (isTorchOn) {
                isTorchOn = false
                onTorchStateChangedCallback?.invoke(false)
            }
            return
        }
        if (isTorchOn != enable) {
            isTorchOn = enable
            cam.cameraControl.enableTorch(enable)
            onTorchStateChangedCallback?.invoke(enable)
        }
    }

    @OptIn(ExperimentalGetImage::class)
    private fun analyzeFrame(
        imageProxy: ImageProxy,
        onLabelsDetected: (List<Pair<String, Float>>, () -> ByteArray?) -> Unit
    ) {
        val now = System.currentTimeMillis()
        if (isPaused || (now - lastAnalyzedTimestampMs) < scanIntervalMs) {
            imageProxy.close()
            return
        }

        if (!isProcessingFrame.compareAndSet(false, true)) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            isProcessingFrame.set(false)
            imageProxy.close()
            return
        }

        lastAnalyzedTimestampMs = now

        if (currentTorchMode == TorchMode.AUTO_DARK) {
            val luminance = calculateAverageLuminance(imageProxy)
            evaluateAutoDarkTorch(luminance, now)
        }

        val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

        imageLabeler.process(inputImage)
            .addOnSuccessListener(analysisExecutor) { labels ->
                val raw = labels.map { it.text to it.confidence }
                onLabelsDetected(raw) {
                    encodeImageProxyToJpeg(imageProxy)
                }
            }
            .addOnFailureListener(analysisExecutor) {
                // Keep pipeline resilient on transient frame failure
            }
            .addOnCompleteListener(analysisExecutor) {
                isProcessingFrame.set(false)
                imageProxy.close()
            }
    }

    private fun encodeImageProxyToJpeg(imageProxy: ImageProxy): ByteArray? {
        return try {
            val rawBitmap = imageProxy.toBitmap()
            val rotation = imageProxy.imageInfo.rotationDegrees
            val uprightBitmap = if (rotation != 0) {
                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                val rotated = Bitmap.createBitmap(
                    rawBitmap,
                    0,
                    0,
                    rawBitmap.width,
                    rawBitmap.height,
                    matrix,
                    true
                )
                if (rotated != rawBitmap) {
                    rawBitmap.recycle()
                }
                rotated
            } else {
                rawBitmap
            }
            val out = ByteArrayOutputStream()
            uprightBitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            uprightBitmap.recycle()
            out.toByteArray()
        } catch (_: Exception) {
            null
        }
    }

    private fun calculateAverageLuminance(imageProxy: ImageProxy): Double {
        val yPlane = imageProxy.planes.firstOrNull() ?: return 128.0
        val buffer = yPlane.buffer
        val remaining = buffer.remaining()
        if (remaining <= 0) return 128.0

        val step = maxOf(1, remaining / 400)
        var total = 0L
        var count = 0
        var idx = 0
        while (idx < remaining) {
            total += (buffer.get(idx).toInt() and 0xFF)
            count++
            idx += step
        }
        return if (count > 0) total.toDouble() / count else 128.0
    }

    fun unbind() {
        setHardwareTorch(false)
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        if (cameraProviderFuture.isDone) {
            try {
                cameraProviderFuture.get().unbindAll()
            } catch (_: Exception) {
            }
        } else {
            cameraProviderFuture.addListener({
                try {
                    cameraProviderFuture.get().unbindAll()
                } catch (_: Exception) {
                }
            }, ContextCompat.getMainExecutor(context))
        }
    }

    fun shutdown() {
        try {
            imageLabeler.close()
        } catch (_: Exception) {
        }
        analysisExecutor.shutdown()
    }

    companion object {
        internal fun ensureMlKitAccelerationStorage(context: Context) {
            try {
                val accelDir = File(context.filesDir, "com.google.mlkit.acceleration")
                if (!accelDir.exists()) {
                    accelDir.mkdirs()
                }
                val analyticsFile = File(
                    accelDir,
                    "com.google.perception.acceleration_analytics_storage_v2."
                )
                if (!analyticsFile.exists()) {
                    analyticsFile.createNewFile()
                }
            } catch (_: Exception) {
            }
        }
    }
}
