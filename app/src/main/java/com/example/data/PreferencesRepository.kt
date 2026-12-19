package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ModelResolutionPreset
import com.example.model.ObjectCategory
import com.example.model.StandbyTimeoutPreset
import com.example.model.TorchMode
import com.example.model.TtsEnginePreference
import com.example.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.didbanDataStore: DataStore<Preferences> by preferencesDataStore(name = "didban_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val ENABLED_CATEGORIES = stringPreferencesKey("enabled_categories")
        val SPEECH_ENABLED = booleanPreferencesKey("speech_enabled")
        val SPEECH_SPEED = floatPreferencesKey("speech_speed")
        val CONFIDENCE_THRESHOLD = floatPreferencesKey("confidence_threshold")
        val SCAN_INTERVAL_MS = longPreferencesKey("scan_interval_ms")
        val MAX_LABELS_TO_SPEAK = intPreferencesKey("max_labels_to_speak")
        val BATTERY_SAVER_HIDE_PREVIEW = booleanPreferencesKey("battery_saver_hide_preview")
        val AUTO_MAX_VOLUME = booleanPreferencesKey("auto_max_volume")
        val ALLOW_ENGLISH_FALLBACK = booleanPreferencesKey("allow_english_fallback")
        val TORCH_MODE = stringPreferencesKey("torch_mode")
        val TTS_ENGINE = stringPreferencesKey("tts_engine")
        val MODEL_RESOLUTION = stringPreferencesKey("model_resolution")
        val ALARM_ON_FIRST = booleanPreferencesKey("alarm_on_first_detection")
        val SMS_ON_FIRST = booleanPreferencesKey("sms_on_first_detection")
        val CALL_ON_FIRST = booleanPreferencesKey("call_on_first_detection")
        val EMERGENCY_PHONE = stringPreferencesKey("emergency_phone_number")
        val CAPTURE_PHOTO_ON_DETECTION = booleanPreferencesKey("capture_photo_on_detection")
        val DISABLED_INDIVIDUAL_LABELS = stringPreferencesKey("disabled_individual_labels")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val STANDBY_TIMEOUT = stringPreferencesKey("standby_timeout")
    }

    private companion object {
        const val NONE_SENTINEL = "__NONE__"
    }

    val preferencesFlow: Flow<UserPreferences> = context.didbanDataStore.data.map { prefs ->
        val rawCategories = prefs[Keys.ENABLED_CATEGORIES]
        val enabledCategories = when (rawCategories) {
            null -> ObjectCategory.entries.toSet()
            NONE_SENTINEL -> emptySet()
            else -> {
                val ids = rawCategories.split(",").filter { it.isNotBlank() }.toSet()
                ObjectCategory.entries.filter { it.id in ids }.toSet()
            }
        }

        val rawDisabledLabels = prefs[Keys.DISABLED_INDIVIDUAL_LABELS].orEmpty()
        val disabledLabels = rawDisabledLabels
            .split("|")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        UserPreferences(
            enabledCategories = enabledCategories,
            disabledIndividualLabels = disabledLabels,
            speechEnabled = prefs[Keys.SPEECH_ENABLED] ?: true,
            speechSpeed = (prefs[Keys.SPEECH_SPEED] ?: 1.3f).coerceIn(0.6f, 2.5f),
            confidenceThreshold = (prefs[Keys.CONFIDENCE_THRESHOLD] ?: UserPreferences.DEFAULT_CONFIDENCE_THRESHOLD)
                .coerceIn(0.30f, 0.90f),
            scanIntervalMs = (prefs[Keys.SCAN_INTERVAL_MS] ?: UserPreferences.DEFAULT_SCAN_INTERVAL_MS)
                .coerceIn(300L, 3000L),
            maxLabelsToSpeak = (prefs[Keys.MAX_LABELS_TO_SPEAK] ?: UserPreferences.DEFAULT_MAX_LABELS_TO_SPEAK)
                .coerceIn(1, 8),
            modelResolution = ModelResolutionPreset.entries.firstOrNull {
                it.id == prefs[Keys.MODEL_RESOLUTION]
            } ?: UserPreferences.DEFAULT_MODEL_RESOLUTION,
            batterySaverHidePreview = prefs[Keys.BATTERY_SAVER_HIDE_PREVIEW] ?: false,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            standbyTimeout = StandbyTimeoutPreset.entries.firstOrNull {
                it.id == prefs[Keys.STANDBY_TIMEOUT]
            } ?: UserPreferences.DEFAULT_STANDBY_TIMEOUT,
            autoMaxVolume = prefs[Keys.AUTO_MAX_VOLUME] ?: true,
            allowEnglishFallback = prefs[Keys.ALLOW_ENGLISH_FALLBACK] ?: true,
            torchMode = TorchMode.entries.firstOrNull { it.id == prefs[Keys.TORCH_MODE] } ?: TorchMode.AUTO_DARK,
            ttsEnginePreference = TtsEnginePreference.entries.firstOrNull {
                it.id == prefs[Keys.TTS_ENGINE]
            } ?: TtsEnginePreference.TALKBACK_AUTO,
            alarmOnFirstDetection = prefs[Keys.ALARM_ON_FIRST] ?: false,
            smsOnFirstDetection = prefs[Keys.SMS_ON_FIRST] ?: false,
            callOnFirstDetection = prefs[Keys.CALL_ON_FIRST] ?: false,
            emergencyPhoneNumber = prefs[Keys.EMERGENCY_PHONE] ?: "",
            capturePhotoOnDetection = prefs[Keys.CAPTURE_PHOTO_ON_DETECTION] ?: false
        )
    }

    suspend fun setEnabledCategories(categories: Set<ObjectCategory>) {
        context.didbanDataStore.edit { prefs ->
            prefs[Keys.ENABLED_CATEGORIES] = if (categories.isEmpty()) {
                NONE_SENTINEL
            } else {
                categories.joinToString(",") { it.id }
            }
        }
    }

    suspend fun setSpeechEnabled(enabled: Boolean) {
        context.didbanDataStore.edit { prefs ->
            prefs[Keys.SPEECH_ENABLED] = enabled
        }
    }

    suspend fun setSpeechSpeed(speed: Float) {
        context.didbanDataStore.edit { prefs ->
            prefs[Keys.SPEECH_SPEED] = speed.coerceIn(0.6f, 2.5f)
        }
    }

    suspend fun setConfidenceThreshold(threshold: Float) {
        context.didbanDataStore.edit { prefs ->
            prefs[Keys.CONFIDENCE_THRESHOLD] = threshold.coerceIn(0.30f, 0.90f)
        }
    }

    suspend fun setScanIntervalMs(intervalMs: Long) {
        context.didbanDataStore.edit { prefs ->
            prefs[Keys.SCAN_INTERVAL_MS] = intervalMs.coerceIn(300L, 3000L)
        }
    }

    suspend fun setMaxLabelsToSpeak(maxLabels: Int) {
        context.didbanDataStore.edit { prefs ->
            prefs[Keys.MAX_LABELS_TO_SPEAK] = maxLabels.coerceIn(1, 8)
        }
    }

    suspend fun setBatterySaverHidePreview(enabled: Boolean) {
        context.didbanDataStore.edit { prefs ->
            prefs[Keys.BATTERY_SAVER_HIDE_PREVIEW] = enabled
        }
    }

    suspend fun setAutoMaxVolume(enabled: Boolean) {
        context.didbanDataStore.edit { prefs ->
            prefs[Keys.AUTO_MAX_VOLUME] = enabled
        }
    }

    suspend fun setAllowEnglishFallback(enabled: Boolean) {
        context.didbanDataStore.edit { prefs ->
            prefs[Keys.ALLOW_ENGLISH_FALLBACK] = enabled
        }
    }

    suspend fun setTorchMode(mode: TorchMode) {
        context.didbanDataStore.edit { prefs ->
            prefs[Keys.TORCH_MODE] = mode.id
        }
    }

    suspend fun setTtsEnginePreference(engine: TtsEnginePreference) {
        context.didbanDataStore.edit { prefs ->
            prefs[Keys.TTS_ENGINE] = engine.id
        }
    }

    suspend fun setModelResolution(resolution: ModelResolutionPreset) {
        context.didbanDataStore.edit { prefs ->
            prefs[Keys.MODEL_RESOLUTION] = resolution.id
        }
    }

    suspend fun resetModelSettings() {
        context.didbanDataStore.edit { prefs ->
            prefs[Keys.CONFIDENCE_THRESHOLD] = UserPreferences.DEFAULT_CONFIDENCE_THRESHOLD
            prefs[Keys.SCAN_INTERVAL_MS] = UserPreferences.DEFAULT_SCAN_INTERVAL_MS
            prefs[Keys.MAX_LABELS_TO_SPEAK] = UserPreferences.DEFAULT_MAX_LABELS_TO_SPEAK
            prefs[Keys.MODEL_RESOLUTION] = UserPreferences.DEFAULT_MODEL_RESOLUTION.id
        }
    }

    suspend fun setAlarmOnFirstDetection(enabled: Boolean) {
        context.didbanDataStore.edit { prefs ->
            prefs[Keys.ALARM_ON_FIRST] = enabled
        }
    }

    suspend fun setSmsOnFirstDetection(enabled: Boolean) {
        context.didbanDataStore.edit { prefs ->
            prefs[Keys.SMS_ON_FIRST] = enabled
        }
    }

    suspend fun setCallOnFirstDetection(enabled: Boolean) {
        context.didbanDataStore.edit { prefs ->
            prefs[Keys.CALL_ON_FIRST] = enabled
        }
    }

    suspend fun setEmergencyPhoneNumber(number: String) {
        context.didbanDataStore.edit { prefs ->
            prefs[Keys.EMERGENCY_PHONE] = number.trim()
        }
    }

    suspend fun setCapturePhotoOnDetection(enabled: Boolean) {
        context.didbanDataStore.edit { prefs ->
            prefs[Keys.CAPTURE_PHOTO_ON_DETECTION] = enabled
        }
    }

    suspend fun setDisabledIndividualLabels(labels: Set<String>) {
        context.didbanDataStore.edit { prefs ->
            prefs[Keys.DISABLED_INDIVIDUAL_LABELS] = labels.joinToString("|")
        }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.didbanDataStore.edit { prefs ->
            prefs[Keys.KEEP_SCREEN_ON] = enabled
        }
    }

    suspend fun setStandbyTimeout(timeout: StandbyTimeoutPreset) {
        context.didbanDataStore.edit { prefs ->
            prefs[Keys.STANDBY_TIMEOUT] = timeout.id
        }
    }
}
