package com.example.service

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import com.example.model.TtsEnginePreference
import com.example.model.TtsStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class PersianSpeechManager(private val context: Context) {

    private val espeakEngine = EspeakNgTtsEngine(context.applicationContext)
    private var systemTts: TextToSpeech? = null
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _ttsStatus = MutableStateFlow(TtsStatus.INITIALIZING)
    val ttsStatus: StateFlow<TtsStatus> = _ttsStatus.asStateFlow()

    @Volatile
    private var enginePreference: TtsEnginePreference = TtsEnginePreference.ESPEAK_EMBEDDED

    @Volatile
    private var isEspeakReady: Boolean = false

    @Volatile
    private var systemTtsStatus: TtsStatus = TtsStatus.INITIALIZING

    private var speechRate: Float = 1.3f
    private var autoMaxVolume: Boolean = true
    private var lastSpokenText: String = ""
    private var lastSpokenTimeMs: Long = 0L

    private val triedEngines = mutableSetOf<String>()

    private val persianIrLocale: Locale = Locale.Builder().setLanguage("fa").setRegion("IR").build()
    private val persianGenericLocale: Locale = Locale.Builder().setLanguage("fa").build()

    init {
        espeakEngine.initialize { ok ->
            isEspeakReady = ok
            espeakEngine.setSpeechRateMultiplier(speechRate)
            if (ok && enginePreference == TtsEnginePreference.ESPEAK_EMBEDDED) {
                _ttsStatus.value = TtsStatus.PERSIAN_READY
            } else if (!ok) {
                // Fallback to system TTS if embedded native lib failed on unsupported arch
                initializeSystemTts(enginePackage = null)
            }
        }
    }

    fun setEnginePreference(preference: TtsEnginePreference) {
        if (enginePreference == preference) return
        enginePreference = preference
        stop()

        if (preference == TtsEnginePreference.ESPEAK_EMBEDDED) {
            if (isEspeakReady) {
                _ttsStatus.value = TtsStatus.PERSIAN_READY
            } else {
                _ttsStatus.value = TtsStatus.INITIALIZING
                espeakEngine.initialize { ok ->
                    isEspeakReady = ok
                    if (enginePreference == TtsEnginePreference.ESPEAK_EMBEDDED) {
                        _ttsStatus.value = if (ok) TtsStatus.PERSIAN_READY else systemTtsStatus
                    }
                }
            }
        } else {
            if (systemTts == null) {
                systemTtsStatus = TtsStatus.INITIALIZING
                _ttsStatus.value = TtsStatus.INITIALIZING
                initializeSystemTts(enginePackage = null)
            } else {
                _ttsStatus.value = systemTtsStatus
            }
        }
    }

    fun refreshEngine() {
        if (enginePreference == TtsEnginePreference.ESPEAK_EMBEDDED && isEspeakReady) {
            _ttsStatus.value = TtsStatus.PERSIAN_READY
            return
        }
        triedEngines.clear()
        systemTtsStatus = TtsStatus.INITIALIZING
        _ttsStatus.value = TtsStatus.INITIALIZING
        shutdownSystemTtsOnly()
        initializeSystemTts(enginePackage = null)
    }

    private fun initializeSystemTts(enginePackage: String?) {
        shutdownSystemTtsOnly()
        val appContext = context.applicationContext
        val listener = TextToSpeech.OnInitListener { status ->
            onSystemTtsInitialized(status, enginePackage)
        }
        systemTts = if (enginePackage != null) {
            TextToSpeech(appContext, listener, enginePackage)
        } else {
            TextToSpeech(appContext, listener)
        }
    }

    private fun onSystemTtsInitialized(status: Int, requestedEngine: String?) {
        val currentTts = systemTts
        if (status != TextToSpeech.SUCCESS || currentTts == null) {
            tryNextEngineOrFail(requestedEngine)
            return
        }

        val activeEngine = requestedEngine ?: currentTts.defaultEngine
        if (!activeEngine.isNullOrBlank()) {
            triedEngines.add(activeEngine)
        }

        configureAudioAttributes(currentTts)
        currentTts.setSpeechRate(speechRate)
        currentTts.setPitch(1.0f)

        val matchedPersian = findSupportedPersianLocale(currentTts)
        if (matchedPersian != null) {
            currentTts.language = matchedPersian
            systemTtsStatus = TtsStatus.PERSIAN_READY
            if (enginePreference == TtsEnginePreference.ANDROID_SYSTEM || !isEspeakReady) {
                _ttsStatus.value = TtsStatus.PERSIAN_READY
            }
            return
        }

        val nextEngine = findUntriedCandidateEngine(currentTts)
        if (nextEngine != null) {
            initializeSystemTts(nextEngine)
        } else {
            currentTts.language = Locale.US
            systemTtsStatus = TtsStatus.PERSIAN_MISSING_DATA
            if (enginePreference == TtsEnginePreference.ANDROID_SYSTEM || !isEspeakReady) {
                _ttsStatus.value = TtsStatus.PERSIAN_MISSING_DATA
            }
        }
    }

    private fun tryNextEngineOrFail(failedEngine: String?) {
        if (!failedEngine.isNullOrBlank()) {
            triedEngines.add(failedEngine)
        }
        val probeTts = systemTts
        val nextEngine = if (probeTts != null) findUntriedCandidateEngine(probeTts) else null
        if (nextEngine != null) {
            initializeSystemTts(nextEngine)
        } else {
            systemTtsStatus = TtsStatus.ERROR
            if (enginePreference == TtsEnginePreference.ANDROID_SYSTEM || !isEspeakReady) {
                _ttsStatus.value = TtsStatus.ERROR
            }
        }
    }

    private fun findUntriedCandidateEngine(instance: TextToSpeech): String? {
        val engines = try {
            instance.engines.orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
        return engines
            .sortedByDescending { info ->
                when {
                    info.name == "com.google.android.tts" -> 3
                    info.name.contains("espeak", ignoreCase = true) -> 2
                    else -> 1
                }
            }
            .firstOrNull { it.name !in triedEngines }
            ?.name
    }

    private fun findSupportedPersianLocale(instance: TextToSpeech): Locale? {
        val irStatus = instance.isLanguageAvailable(persianIrLocale)
        if (irStatus >= TextToSpeech.LANG_AVAILABLE) {
            return persianIrLocale
        }
        val genericStatus = instance.isLanguageAvailable(persianGenericLocale)
        if (genericStatus >= TextToSpeech.LANG_AVAILABLE) {
            return persianGenericLocale
        }
        return null
    }

    private fun configureAudioAttributes(instance: TextToSpeech) {
        instance.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
        )
    }

    fun updateSpeechRate(rate: Float) {
        speechRate = rate.coerceIn(0.6f, 2.5f)
        espeakEngine.setSpeechRateMultiplier(speechRate)
        systemTts?.setSpeechRate(speechRate)
    }

    fun updateAutoMaxVolume(enabled: Boolean) {
        autoMaxVolume = enabled
        if (enabled) {
            ensureAudibleVolume()
        }
    }

    fun speakText(
        text: String,
        allowEnglishFallback: Boolean = true,
        forceRepeat: Boolean = false
    ) {
        if (text.isBlank()) return

        val now = System.currentTimeMillis()
        if (!forceRepeat && text == lastSpokenText && (now - lastSpokenTimeMs) < 2500L) {
            return
        }

        if (autoMaxVolume) {
            ensureAudibleVolume()
        }

        // Primary: Built-in eSpeak NG 1.52.0 with Persian voice data
        if (enginePreference == TtsEnginePreference.ESPEAK_EMBEDDED && isEspeakReady) {
            lastSpokenText = text
            lastSpokenTimeMs = now
            espeakEngine.speak(text, languageCode = "fa")
            return
        }

        // Secondary: Android system TTS (automatically speaks Finglish on Locale.US if Persian voice is absent)
        val currentStatus = _ttsStatus.value
        if (currentStatus == TtsStatus.INITIALIZING || currentStatus == TtsStatus.ERROR) return
        if (currentStatus == TtsStatus.PERSIAN_MISSING_DATA && !allowEnglishFallback && !forceRepeat) {
            return
        }

        val activeTts = systemTts ?: return
        lastSpokenText = text
        lastSpokenTimeMs = now

        val textToSpeak = if (currentStatus == TtsStatus.PERSIAN_MISSING_DATA) {
            activeTts.language = Locale.US
            if (containsPersianScript(text)) {
                PersianLabelDictionary.persianToFinglish(text)
            } else {
                text
            }
        } else {
            text
        }

        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        activeTts.setSpeechRate(speechRate)
        activeTts.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, params, "didban_${now}")
    }

    private fun containsPersianScript(text: String): Boolean {
        return text.any { ch -> ch in '\u0600'..'\u06FF' || ch in '\uFB50'..'\uFDFF' || ch in '\uFE70'..'\uFEFF' }
    }

    fun stop() {
        espeakEngine.stop()
        systemTts?.stop()
    }

    private fun ensureAudibleVolume() {
        val manager = audioManager ?: return
        try {
            val maxVol = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val currentVol = manager.getStreamVolume(AudioManager.STREAM_MUSIC)
            val minTarget = (maxVol * 0.8f).toInt().coerceAtLeast(1)
            if (currentVol < minTarget) {
                manager.setStreamVolume(AudioManager.STREAM_MUSIC, minTarget, 0)
            }
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
    }

    fun createInstallTtsDataIntent(): Intent {
        return Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createTtsSettingsIntent(): Intent {
        return Intent("com.android.settings.TTS_SETTINGS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun shutdownSystemTtsOnly() {
        try {
            systemTts?.stop()
            systemTts?.shutdown()
        } catch (_: Exception) {
        }
        systemTts = null
    }

    fun shutdown() {
        espeakEngine.shutdown()
        shutdownSystemTtsOnly()
    }
}
