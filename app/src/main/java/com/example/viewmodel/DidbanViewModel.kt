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

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserPreferences()
    )

    val ttsStatus: StateFlow<TtsStatus> = speechManager.ttsStatus
    val isAlarmPlaying: StateFlow<Boolean> = emergencyManager.isAlarmPlaying
    val isCallSequenceActive: StateFlow<Boolean> = emergencyManager.isCallSequenceActive
    val capturedStorageStats: StateFlow<CapturedStorageStats> = photoStorageManager.storageStats

    private val _detectedItems = MutableStateFlow<List<RecognizedItem>>(emptyList())
    val detectedItems: StateFlow<List<RecognizedItem>> = _detectedItems.asStateFlow()

    private val _lastSpokenText = MutableStateFlow("")
    val lastSpokenText: StateFlow<String> = _lastSpokenText.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _isTorchOn = MutableStateFlow(false)
    val isTorchOn: StateFlow<Boolean> = _isTorchOn.asStateFlow()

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
        if (processed.isNotEmpty() && anyEmergencyEnabled && !_firstDetectionTriggered.value) {
            _firstDetectionTriggered.value = true
            val firstSummary = processed.take(2).joinToString("، ") { it.labelFa }
            val statusMessages = mutableListOf<String>()

            if (prefs.alarmOnFirstDetection) {
                emergencyManager.triggerLoudAlarm()
                alarmJustTriggered = true
                statusMessages.add("آلارم بلند فعال شد")
            }
            if (prefs.smsOnFirstDetection) {
                val (_, smsStatus) = emergencyManager.sendDirectSmsToAll(
                    rawPhoneNumbers = prefs.emergencyPhoneNumber,
                    detectedSummary = firstSummary
                )
                statusMessages.add(smsStatus)
            }
            if (prefs.callOnFirstDetection) {
                val (_, callStatus) = emergencyManager.placeSequentialCall(
                    rawPhoneNumbers = prefs.emergencyPhoneNumber,
                    onStatusUpdate = { liveCallMsg ->
                        _lastEmergencyStatus.value = liveCallMsg
                    }
                )
                statusMessages.add(callStatus)
            }
            _lastEmergencyStatus.value = statusMessages.joinToString(" • ")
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
        if (pausedNow) {
            speechManager.stop()
            if (preferences.value.speechEnabled) {
                speechManager.speakText(
                    text = "متوقف شد",
                    allowEnglishFallback = false,
                    forceRepeat = true
                )
            }
        } else if (preferences.value.speechEnabled) {
            speechManager.speakText(
                text = "تشخیص فعال شد",
                allowEnglishFallback = false,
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
                allowEnglishFallback = false,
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

    fun updateVisionTelemetry(engineLabel: String, thermalThrottling: Boolean) {
        _activeVisionEngineLabel.value = engineLabel
        _isThermalThrottling.value = thermalThrottling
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
                allowEnglishFallback = false,
                forceRepeat = true
            )
        }
    }

    fun toggleCategory(category: ObjectCategory) {
        val current = preferences.value.enabledCategories
        val updated = if (category in current) {
            current - category
        } else {
            current + category
        }
        viewModelScope.launch {
            prefsRepo.setEnabledCategories(updated)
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
                allowEnglishFallback = false,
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
                allowEnglishFallback = false,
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
                allowEnglishFallback = false,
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
            speechManager.speakText(msg, allowEnglishFallback = false, forceRepeat = true)
        }
    }

    fun setStandbyTimeout(timeout: StandbyTimeoutPreset) {
        viewModelScope.launch {
            prefsRepo.setStandbyTimeout(timeout)
        }
        if (preferences.value.speechEnabled) {
            speechManager.speakText(
                text = "زمان استندبای: ${timeout.titleFa}",
                allowEnglishFallback = false,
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
                allowEnglishFallback = false,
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
                allowEnglishFallback = false,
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
                TorchMode.OFF -> "فلش همیشه خاموش"
                TorchMode.AUTO_DARK -> "فلش خودکار در تاریکی شدید"
                TorchMode.ON -> "فلش همیشه روشن"
            }
            speechManager.speakText(msg, allowEnglishFallback = false, forceRepeat = true)
        }
    }

    fun cycleTorchMode() {
        val next = when (preferences.value.torchMode) {
            TorchMode.OFF -> TorchMode.AUTO_DARK
            TorchMode.AUTO_DARK -> TorchMode.ON
            TorchMode.ON -> TorchMode.OFF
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
                TtsEnginePreference.ESPEAK_EMBEDDED -> "موتور داخلی فارسی فعال شد"
                TtsEnginePreference.ANDROID_SYSTEM -> "موتور گفتار سیستم اندروید انتخاب شد"
            }
            speechManager.speakText(msg, allowEnglishFallback = false, forceRepeat = true)
        }
    }

    fun refreshTtsEngine() {
        speechManager.refreshEngine()
    }

    fun createInstallTtsDataIntent(): Intent = speechManager.createInstallTtsDataIntent()

    fun createTtsSettingsIntent(): Intent = speechManager.createTtsSettingsIntent()

    override fun onCleared() {
        super.onCleared()
        emergencyManager.stopAlarm()
        emergencyManager.stopCallSequence()
        speechManager.shutdown()
    }
}
