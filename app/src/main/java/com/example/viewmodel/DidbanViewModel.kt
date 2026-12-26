package com.example.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PreferencesRepository
import com.example.model.ModelResolutionPreset
import com.example.model.ObjectCategory
import com.example.model.RecognizedItem
import com.example.model.StandbyTimeoutPreset
import com.example.model.TorchMode
import com.example.model.TtsEnginePreference
import com.example.model.TtsStatus
import com.example.model.UserPreferences
import com.example.service.BatteryOptimizationHelper
import com.example.service.CapturedStorageStats
import com.example.service.EmergencyActionManager
import com.example.service.PersianLabelDictionary
import com.example.service.PersianSpeechManager
import android.graphics.Bitmap
import android.graphics.RectF
import com.example.model.CalibrationFeedback
import com.example.model.CalibrationProbeResult
import com.example.model.CustomObjectSummary
import com.example.service.CustomObjectDatabase
import com.example.service.PhotoStorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DidbanViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application.applicationContext)
    private val speechManager = PersianSpeechManager(application.applicationContext)
    private val emergencyManager = EmergencyActionManager(application.applicationContext)
    private val photoStorageManager = PhotoStorageManager(application.applicationContext)
    val customObjectDatabase = CustomObjectDatabase(application.applicationContext)

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserPreferences()
    )

    val ttsStatus: StateFlow<TtsStatus> = speechManager.ttsStatus
    val isUsingTalkBack: StateFlow<Boolean> = speechManager.isUsingTalkBack
    val isAlarmPlaying: StateFlow<Boolean> = emergencyManager.isAlarmPlaying
    val isCallSequenceActive: StateFlow<Boolean> = emergencyManager.isCallSequenceActive
    val capturedStorageStats: StateFlow<CapturedStorageStats> = photoStorageManager.storageStats
    val customObjects: StateFlow<List<CustomObjectSummary>> = customObjectDatabase.summaries

    private val _customTrainingStatus = MutableStateFlow<String?>(null)
    val customTrainingStatus: StateFlow<String?> = _customTrainingStatus.asStateFlow()

    private val _isTrainingCustomObject = MutableStateFlow(false)
    val isTrainingCustomObject: StateFlow<Boolean> = _isTrainingCustomObject.asStateFlow()

    private val _calibrationObjectId = MutableStateFlow<String?>(null)
    val calibrationObjectId: StateFlow<String?> = _calibrationObjectId.asStateFlow()

    private val _lastCalibrationResult = MutableStateFlow<CalibrationProbeResult?>(null)
    val lastCalibrationResult: StateFlow<CalibrationProbeResult?> = _lastCalibrationResult.asStateFlow()

    private val _isCalibrationBusy = MutableStateFlow(false)
    val isCalibrationBusy: StateFlow<Boolean> = _isCalibrationBusy.asStateFlow()

    private val _hasCapturedTestFrame = MutableStateFlow(false)
    val hasCapturedTestFrame: StateFlow<Boolean> = _hasCapturedTestFrame.asStateFlow()

    private val calibrationLock = Any()
    private var lastCalibrationBitmap: Bitmap? = null
    private var lastCalibrationBoxes: List<RectF> = emptyList()

    private val _detectedItems = MutableStateFlow<List<RecognizedItem>>(emptyList())
    val detectedItems: StateFlow<List<RecognizedItem>> = _detectedItems.asStateFlow()

    private val _lastSpokenText = MutableStateFlow("")
    val lastSpokenText: StateFlow<String> = _lastSpokenText.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _isTorchOn = MutableStateFlow(false)
    val isTorchOn: StateFlow<Boolean> = _isTorchOn.asStateFlow()

    private val _useFrontCamera = MutableStateFlow(false)
    val useFrontCamera: StateFlow<Boolean> = _useFrontCamera.asStateFlow()

    private val _firstDetectionTriggered = MutableStateFlow(false)
    val firstDetectionTriggered: StateFlow<Boolean> = _firstDetectionTriggered.asStateFlow()

    private val _lastEmergencyStatus = MutableStateFlow<String?>(null)
    val lastEmergencyStatus: StateFlow<String?> = _lastEmergencyStatus.asStateFlow()

    private val _isIgnoringBatteryOptimizations = MutableStateFlow(
        BatteryOptimizationHelper.isIgnoringBatteryOptimizations(application.applicationContext)
    )
    val isIgnoringBatteryOptimizations: StateFlow<Boolean> = _isIgnoringBatteryOptimizations.asStateFlow()

    private val _activeVisionEngineLabel = MutableStateFlow("در حال آماده‌سازی بینایی...")
    val activeVisionEngineLabel: StateFlow<String> = _activeVisionEngineLabel.asStateFlow()

    private val _isThermalThrottling = MutableStateFlow(false)
    val isThermalThrottling: StateFlow<Boolean> = _isThermalThrottling.asStateFlow()

    private val _cameraError = MutableStateFlow<String?>(null)
    val cameraError: StateFlow<String?> = _cameraError.asStateFlow()

    private var lastRawLabels: List<Pair<String, Float>> = emptyList()

    @Volatile
    private var lastPhotoCaptureMs: Long = 0L

    init {
        viewModelScope.launch {
            preferences.collect { prefs ->
                speechManager.setEnginePreference(prefs.ttsEnginePreference)
                speechManager.updateSpeechRate(prefs.speechSpeed)
                speechManager.updateAutoMaxVolume(prefs.autoMaxVolume)
                reprocessLatestLabels(prefs)
            }
        }
    }

    fun onRawLabelsDetected(
        rawLabels: List<Pair<String, Float>>,
        snapshotJpegProvider: (() -> ByteArray?)? = null
    ) {
        if (_isPaused.value) return
        lastRawLabels = rawLabels

        val prefs = preferences.value
        val processed = PersianLabelDictionary.processLabels(
            rawLabels = rawLabels,
            enabledCategories = prefs.enabledCategories,
            minConfidence = prefs.confidenceThreshold,
            disabledIndividualLabels = prefs.disabledIndividualLabels
        )
        _detectedItems.value = processed

        if (prefs.capturePhotoOnDetection && processed.isNotEmpty() && snapshotJpegProvider != null) {
            val now = System.currentTimeMillis()
            if ((now - lastPhotoCaptureMs) >= 3000L) {
                val jpegBytes = snapshotJpegProvider()
                if (jpegBytes != null && jpegBytes.isNotEmpty()) {
                    lastPhotoCaptureMs = now
                    val hint = processed.first().rawLabelEn
                    viewModelScope.launch(Dispatchers.IO) {
                        photoStorageManager.saveDetectionPhoto(jpegBytes, hint)
                    }
                }
            }
        }

        val anyEmergencyEnabled = prefs.alarmOnFirstDetection ||
            prefs.smsOnFirstDetection ||
            prefs.callOnFirstDetection

        var alarmJustTriggered = false
        if (processed.isNotEmpty() && anyEmergencyEnabled && _firstDetectionTriggered.compareAndSet(false, true)) {
            val firstSummary = processed.take(2).joinToString("، ") { it.labelFa }
            val runAlarm = prefs.alarmOnFirstDetection
            val runSms = prefs.smsOnFirstDetection
            val runCall = prefs.callOnFirstDetection
            val phoneRaw = prefs.emergencyPhoneNumber

            if (runAlarm) {
                emergencyManager.triggerLoudAlarm()
                alarmJustTriggered = true
            }

            viewModelScope.launch {
                val statusMessages = mutableListOf<String>()
                if (runAlarm) {
                    statusMessages.add("آلارم بلند فعال شد")
                }
                if (runSms) {
                    val smsResult = kotlinx.coroutines.withContext(Dispatchers.IO) {
                        emergencyManager.sendDirectSmsToAll(
                            rawPhoneNumbers = phoneRaw,
                            detectedSummary = firstSummary
                        )
                    }
                    statusMessages.add(smsResult.second)
                }
                if (runCall) {
                    val (_, callStatus) = emergencyManager.placeSequentialCall(
                        rawPhoneNumbers = phoneRaw,
                        onStatusUpdate = { liveCallMsg ->
                            _lastEmergencyStatus.value = liveCallMsg
                        }
                    )
                    statusMessages.add(callStatus)
                }
                if (statusMessages.isNotEmpty()) {
                    _lastEmergencyStatus.value = statusMessages.joinToString(" • ")
                }
            }
        }

        val displayPersian = PersianLabelDictionary.buildSpeechText(
            items = processed,
            maxLabelsToSpeak = prefs.maxLabelsToSpeak,
            useFinglish = false
        )

        if (displayPersian.isNotBlank()) {
            _lastSpokenText.value = displayPersian
            val useFinglish = ttsStatus.value == TtsStatus.PERSIAN_MISSING_DATA && prefs.allowEnglishFallback
            val spokenPayload = if (useFinglish) {
                PersianLabelDictionary.buildSpeechText(
                    items = processed,
                    maxLabelsToSpeak = prefs.maxLabelsToSpeak,
                    useFinglish = true
                )
            } else {
                displayPersian
            }
            if (prefs.speechEnabled && !alarmJustTriggered) {
                speechManager.speakText(
                    text = spokenPayload,
                    allowEnglishFallback = prefs.allowEnglishFallback,
                    forceRepeat = false
                )
            }
        }
    }

    private fun reprocessLatestLabels(prefs: UserPreferences) {
        if (lastRawLabels.isEmpty()) return
        val processed = PersianLabelDictionary.processLabels(
            rawLabels = lastRawLabels,
            enabledCategories = prefs.enabledCategories,
            minConfidence = prefs.confidenceThreshold,
            disabledIndividualLabels = prefs.disabledIndividualLabels
        )
        _detectedItems.value = processed
    }

    fun togglePause() {
        val pausedNow = !_isPaused.value
        _isPaused.value = pausedNow
        val fallback = preferences.value.allowEnglishFallback
        if (pausedNow) {
            speechManager.stop()
            if (preferences.value.speechEnabled) {
                speechManager.speakText(
                    text = "متوقف شد",
                    allowEnglishFallback = fallback,
                    forceRepeat = true
                )
            }
        } else if (preferences.value.speechEnabled) {
            speechManager.speakText(
                text = "تشخیص فعال شد",
                allowEnglishFallback = fallback,
                forceRepeat = true
            )
        }
    }

    fun toggleCameraLens() {
        val nextFront = !_useFrontCamera.value
        _useFrontCamera.value = nextFront
        if (nextFront) {
            _isTorchOn.value = false
        }
        val prefs = preferences.value
        if (prefs.speechEnabled) {
            val msg = if (nextFront) "دوربین سلفی" else "دوربین اصلی"
            val useFinglish = ttsStatus.value == TtsStatus.PERSIAN_MISSING_DATA && prefs.allowEnglishFallback
            val payload = if (useFinglish) PersianLabelDictionary.persianToFinglish(msg) else msg
            speechManager.speakText(
                text = payload,
                allowEnglishFallback = prefs.allowEnglishFallback,
                forceRepeat = true
            )
        }
    }

    fun speakCurrentImmediately() {
        val prefs = preferences.value
        if (!prefs.speechEnabled) return
        if (prefs.enabledCategories.isEmpty()) {
            speechManager.speakText(
                text = "هیچ دسته‌ای فعال نیست",
                allowEnglishFallback = prefs.allowEnglishFallback,
                forceRepeat = true
            )
            return
        }

        val items = _detectedItems.value
        val displayPersian = PersianLabelDictionary.buildSpeechText(
            items = items,
            maxLabelsToSpeak = prefs.maxLabelsToSpeak,
            useFinglish = false
        )

        if (displayPersian.isNotBlank()) {
            _lastSpokenText.value = displayPersian
            val useFinglish = ttsStatus.value == TtsStatus.PERSIAN_MISSING_DATA && prefs.allowEnglishFallback
            val spokenPayload = if (useFinglish) {
                PersianLabelDictionary.buildSpeechText(
                    items = items,
                    maxLabelsToSpeak = prefs.maxLabelsToSpeak,
                    useFinglish = true
                )
            } else {
                displayPersian
            }
            speechManager.speakText(
                text = spokenPayload,
                allowEnglishFallback = prefs.allowEnglishFallback,
                forceRepeat = true
            )
        }
    }

    fun speakSingleLabel(labelFa: String) {
        val prefs = preferences.value
        val clean = labelFa.trim()
        if (clean.isEmpty()) return
        _lastSpokenText.value = clean
        if (!prefs.speechEnabled) return
        val useFinglish = ttsStatus.value == TtsStatus.PERSIAN_MISSING_DATA && prefs.allowEnglishFallback
        val payload = if (useFinglish) {
            PersianLabelDictionary.persianToFinglish(clean)
        } else {
            clean
        }
        speechManager.speakText(
            text = payload,
            allowEnglishFallback = prefs.allowEnglishFallback,
            forceRepeat = true
        )
    }

    fun updateVisionTelemetry(engineLabel: String, thermalThrottling: Boolean) {
        _activeVisionEngineLabel.value = engineLabel
        _isThermalThrottling.value = thermalThrottling
    }

    fun updateCameraError(message: String?) {
        _cameraError.value = message
    }

    fun trainCustomObjectFromBitmap(
        labelFa: String,
        bitmap: Bitmap,
        targetId: String? = null
    ) {
        val cleanName = labelFa.trim()
        if (cleanName.isBlank()) {
            _customTrainingStatus.value = "ابتدا یک نام فارسی برای شیء وارد کنید"
            try {
                bitmap.recycle()
            } catch (_: Exception) {
            }
            return
        }

        _isTrainingCustomObject.value = true
        _customTrainingStatus.value = if (customObjectDatabase.isNeuralEngineActive) {
            "در حال استخراج ویژگی‌های عصبی و ساخت نمونه‌های چندزاویه..."
        } else {
            "در حال ساخت نمونه‌های چرخیده‌شده، برش‌خورده و تغییر نور..."
        }

        viewModelScope.launch(Dispatchers.Default) {
            val result = try {
                customObjectDatabase.trainFromPhoto(
                    labelFa = cleanName,
                    photo = bitmap,
                    targetId = targetId
                )
            } catch (_: Exception) {
                null
            } finally {
                try {
                    bitmap.recycle()
                } catch (_: Exception) {
                }
            }

            if (result != null) {
                val (summary, augNames) = result
                // Ensure CUSTOM category is enabled so the newly trained object is immediately detectable
                if (ObjectCategory.CUSTOM !in preferences.value.enabledCategories) {
                    prefsRepo.setEnabledCategories(preferences.value.enabledCategories + ObjectCategory.CUSTOM)
                }
                _customTrainingStatus.value =
                    "«${summary.labelFa}» با ${summary.sourcePhotoCount} عکس و ${summary.augmentedSampleCount} نمونه آموزشی (${augNames.size} زاویه و نور جدید) ذخیره شد. حالا تست کنیم!"
                _lastCalibrationResult.value = null
                _calibrationObjectId.value = summary.id
                if (preferences.value.speechEnabled) {
                    speechManager.speakText(
                        text = "${summary.labelFa} ذخیره شد. حالا جلوی دوربین بگیر تا تست کنیم",
                        allowEnglishFallback = preferences.value.allowEnglishFallback,
                        forceRepeat = true
                    )
                }
            } else {
                _customTrainingStatus.value = "خطا در پردازش عکس برای آموزش شیء"
            }
            _isTrainingCustomObject.value = false
        }
    }

    fun speakShortCue(messageFa: String) {
        val prefs = preferences.value
        val clean = messageFa.trim()
        if (clean.isEmpty() || !prefs.speechEnabled) return
        val useFinglish = ttsStatus.value == TtsStatus.PERSIAN_MISSING_DATA && prefs.allowEnglishFallback
        val payload = if (useFinglish) PersianLabelDictionary.persianToFinglish(clean) else clean
        speechManager.speakText(
            text = payload,
            allowEnglishFallback = prefs.allowEnglishFallback,
            forceRepeat = true
        )
    }

    fun trainCustomObjectFromBitmaps(
        labelFa: String,
        bitmaps: List<Bitmap>,
        targetId: String? = null,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val cleanName = labelFa.trim()
        if (cleanName.isBlank() || bitmaps.isEmpty()) {
            bitmaps.forEach {
                try {
                    it.recycle()
                } catch (_: Exception) {
                }
            }
            onComplete(false)
            return
        }

        _isTrainingCustomObject.value = true
        _customTrainingStatus.value = "در حال ذخیره «$cleanName»..."

        viewModelScope.launch(Dispatchers.Default) {
            val result = try {
                customObjectDatabase.trainFromPhotosBatch(
                    labelFa = cleanName,
                    photos = bitmaps,
                    targetId = targetId
                )
            } catch (_: Exception) {
                null
            } finally {
                bitmaps.forEach { bmp ->
                    try {
                        bmp.recycle()
                    } catch (_: Exception) {
                    }
                }
            }

            if (result != null) {
                val (summary, _) = result
                if (ObjectCategory.CUSTOM !in preferences.value.enabledCategories) {
                    prefsRepo.setEnabledCategories(preferences.value.enabledCategories + ObjectCategory.CUSTOM)
                }
                val doneMsg = "«${summary.labelFa}» با ${summary.sourcePhotoCount} عکس آماده شد"
                _customTrainingStatus.value = doneMsg
                speakShortCue("${summary.labelFa} ذخیره شد")
                _isTrainingCustomObject.value = false
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    onComplete(true)
                }
            } else {
                _customTrainingStatus.value = "خطا در ذخیره عکس‌ها، دوباره امتحان کنید"
                speakShortCue("ذخیره نشد، دوباره امتحان کنید")
                _isTrainingCustomObject.value = false
                kotlinx.coroutines.withContext(Dispatchers.Main) {
                    onComplete(false)
                }
            }
        }
    }

    fun notifyCaptureFailed() {
        val msg = "عکس گرفته نشد، دوباره امتحان کنید"
        _customTrainingStatus.value = msg
        if (preferences.value.speechEnabled) {
            val prefs = preferences.value
            val useFinglish = ttsStatus.value == TtsStatus.PERSIAN_MISSING_DATA && prefs.allowEnglishFallback
            val payload = if (useFinglish) PersianLabelDictionary.persianToFinglish(msg) else msg
            speechManager.speakText(
                text = payload,
                allowEnglishFallback = prefs.allowEnglishFallback,
                forceRepeat = true
            )
        }
    }

    fun setCustomObjectEnabled(id: String, enabled: Boolean, announce: Boolean = false) {
        val targetLabel = customObjects.value.firstOrNull { it.id == id }?.labelFa
        viewModelScope.launch(Dispatchers.IO) {
            customObjectDatabase.setEnabled(id, enabled)
            if (enabled && ObjectCategory.CUSTOM !in preferences.value.enabledCategories) {
                prefsRepo.setEnabledCategories(preferences.value.enabledCategories + ObjectCategory.CUSTOM)
            }
        }
        if (announce && !targetLabel.isNullOrBlank() && preferences.value.speechEnabled) {
            val prefs = preferences.value
            val msg = if (enabled) "$targetLabel روشن شد" else "$targetLabel خاموش شد"
            val useFinglish = ttsStatus.value == TtsStatus.PERSIAN_MISSING_DATA && prefs.allowEnglishFallback
            val payload = if (useFinglish) PersianLabelDictionary.persianToFinglish(msg) else msg
            speechManager.speakText(
                text = payload,
                allowEnglishFallback = prefs.allowEnglishFallback,
                forceRepeat = true
            )
        }
    }

    fun renameCustomObject(id: String, newLabelFa: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = customObjectDatabase.renameObject(id, newLabelFa)
            if (ok) {
                _customTrainingStatus.value = "نام شیء به «${newLabelFa.trim()}» تغییر کرد"
            }
        }
    }

    fun setCustomObjectThreshold(id: String, threshold: Float) {
        viewModelScope.launch(Dispatchers.IO) {
            customObjectDatabase.setObjectThreshold(id, threshold)
        }
    }

    fun deleteCustomObjectPhoto(objectId: String, photoId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = customObjectDatabase.deletePhotoFromObject(objectId, photoId)
            _customTrainingStatus.value = if (ok) {
                "عکس انتخاب‌شده حذف شد و نمونه‌های آموزشی به‌روزرسانی شدند"
            } else {
                "حداقل ۱ عکس باید باقی بماند. برای حذف کامل شیء از دکمه سطل زباله استفاده کنید."
            }
        }
    }

    fun resetCustomObjectCalibration(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            customObjectDatabase.resetObjectCalibration(id)
            _lastCalibrationResult.value = null
            _customTrainingStatus.value = "تنظیمات و حافظه اشتباهات به حالت پیش‌فرض برگشت"
        }
    }

    fun deleteCustomObject(id: String) {
        if (_calibrationObjectId.value == id) {
            dismissCalibration()
        }
        viewModelScope.launch(Dispatchers.IO) {
            customObjectDatabase.deleteObject(id)
        }
        _customTrainingStatus.value = "شیء انتخاب‌شده از دیتابیس حذف شد"
    }

    fun openCalibrationFor(objectId: String) {
        replaceLastCalibrationBitmap(null)
        _lastCalibrationResult.value = null
        _calibrationObjectId.value = objectId
    }

    fun dismissCalibration() {
        replaceLastCalibrationBitmap(null)
        _lastCalibrationResult.value = null
        _calibrationObjectId.value = null
    }

    fun evaluateCustomObjectFrame(
        objectId: String,
        frameBitmap: Bitmap,
        candidateBoxes: List<RectF> = emptyList()
    ) {
        _isCalibrationBusy.value = true
        val copy = try {
            frameBitmap.copy(Bitmap.Config.ARGB_8888, false)
        } catch (_: Exception) {
            null
        }
        replaceLastCalibrationBitmap(copy, candidateBoxes)
        try {
            frameBitmap.recycle()
        } catch (_: Exception) {
        }

        viewModelScope.launch(Dispatchers.Default) {
            val (safeCopy, boxes) = synchronized(calibrationLock) {
                val bmpCopy = lastCalibrationBitmap?.let { bmp ->
                    if (!bmp.isRecycled) bmp.copy(Bitmap.Config.ARGB_8888, false) else null
                }
                bmpCopy to lastCalibrationBoxes
            }
            val result = try {
                safeCopy?.let { customObjectDatabase.evaluateLiveFrame(objectId, it, boxes) }
            } finally {
                try {
                    safeCopy?.recycle()
                } catch (_: Exception) {
                }
            }
            _lastCalibrationResult.value = result
            _isCalibrationBusy.value = false
            if (result != null && preferences.value.speechEnabled) {
                val msg = if (result.matched) {
                    "${result.objectLabelFa} تشخیص داده شد"
                } else {
                    "${result.objectLabelFa} تشخیص داده نشد"
                }
                speechManager.speakText(
                    text = msg,
                    allowEnglishFallback = preferences.value.allowEnglishFallback,
                    forceRepeat = true
                )
            }
        }
    }

    fun captureAndRejectFalsePositiveFrame(
        objectId: String,
        frameBitmap: Bitmap,
        candidateBoxes: List<RectF> = emptyList()
    ) {
        _isCalibrationBusy.value = true
        val copy = try {
            frameBitmap.copy(Bitmap.Config.ARGB_8888, false)
        } catch (_: Exception) {
            null
        }
        replaceLastCalibrationBitmap(copy, candidateBoxes)
        try {
            frameBitmap.recycle()
        } catch (_: Exception) {
        }
        submitCalibrationFeedback(objectId, CalibrationFeedback.FALSE_POSITIVE)
    }

    fun submitCalibrationFeedback(
        objectId: String,
        feedback: CalibrationFeedback
    ) {
        _isCalibrationBusy.value = true
        viewModelScope.launch(Dispatchers.Default) {
            val (safeCopy, boxes) = synchronized(calibrationLock) {
                val bmpCopy = lastCalibrationBitmap?.let { bmp ->
                    if (!bmp.isRecycled) bmp.copy(Bitmap.Config.ARGB_8888, false) else null
                }
                bmpCopy to lastCalibrationBoxes
            }
            val result = try {
                customObjectDatabase.applyCalibrationFeedback(
                    objectId = objectId,
                    feedback = feedback,
                    frameBitmap = safeCopy,
                    candidateBoxes = boxes
                )
            } finally {
                try {
                    safeCopy?.recycle()
                } catch (_: Exception) {
                }
            }
            if (result != null) {
                _lastCalibrationResult.value = result
                _customTrainingStatus.value = result.explanationFa
                if (preferences.value.speechEnabled) {
                    val speakMsg = when (feedback) {
                        CalibrationFeedback.CONFIRMED_GOOD -> "عالی، تایید شد"
                        CalibrationFeedback.FALSE_POSITIVE -> "اشتباه ثبت شد و حساسیت دقیق‌تر شد"
                        CalibrationFeedback.MISSED_DETECTION -> "حساسیت راحت‌تر شد"
                    }
                    speechManager.speakText(
                        text = speakMsg,
                        allowEnglishFallback = preferences.value.allowEnglishFallback,
                        forceRepeat = true
                    )
                }
            }
            _isCalibrationBusy.value = false
        }
    }

    fun trainFromLastTestFrame(objectId: String, labelFa: String) {
        val safeCopy = synchronized(calibrationLock) {
            lastCalibrationBitmap?.let { bmp ->
                if (!bmp.isRecycled) bmp.copy(Bitmap.Config.ARGB_8888, false) else null
            }
        } ?: return
        trainCustomObjectFromBitmap(labelFa = labelFa, bitmap = safeCopy, targetId = objectId)
    }

    private fun replaceLastCalibrationBitmap(
        newBitmap: Bitmap?,
        newBoxes: List<RectF> = emptyList()
    ) {
        val old = synchronized(calibrationLock) {
            val prev = lastCalibrationBitmap
            lastCalibrationBitmap = newBitmap
            lastCalibrationBoxes = newBoxes
            _hasCapturedTestFrame.value = newBitmap != null
            prev
        }
        if (old != null && old !== newBitmap) {
            try {
                old.recycle()
            } catch (_: Exception) {
            }
        }
    }

    fun clearCustomTrainingStatus() {
        _customTrainingStatus.value = null
    }

    fun setSpeechEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setSpeechEnabled(enabled)
        }
        if (!enabled) {
            speechManager.stop()
        } else {
            speechManager.speakText(
                text = "گویش صوتی فعال شد",
                allowEnglishFallback = preferences.value.allowEnglishFallback,
                forceRepeat = true
            )
        }
    }

    fun toggleCategory(category: ObjectCategory, announce: Boolean = false) {
        val current = preferences.value.enabledCategories
        val willEnable = category !in current
        val updated = if (willEnable) {
            current + category
        } else {
            current - category
        }
        viewModelScope.launch {
            prefsRepo.setEnabledCategories(updated)
        }
        if (announce && preferences.value.speechEnabled) {
            val prefs = preferences.value
            val msg = if (willEnable) "${category.shortTitleFa} روشن شد" else "${category.shortTitleFa} خاموش شد"
            val useFinglish = ttsStatus.value == TtsStatus.PERSIAN_MISSING_DATA && prefs.allowEnglishFallback
            val payload = if (useFinglish) PersianLabelDictionary.persianToFinglish(msg) else msg
            speechManager.speakText(
                text = payload,
                allowEnglishFallback = prefs.allowEnglishFallback,
                forceRepeat = true
            )
        }
    }

    fun enableAllCategories() {
        viewModelScope.launch {
            prefsRepo.setEnabledCategories(ObjectCategory.entries.toSet())
            prefsRepo.setDisabledIndividualLabels(emptySet())
        }
    }

    fun toggleIndividualLabel(category: ObjectCategory, labelFa: String) {
        val currentDisabled = preferences.value.disabledIndividualLabels
        val currentEnabledCats = preferences.value.enabledCategories
        val updatedDisabled = if (labelFa in currentDisabled) {
            currentDisabled - labelFa
        } else {
            currentDisabled + labelFa
        }
        viewModelScope.launch {
            if (category !in currentEnabledCats && labelFa in currentDisabled) {
                prefsRepo.setEnabledCategories(currentEnabledCats + category)
            }
            prefsRepo.setDisabledIndividualLabels(updatedDisabled)
        }
    }

    fun setCategoryIndividualLabels(category: ObjectCategory, enableAll: Boolean) {
        val categoryLabels = PersianLabelDictionary.getDistinctLabelsByCategory(category).toSet()
        val currentDisabled = preferences.value.disabledIndividualLabels
        val updatedDisabled = if (enableAll) {
            currentDisabled - categoryLabels
        } else {
            currentDisabled + categoryLabels
        }
        viewModelScope.launch {
            prefsRepo.setDisabledIndividualLabels(updatedDisabled)
            if (enableAll && category !in preferences.value.enabledCategories) {
                prefsRepo.setEnabledCategories(preferences.value.enabledCategories + category)
            }
        }
    }

    fun setSpeechSpeed(speed: Float, testAfterUpdate: Boolean = false) {
        val clamped = speed.coerceIn(0.6f, 2.5f)
        speechManager.updateSpeechRate(clamped)
        viewModelScope.launch {
            prefsRepo.setSpeechSpeed(clamped)
        }
        if (testAfterUpdate) {
            speechManager.speakText(
                text = "تست سرعت گفتار دیدبان",
                allowEnglishFallback = preferences.value.allowEnglishFallback,
                forceRepeat = true
            )
        }
    }

    fun setConfidenceThreshold(threshold: Float) {
        viewModelScope.launch {
            prefsRepo.setConfidenceThreshold(threshold)
        }
    }

    fun setScanIntervalMs(intervalMs: Long) {
        viewModelScope.launch {
            prefsRepo.setScanIntervalMs(intervalMs)
        }
    }

    fun setMaxLabelsToSpeak(count: Int) {
        viewModelScope.launch {
            prefsRepo.setMaxLabelsToSpeak(count)
        }
    }

    fun setModelResolution(resolution: ModelResolutionPreset) {
        viewModelScope.launch {
            prefsRepo.setModelResolution(resolution)
        }
    }

    fun resetModelSettings() {
        viewModelScope.launch {
            prefsRepo.resetModelSettings()
        }
        if (preferences.value.speechEnabled) {
            speechManager.speakText(
                text = "تنظیمات مدل به حالت پیش‌فرض بازگشت",
                allowEnglishFallback = preferences.value.allowEnglishFallback,
                forceRepeat = true
            )
        }
    }

    fun setAlarmOnFirstDetection(enabled: Boolean) {
        if (enabled) {
            _firstDetectionTriggered.value = false
        } else {
            emergencyManager.stopAlarm()
        }
        viewModelScope.launch {
            prefsRepo.setAlarmOnFirstDetection(enabled)
        }
    }

    fun setSmsOnFirstDetection(enabled: Boolean) {
        if (enabled) {
            _firstDetectionTriggered.value = false
        }
        viewModelScope.launch {
            prefsRepo.setSmsOnFirstDetection(enabled)
        }
    }

    fun setCallOnFirstDetection(enabled: Boolean) {
        if (enabled) {
            _firstDetectionTriggered.value = false
        } else {
            emergencyManager.stopCallSequence()
        }
        viewModelScope.launch {
            prefsRepo.setCallOnFirstDetection(enabled)
        }
    }

    fun setEmergencyPhoneNumber(number: String) {
        viewModelScope.launch {
            prefsRepo.setEmergencyPhoneNumber(number)
        }
    }

    fun stopAlarm() {
        emergencyManager.stopAlarm()
    }

    fun stopCallSequence() {
        emergencyManager.stopCallSequence()
        _lastEmergencyStatus.value = "تماس زنجیره‌ای متوقف شد"
    }

    fun rearmFirstDetectionTrigger() {
        emergencyManager.stopAlarm()
        emergencyManager.stopCallSequence()
        _firstDetectionTriggered.value = false
        _lastEmergencyStatus.value = null
        if (preferences.value.speechEnabled) {
            speechManager.speakText(
                text = "هشدار اولین تشخیص دوباره آماده شد",
                allowEnglishFallback = preferences.value.allowEnglishFallback,
                forceRepeat = true
            )
        }
    }

    fun toggleBatterySaver(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setBatterySaverHidePreview(enabled)
        }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setKeepScreenOn(enabled)
        }
        if (preferences.value.speechEnabled) {
            val msg = if (enabled) {
                "روشن نگه داشتن صفحه با حالت استندبای فعال شد"
            } else {
                "روشن نگه داشتن دائمی صفحه غیرفعال شد"
            }
            speechManager.speakText(msg, allowEnglishFallback = preferences.value.allowEnglishFallback, forceRepeat = true)
        }
    }

    fun setStandbyTimeout(timeout: StandbyTimeoutPreset) {
        viewModelScope.launch {
            prefsRepo.setStandbyTimeout(timeout)
        }
        if (preferences.value.speechEnabled) {
            speechManager.speakText(
                text = "زمان استندبای: ${timeout.titleFa}",
                allowEnglishFallback = preferences.value.allowEnglishFallback,
                forceRepeat = true
            )
        }
    }

    fun refreshBatteryOptimizationStatus() {
        _isIgnoringBatteryOptimizations.value =
            BatteryOptimizationHelper.isIgnoringBatteryOptimizations(getApplication())
    }

    fun setCapturePhotoOnDetection(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setCapturePhotoOnDetection(enabled)
        }
        if (enabled && preferences.value.speechEnabled) {
            speechManager.speakText(
                text = "ذخیره خودکار عکس هنگام تشخیص فعال شد",
                allowEnglishFallback = preferences.value.allowEnglishFallback,
                forceRepeat = true
            )
        }
    }

    fun clearCapturedPhotos() {
        viewModelScope.launch(Dispatchers.IO) {
            photoStorageManager.clearAllCapturedPhotos()
        }
        if (preferences.value.speechEnabled) {
            speechManager.speakText(
                text = "عکس‌های ذخیره‌شده پاک شدند",
                allowEnglishFallback = preferences.value.allowEnglishFallback,
                forceRepeat = true
            )
        }
    }

    fun toggleAutoMaxVolume(enabled: Boolean) {
        speechManager.updateAutoMaxVolume(enabled)
        viewModelScope.launch {
            prefsRepo.setAutoMaxVolume(enabled)
        }
    }

    fun toggleEnglishFallback(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAllowEnglishFallback(enabled)
        }
    }

    fun setTorchMode(mode: TorchMode, speakConfirmation: Boolean = true) {
        viewModelScope.launch {
            prefsRepo.setTorchMode(mode)
        }
        if (speakConfirmation && preferences.value.speechEnabled) {
            val msg = when (mode) {
                TorchMode.OFF -> "فلش خاموش"
                TorchMode.AUTO_DARK -> "فلش خودکار"
                TorchMode.ON -> "فلش روشن"
            }
            speechManager.speakText(msg, allowEnglishFallback = preferences.value.allowEnglishFallback, forceRepeat = true)
        }
    }

    fun cycleTorchMode() {
        val next = when (preferences.value.torchMode) {
            TorchMode.AUTO_DARK -> TorchMode.ON
            TorchMode.ON -> TorchMode.OFF
            TorchMode.OFF -> TorchMode.AUTO_DARK
        }
        setTorchMode(next, speakConfirmation = true)
    }

    fun setTorchState(on: Boolean) {
        _isTorchOn.value = on
    }

    fun setTtsEnginePreference(engine: TtsEnginePreference) {
        speechManager.setEnginePreference(engine)
        viewModelScope.launch {
            prefsRepo.setTtsEnginePreference(engine)
        }
        if (preferences.value.speechEnabled) {
            val msg = when (engine) {
                TtsEnginePreference.TALKBACK_AUTO -> if (speechManager.isTalkBackActive()) {
                    "هماهنگ با تاک‌بک فعال شد"
                } else {
                    "حالت خودکار تاک‌بک و فارسی داخلی فعال شد"
                }
                TtsEnginePreference.ESPEAK_EMBEDDED -> "موتور داخلی فارسی فعال شد"
                TtsEnginePreference.ANDROID_SYSTEM -> "موتور گفتار سیستم اندروید انتخاب شد"
            }
            speechManager.speakText(msg, allowEnglishFallback = preferences.value.allowEnglishFallback, forceRepeat = true)
        }
    }

    fun refreshTtsEngine() {
        speechManager.refreshEngine()
    }

    fun createInstallTtsDataIntent(): Intent = speechManager.createInstallTtsDataIntent()

    fun createTtsSettingsIntent(): Intent = speechManager.createTtsSettingsIntent()

    override fun onCleared() {
        super.onCleared()
        replaceLastCalibrationBitmap(null)
        customObjectDatabase.close()
        emergencyManager.stopAlarm()
        emergencyManager.stopCallSequence()
        speechManager.shutdown()
    }
}
