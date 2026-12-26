package com.example.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.RectF
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.os.Build
import android.os.PowerManager
import android.util.Range
import android.util.Size
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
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
import java.io.ByteArrayOutputStream
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class CameraObjectAnalyzer(
    private val context: Context,
    private val customObjectDatabase: CustomObjectDatabase? = null
) {

    private var camera: Camera? = null
    private var yolov8Detector: Yolov8OnnxDetector? = null
    private var thermalListener: Any? = null

    @Volatile
    private var isTorchOn: Boolean = false

    @Volatile
    private var currentTorchMode: TorchMode = TorchMode.AUTO_DARK

    @Volatile
    private var darkFramesCount: Int = 0

    @Volatile
    private var lastAutoTorchSwitchMs: Long = 0L

    @Volatile
    var isPaused: Boolean = false

    @Volatile
    var isBurstCaptureMode: Boolean = false

    @Volatile
    var scanIntervalMs: Long = 1000L

    @Volatile
    private var thermalMultiplier: Int = 1

    @Volatile
    private var thermalForceTorchOff: Boolean = false

    @Volatile
    private var lastAnalyzedTimestampMs: Long = 0L

    private var onTorchStateChangedCallback: ((Boolean) -> Unit)? = null
    private var onTelemetryChangedCallback: ((String, Boolean) -> Unit)? = null

    @Volatile
    private var pendingTrainingCaptureCallback: ((Bitmap?) -> Unit)? = null

    private val isProcessingFrame = AtomicBoolean(false)
    private val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    fun requestNextFrameForTraining(onCaptured: (Bitmap?) -> Unit) {
        pendingTrainingCaptureCallback = onCaptured
    }

    val activeEngineLabel: String
        get() = when {
            yolov8Detector != null && customObjectDatabase?.isNeuralEngineActive == true ->
                "YOLOv8n + MobileNetV3 (آفلاین)"
            yolov8Detector != null ->
                "YOLOv8n (آفلاین و بهینه)"
            else ->
                "مدل YOLOv8n بارگذاری نشد"
        }

    fun detectCandidateBoxes(bitmap: Bitmap): List<RectF> {
        val yolo = yolov8Detector ?: return emptyList()
        return try {
            yolo.detectWithBoxes(bitmap, minConfidence = 0.28f)
                .take(4)
                .map { it.normalizedRect }
        } catch (_: Exception) {
            emptyList()
        }
    }

    val isModelLoaded: Boolean
        get() = yolov8Detector != null

    init {
        yolov8Detector = Yolov8OnnxDetector.tryLoad(context.applicationContext)
        registerThermalObserver()
    }

    @Suppress("NewApi")
    private fun registerThermalObserver() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            val listener = PowerManager.OnThermalStatusChangedListener { status ->
                when {
                    status >= PowerManager.THERMAL_STATUS_SEVERE -> {
                        thermalMultiplier = 3
                        thermalForceTorchOff = true
                        setHardwareTorch(false)
                        onTelemetryChangedCallback?.invoke(activeEngineLabel, true)
                    }
                    status >= PowerManager.THERMAL_STATUS_MODERATE -> {
                        thermalMultiplier = 2
                        thermalForceTorchOff = false
                        onTelemetryChangedCallback?.invoke(activeEngineLabel, true)
                    }
                    else -> {
                        thermalMultiplier = 1
                        thermalForceTorchOff = false
                        onTelemetryChangedCallback?.invoke(activeEngineLabel, false)
                    }
                }
            }
            pm.addThermalStatusListener(listener)
            thermalListener = listener
        } catch (_: Exception) {
        }
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun bindCamera(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView?,
        modelResolution: ModelResolutionPreset = ModelResolutionPreset.STANDARD,
        useFrontCamera: Boolean = false,
        onLabelsDetected: (List<Pair<String, Float>>, () -> ByteArray?) -> Unit,
        onTorchStateChanged: (Boolean) -> Unit = {},
        onTelemetryChanged: (String, Boolean) -> Unit = { _, _ -> },
        onError: (String) -> Unit = {}
    ) {
        onTorchStateChangedCallback = onTorchStateChanged
        onTelemetryChangedCallback = onTelemetryChanged
        onTelemetryChanged(activeEngineLabel, thermalMultiplier > 1)
        if (yolov8Detector == null) {
            onError("مدل تشخیص YOLOv8n در دسترس نیست")
        }

        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val hasBack = cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
                val hasFront = cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
                val lensFacing = when {
                    useFrontCamera && hasFront -> CameraSelector.LENS_FACING_FRONT
                    !useFrontCamera && hasBack -> CameraSelector.LENS_FACING_BACK
                    hasBack -> CameraSelector.LENS_FACING_BACK
                    hasFront -> CameraSelector.LENS_FACING_FRONT
                    else -> {
                        onError("دوربینی روی دستگاه یافت نشد")
                        return@addListener
                    }
                }
                val cameraSelector = CameraSelector.Builder()
                    .requireLensFacing(lensFacing)
                    .build()

                val lowHeatFpsRange = findLowPowerFpsRange(lensFacing)

                val resolutionSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(modelResolution.width, modelResolution.height),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                        )
                    )
                    .build()

                val analysisBuilder = ImageAnalysis.Builder()
                    .setResolutionSelector(resolutionSelector)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)

                applyThermalCamera2Hints(analysisBuilder, lowHeatFpsRange)
                val imageAnalysis = analysisBuilder.build()

                imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                    analyzeFrame(imageProxy, onLabelsDetected)
                }

                cameraProvider.unbindAll()

                camera = if (previewView != null) {
                    val previewBuilder = Preview.Builder()
                        .setResolutionSelector(resolutionSelector)
                    applyThermalCamera2Hints(previewBuilder, lowHeatFpsRange)
                    val preview = previewBuilder.build()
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

    @OptIn(ExperimentalCamera2Interop::class)
    private fun <T> applyThermalCamera2Hints(
        extensibleBuilder: androidx.camera.core.ExtendableBuilder<T>,
        fpsRange: Range<Int>?
    ) {
        try {
            val extender = Camera2Interop.Extender(extensibleBuilder)
            if (fpsRange != null) {
                // Capping sensor FPS (e.g. 8-15fps instead of 30fps) cuts camera ISP heat dramatically
                extender.setCaptureRequestOption(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, fpsRange)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                extender.setStreamUseCase(
                    CameraMetadata.SCALER_AVAILABLE_STREAM_USE_CASES_VIDEO_CALL.toLong()
                )
            }
        } catch (_: Exception) {
        }
    }

    private fun findLowPowerFpsRange(targetLensFacing: Int): Range<Int>? {
        return try {
            val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return null
            val camera2Facing = if (targetLensFacing == CameraSelector.LENS_FACING_FRONT) {
                CameraCharacteristics.LENS_FACING_FRONT
            } else {
                CameraCharacteristics.LENS_FACING_BACK
            }
            for (id in manager.cameraIdList) {
                val chars = manager.getCameraCharacteristics(id)
                if (chars.get(CameraCharacteristics.LENS_FACING) != camera2Facing) continue
                val ranges = chars.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
                    ?: continue
                // Pick the lowest-heat range that runs cleanly at 8..15 FPS
                val preferred = ranges
                    .filter { it.upper in 10..15 }
                    .minWithOrNull(compareBy<Range<Int>> { it.upper }.thenBy { it.lower })
                if (preferred != null) return preferred

                val moderate = ranges
                    .filter { it.upper <= 24 }
                    .minWithOrNull(compareBy<Range<Int>> { it.upper }.thenBy { it.lower })
                if (moderate != null) return moderate
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    fun setTorchMode(mode: TorchMode) {
        currentTorchMode = mode
        darkFramesCount = 0
        applyTorchMode(mode)
    }

    private fun applyTorchMode(mode: TorchMode) {
        if (thermalForceTorchOff) {
            setHardwareTorch(false)
            return
        }
        when (mode) {
            TorchMode.OFF -> setHardwareTorch(false)
            TorchMode.ON -> setHardwareTorch(true)
            TorchMode.AUTO_DARK -> {
                if (isPaused) setHardwareTorch(false)
            }
        }
    }

    private fun evaluateAutoDarkTorch(luminance: Double, nowMs: Long) {
        if (currentTorchMode != TorchMode.AUTO_DARK) return
        if (isPaused || thermalForceTorchOff) {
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
        val trainingCallback = pendingTrainingCaptureCallback
        val effectiveInterval = maxOf(scanIntervalMs, scanIntervalMs * thermalMultiplier)
        if (trainingCallback == null && (isPaused || isBurstCaptureMode || (now - lastAnalyzedTimestampMs) < effectiveInterval)) {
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

        if (trainingCallback != null) {
            pendingTrainingCaptureCallback = null
            var captured: Bitmap? = null
            try {
                captured = createUprightBitmap(imageProxy)
            } catch (_: Exception) {
            } finally {
                isProcessingFrame.set(false)
                imageProxy.close()
            }
            trainingCallback(captured)
            return
        }

        lastAnalyzedTimestampMs = now

        if (currentTorchMode == TorchMode.AUTO_DARK) {
            val luminance = calculateAverageLuminance(imageProxy)
            evaluateAutoDarkTorch(luminance, now)
        }

        val yolo = yolov8Detector
        val customDb = customObjectDatabase
        val runCustom = customDb != null && customDb.hasEnabledObjects()
        if (yolo == null && !runCustom) {
            isProcessingFrame.set(false)
            imageProxy.close()
            return
        }

        var upright: Bitmap? = null
        try {
            upright = createUprightBitmap(imageProxy)
            if (upright != null) {
                val yoloBoxes = if (yolo != null) {
                    yolo.detectWithBoxes(upright, minConfidence = 0.28f)
                } else {
                    emptyList()
                }
                val yoloDetections = yoloBoxes
                    .groupBy { it.label }
                    .map { (label, group) -> label to group.maxOf { it.confidence } }
                    .sortedByDescending { it.second }
                val candidateRects = yoloBoxes.take(4).map { it.normalizedRect }
                val customDetections = if (runCustom) {
                    customDb.matchFrame(upright, candidateBoxes = candidateRects)
                } else {
                    emptyList()
                }
                val combined = if (customDetections.isEmpty()) {
                    yoloDetections
                } else {
                    yoloDetections + customDetections
                }
                val safeBitmap = upright
                onLabelsDetected(combined) {
                    compressBitmapToJpeg(safeBitmap)
                }
            }
        } catch (_: Exception) {
        } finally {
            try {
                upright?.recycle()
            } catch (_: Exception) {
            }
            isProcessingFrame.set(false)
            imageProxy.close()
        }
    }

    private fun createUprightBitmap(imageProxy: ImageProxy): Bitmap? {
        return try {
            val rawBitmap = imageProxy.toBitmap()
            val rotation = imageProxy.imageInfo.rotationDegrees
            if (rotation != 0) {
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
        } catch (_: Exception) {
            null
        }
    }

    private fun compressBitmapToJpeg(bitmap: Bitmap): ByteArray? {
        return try {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                val listener = thermalListener as? PowerManager.OnThermalStatusChangedListener
                if (pm != null && listener != null) {
                    pm.removeThermalStatusListener(listener)
                }
            } catch (_: Exception) {
            }
        }
        try {
            yolov8Detector?.close()
        } catch (_: Exception) {
        }
        analysisExecutor.shutdown()
    }
}
