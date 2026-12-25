package com.example.service

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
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
    private val accessibilityManager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager

    private val _ttsStatus = MutableStateFlow(TtsStatus.INITIALIZING)
    val ttsStatus: StateFlow<TtsStatus> = _ttsStatus.asStateFlow()

    private val _isUsingTalkBack = MutableStateFlow(false)
    val isUsingTalkBack: StateFlow<Boolean> = _isUsingTalkBack.asStateFlow()

    @Volatile
    private var enginePreference: TtsEnginePreference = TtsEnginePreference.TALKBACK_AUTO

    @Volatile
    private var isEspeakReady: Boolean = false

    @Volatile
    private var isEspeakInitializing: Boolean = false

    @Volatile
    private var systemTtsStatus: TtsStatus = TtsStatus.INITIALIZING

    private var speechRate: Float = 1.3f
    private var autoMaxVolume: Boolean = true
    private var lastSpokenText: String = ""
    private var lastSpokenTimeMs: Long = 0L

    @Volatile
    private var pendingUtterance: Triple<String, Boolean, Long>? = null

    private val triedEngines = mutableSetOf<String>()

    private val persianIrLocale: Locale = Locale.Builder().setLanguage("fa").setRegion("IR").build()
    private val persianGenericLocale: Locale = Locale.Builder().setLanguage("fa").build()

    private val accessibilityStateListener = AccessibilityManager.AccessibilityStateChangeListener {
        updateTalkBackRoutingState()
    }

    private val touchExplorationListener = AccessibilityManager.TouchExplorationStateChangeListener {
        updateTalkBackRoutingState()
    }

    init {
        registerAccessibilityListeners()
        updateTalkBackRoutingState()
        ensureEspeakInitialized()
    }

    private fun registerAccessibilityListeners() {
        val am = accessibilityManager ?: return
        try {
            am.addAccessibilityStateChangeListener(accessibilityStateListener)
            am.addTouchExplorationStateChangeListener(touchExplorationListener)
        } catch (_: Exception) {
        }
    }

    private fun unregisterAccessibilityListeners() {
        val am = accessibilityManager ?: return
        try {
            am.removeAccessibilityStateChangeListener(accessibilityStateListener)
            am.removeTouchExplorationStateChangeListener(touchExplorationListener)
        } catch (_: Exception) {
        }
    }

    private fun ensureEspeakInitialized() {
        if (isEspeakReady || isEspeakInitializing) return
        isEspeakInitializing = true
        espeakEngine.initialize { ok ->
            isEspeakInitializing = false
            isEspeakReady = ok
            if (ok) {
                espeakEngine.setSpeechRateMultiplier(speechRate)
                if (usesEmbeddedOrTalkBackFallback()) {
                    _ttsStatus.value = TtsStatus.PERSIAN_READY
                    flushPendingUtterance()
                }
            } else if (!shouldRouteToTalkBack()) {
                initializeSystemTts(enginePackage = null)
            }
        }
    }

    private fun flushPendingUtterance() {
        val pending = pendingUtterance ?: return
        pendingUtterance = null
        val (text, allowFallback, queuedAtMs) = pending
        if ((System.currentTimeMillis() - queuedAtMs) <= PENDING_UTTERANCE_TTL_MS) {
            speakText(text = text, allowEnglishFallback = allowFallback, forceRepeat = true)
        }
    }

    /**
     * Returns true ONLY when an actual screen reader (TalkBack, Samsung Voice Assistant,
     * Jieshuo, BrailleBack, etc.) is currently enabled and running.
     *
     * Avoids false positives from non-TalkBack accessibility services (password managers,
     * translators, antivirus, button mappers, Select-to-Speak) that declare FEEDBACK_ALL_MASK
     * and therefore show up in getEnabledAccessibilityServiceList(FEEDBACK_SPOKEN).
     */
    fun isTalkBackActive(): Boolean {
        val am = accessibilityManager ?: return false
        return try {
            if (!am.isEnabled) return false

            val spokenServices = am.getEnabledAccessibilityServiceList(
                AccessibilityServiceInfo.FEEDBACK_SPOKEN
            ).orEmpty()

            val hasRealScreenReader = spokenServices.any { info ->
                val pkg = info.resolveInfo?.serviceInfo?.packageName.orEmpty()
                val cls = info.resolveInfo?.serviceInfo?.name.orEmpty()
                val id = info.id.orEmpty()
                isScreenReaderService(pkg, cls, id)
            }
            if (hasRealScreenReader) return true

            // Only trust touch exploration when it is genuinely active AND no purely
            // non-screen-reader spoken service is the only thing running.
            if (am.isTouchExplorationEnabled) {
                return spokenServices.none { info ->
                    val pkg = info.resolveInfo?.serviceInfo?.packageName.orEmpty()
                    val id = info.id.orEmpty()
                    isKnownNonScreenReader(pkg, id)
                }
            }
            false
        } catch (_: Exception) {
            false
        }
    }

    private fun shouldRouteToTalkBack(): Boolean {
        return enginePreference == TtsEnginePreference.TALKBACK_AUTO && isTalkBackActive()
    }

    private fun usesEmbeddedOrTalkBackFallback(): Boolean {
        return enginePreference == TtsEnginePreference.ESPEAK_EMBEDDED ||
            enginePreference == TtsEnginePreference.TALKBACK_AUTO
    }

    fun updateTalkBackRoutingState() {
        val routingToTalkBack = shouldRouteToTalkBack()
        _isUsingTalkBack.value = routingToTalkBack
        if (routingToTalkBack) {
            pendingUtterance = null
            espeakEngine.stop()
            systemTts?.stop()
            _ttsStatus.value = TtsStatus.PERSIAN_READY
        } else if (usesEmbeddedOrTalkBackFallback()) {
            if (isEspeakReady) {
                _ttsStatus.value = TtsStatus.PERSIAN_READY
            } else {
                ensureEspeakInitialized()
                if (systemTts != null && systemTtsStatus != TtsStatus.INITIALIZING) {
                    _ttsStatus.value = systemTtsStatus
                }
            }
        }
    }

    fun setEnginePreference(preference: TtsEnginePreference) {
        if (enginePreference == preference) {
            updateTalkBackRoutingState()
            return
        }
        enginePreference = preference
        stop()

        val routingToTalkBack = shouldRouteToTalkBack()
        _isUsingTalkBack.value = routingToTalkBack
        if (routingToTalkBack) {
            _ttsStatus.value = TtsStatus.PERSIAN_READY
            return
        }

        if (usesEmbeddedOrTalkBackFallback()) {
            if (isEspeakReady) {
                _ttsStatus.value = TtsStatus.PERSIAN_READY
            } else {
                _ttsStatus.value = TtsStatus.INITIALIZING
                ensureEspeakInitialized()
                if (systemTts != null && systemTtsStatus != TtsStatus.INITIALIZING) {
                    _ttsStatus.value = systemTtsStatus
                }
            }
        } else {
            if (systemTts == null) {
                systemTtsStatus = TtsStatus.INITIALIZING
                _ttsStatus.value = TtsStatus.INITIALIZING
                initializeSystemTts(enginePackage = null)
            } else {
                _ttsStatus.value = systemTtsStatus
                if (systemTtsStatus != TtsStatus.INITIALIZING) {
                    flushPendingUtterance()
                }
            }
        }
    }

    fun refreshEngine() {
        updateTalkBackRoutingState()
        if (shouldRouteToTalkBack()) {
            _ttsStatus.value = TtsStatus.PERSIAN_READY
            return
        }
        if (usesEmbeddedOrTalkBackFallback()) {
            if (isEspeakReady) {
                _ttsStatus.value = TtsStatus.PERSIAN_READY
                return
            }
            ensureEspeakInitialized()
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
            if (!shouldRouteToTalkBack() && (enginePreference == TtsEnginePreference.ANDROID_SYSTEM || !isEspeakReady)) {
                _ttsStatus.value = TtsStatus.PERSIAN_READY
                flushPendingUtterance()
            }
            return
        }

        val nextEngine = findUntriedCandidateEngine(currentTts)
        if (nextEngine != null) {
            initializeSystemTts(nextEngine)
        } else {
            currentTts.language = Locale.US
            systemTtsStatus = TtsStatus.PERSIAN_MISSING_DATA
            if (!shouldRouteToTalkBack() && (enginePreference == TtsEnginePreference.ANDROID_SYSTEM || !isEspeakReady)) {
                _ttsStatus.value = TtsStatus.PERSIAN_MISSING_DATA
                flushPendingUtterance()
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
            if (!shouldRouteToTalkBack() && (enginePreference == TtsEnginePreference.ANDROID_SYSTEM || !isEspeakReady)) {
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
        // Use USAGE_MEDIA when Didban speaks directly (TalkBack OFF) so it routes to
        // STREAM_MUSIC — matching hardware volume keys, Bluetooth headsets, and auto-volume.
        instance.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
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
        if (enabled && !shouldRouteToTalkBack()) {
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

        // Default when TalkBack is genuinely active: route strictly through TalkBack so blind users
        // never hear two overlapping speech engines talking at the same time.
        if (shouldRouteToTalkBack()) {
            _isUsingTalkBack.value = true
            pendingUtterance = null
            lastSpokenText = text
            lastSpokenTimeMs = now
            announceViaTalkBack(text)
            return
        }
        _isUsingTalkBack.value = false

        if (autoMaxVolume) {
            ensureAudibleVolume()
        }

        // Primary app voice: Built-in eSpeak NG 1.52.0 with Persian voice data
        if (usesEmbeddedOrTalkBackFallback()) {
            if (isEspeakReady) {
                lastSpokenText = text
                lastSpokenTimeMs = now
                espeakEngine.speak(text, languageCode = "fa")
                return
            } else {
                // Save latest phrase so it speaks automatically the moment eSpeak finishes loading
                pendingUtterance = Triple(text, allowEnglishFallback, now)
                ensureEspeakInitialized()
                if (systemTts == null || systemTtsStatus == TtsStatus.INITIALIZING) {
                    return
                }
            }
        }

        // Secondary: Android system TTS (automatically speaks Finglish on Locale.US if Persian voice is absent)
        val currentStatus = if (enginePreference == TtsEnginePreference.ANDROID_SYSTEM) {
            _ttsStatus.value
        } else {
            systemTtsStatus
        }
        if (currentStatus == TtsStatus.INITIALIZING || currentStatus == TtsStatus.ERROR) {
            pendingUtterance = Triple(text, allowEnglishFallback, now)
            return
        }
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

    @Suppress("DEPRECATION")
    private fun announceViaTalkBack(text: String) {
        val am = accessibilityManager ?: return
        if (!am.isEnabled) return
        try {
            val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_ANNOUNCEMENT)
            event.text.add(text)
            event.packageName = context.packageName
            event.className = javaClass.name
            am.sendAccessibilityEvent(event)
        } catch (_: Exception) {
        }
    }

    private fun containsPersianScript(text: String): Boolean {
        return text.any { ch -> ch in '\u0600'..'\u06FF' || ch in '\uFB50'..'\uFDFF' || ch in '\uFE70'..'\uFEFF' }
    }

    fun stop() {
        pendingUtterance = null
        lastSpokenText = ""
        lastSpokenTimeMs = 0L
        espeakEngine.stop()
        systemTts?.stop()
    }

    private fun ensureAudibleVolume() {
        val manager = audioManager ?: return
        try {
            val maxMusic = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val currentMusic = manager.getStreamVolume(AudioManager.STREAM_MUSIC)
            val minMusicTarget = (maxMusic * 0.8f).toInt().coerceAtLeast(1)
            if (currentMusic < minMusicTarget) {
                manager.setStreamVolume(AudioManager.STREAM_MUSIC, minMusicTarget, 0)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val maxA11y = manager.getStreamMaxVolume(AudioManager.STREAM_ACCESSIBILITY)
                val currentA11y = manager.getStreamVolume(AudioManager.STREAM_ACCESSIBILITY)
                val minA11yTarget = (maxA11y * 0.8f).toInt().coerceAtLeast(1)
                if (currentA11y < minA11yTarget) {
                    manager.setStreamVolume(AudioManager.STREAM_ACCESSIBILITY, minA11yTarget, 0)
                }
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
        unregisterAccessibilityListeners()
        pendingUtterance = null
        espeakEngine.shutdown()
        shutdownSystemTtsOnly()
    }

    companion object {
        private const val PENDING_UTTERANCE_TTL_MS = 4500L

        internal fun isKnownNonScreenReader(packageName: String, serviceId: String): Boolean {
            val combined = "$packageName $serviceId".lowercase(Locale.US)
            return combined.contains("selecttospeak") ||
                combined.contains("select_to_speak") ||
                combined.contains("switchaccess") ||
                combined.contains("voiceaccess") ||
                combined.contains("soundamplifier") ||
                combined.contains("livecaption") ||
                combined.contains("magnification")
        }

        internal fun isScreenReaderService(
            packageName: String,
            serviceClassName: String,
            serviceId: String
        ): Boolean {
            if (isKnownNonScreenReader(packageName, serviceId)) return false
            val pkg = packageName.lowercase(Locale.US)
            val combined = "$pkg ${serviceClassName.lowercase(Locale.US)} ${serviceId.lowercase(Locale.US)}"
            return combined.contains("talkback") ||
                combined.contains("voiceassistant") ||
                combined.contains("voiceback") ||
                combined.contains("screenreader") ||
                combined.contains("jieshuo") ||
                combined.contains("commentary") ||
                combined.contains("shineplus") ||
                combined.contains("brailleback") ||
                combined.contains("prudence") ||
                pkg == "com.nirenr.talkman" ||
                pkg == "com.google.android.marvin.talkback" ||
                pkg == "com.samsung.android.accessibility.talkback" ||
                pkg == "com.samsung.android.app.talkback"
        }
    }
}
