package com.example.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.R
import com.reecedunn.espeak.SpeechSynthesis
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import java.util.zip.ZipInputStream

/**
 * Embedded offline eSpeak NG 1.52.0 TTS engine with built-in Persian ('fa') voice data.
 * Extracts espeak-ng-data on first launch and streams synthesized 16-bit PCM directly to AudioTrack.
 */
class EspeakNgTtsEngine(private val context: Context) {

    private val synthExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val requestSeq = AtomicLong(0L)

    @Volatile
    private var speechSynthesis: SpeechSynthesis? = null

    @Volatile
    private var audioTrack: AudioTrack? = null

    @Volatile
    private var isReady: Boolean = false

    @Volatile
    private var currentVoiceCode: String = "fa"

    @Volatile
    private var currentRateWpm: Int = 225

    @Volatile
    private var activeReqSeq: Long = 0L

    fun initialize(onReady: (Boolean) -> Unit) {
        synthExecutor.execute {
            val ok = initializeBlocking()
            onReady(ok)
        }
    }

    private fun initializeBlocking(): Boolean {
        if (isReady && speechSynthesis?.isInitialized == true) {
            return true
        }
        return try {
            val runtimeParentDir = ensureVoiceDataExtracted(context.applicationContext)

            val callback = object : SpeechSynthesis.SynthReadyCallback {
                override fun onSynthDataReady(audioData: ByteArray) {
                    if (requestSeq.get() != activeReqSeq) return
                    val track = audioTrack ?: return
                    if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                        track.play()
                    }
                    track.write(audioData, 0, audioData.size)
                }

                override fun onSynthDataComplete() {
                    // Stream remains warm for lowest next-utterance latency
                }
            }

            val synth = SpeechSynthesis(runtimeParentDir.absolutePath, callback)
            if (!synth.isInitialized || synth.sampleRate <= 0) {
                return false
            }

            val voiceSet = synth.setVoiceByName("ira/fa") ||
                synth.setVoiceByProperties("fa", SpeechSynthesis.GENDER_UNSPECIFIED, 0)
            if (!voiceSet) {
                synth.setVoiceByName("fa")
            }
            synth.setParameter(SpeechSynthesis.PARAM_VOLUME, 180)
            synth.setParameter(SpeechSynthesis.PARAM_PITCH, 50)
            synth.setParameter(SpeechSynthesis.PARAM_RATE, currentRateWpm)

            val sampleRate = synth.sampleRate
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(sampleRate / 2)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuffer * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                try {
                    track.release()
                } catch (_: Exception) {
                }
                return false
            }

            speechSynthesis = synth
            audioTrack = track
            isReady = true
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun setSpeechRateMultiplier(speed: Float) {
        // 1.0x corresponds to ~175 WPM in eSpeak NG; 0.7x..2.2x -> 125..385 WPM
        val wpm = (175f * speed).toInt().coerceIn(85, 440)
        currentRateWpm = wpm
        synthExecutor.execute {
            speechSynthesis?.setParameter(SpeechSynthesis.PARAM_RATE, wpm)
        }
    }

    fun speak(text: String, languageCode: String = "fa") {
        if (text.isBlank()) return
        val mySeq = requestSeq.incrementAndGet()

        // Interrupt any currently running synthesis immediately once initialized
        if (isReady) {
            try {
                speechSynthesis?.stop()
            } catch (_: Exception) {
            }
        }

        synthExecutor.execute {
            if (requestSeq.get() != mySeq) return@execute
            if (!isReady && !initializeBlocking()) return@execute
            val synth = speechSynthesis ?: return@execute
            val track = audioTrack ?: return@execute

            try {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                }
                track.flush()
                track.play()

                if (currentVoiceCode != languageCode) {
                    val switched = synth.setVoiceByProperties(
                        languageCode,
                        SpeechSynthesis.GENDER_MALE,
                        0
                    )
                    if (switched) {
                        currentVoiceCode = languageCode
                    }
                }

                synth.setParameter(SpeechSynthesis.PARAM_RATE, currentRateWpm)
                synth.setParameter(SpeechSynthesis.PARAM_VOLUME, 185)

                activeReqSeq = mySeq
                synth.synthesize(text, false)
            } catch (_: Exception) {
            }
        }
    }

    fun stop() {
        requestSeq.incrementAndGet()
        try {
            speechSynthesis?.stop()
        } catch (_: Exception) {
        }
        try {
            audioTrack?.let { track ->
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                }
                track.flush()
            }
        } catch (_: Exception) {
        }
    }

    fun shutdown() {
        stop()
        synthExecutor.execute {
            try {
                audioTrack?.release()
            } catch (_: Exception) {
            }
            audioTrack = null
            isReady = false
        }
        synthExecutor.shutdown()
    }

    companion object {
        private const val ESPEAK_DATA_VERSION = "1.52.0"

        internal fun ensureVoiceDataExtracted(context: Context): File {
            val runtimeParentDir = File(context.filesDir, "espeak_runtime")
            val dataDir = File(runtimeParentDir, "espeak-ng-data")
            val versionFile = File(dataDir, "version")
            val faDictFile = File(dataDir, "fa_dict")
            val phonDataFile = File(dataDir, "phondata")

            val alreadyInstalled = versionFile.exists() &&
                faDictFile.exists() &&
                phonDataFile.exists() &&
                runCatching { versionFile.readText().trim() == ESPEAK_DATA_VERSION }.getOrDefault(false)

            if (alreadyInstalled) {
                return runtimeParentDir
            }

            if (!runtimeParentDir.exists()) {
                runtimeParentDir.mkdirs()
            }

            val parentCanonical = runtimeParentDir.canonicalPath
            val buffer = ByteArray(16 * 1024)

            context.resources.openRawResource(R.raw.espeak_ng_data).use { rawStream ->
                ZipInputStream(rawStream).use { zipStream ->
                    var entry = zipStream.nextEntry
                    while (entry != null) {
                        val outFile = File(runtimeParentDir, entry.name)
                        if (outFile.canonicalPath.startsWith(parentCanonical)) {
                            if (entry.isDirectory) {
                                outFile.mkdirs()
                            } else {
                                outFile.parentFile?.mkdirs()
                                FileOutputStream(outFile).use { fos ->
                                    var read = zipStream.read(buffer)
                                    while (read != -1) {
                                        fos.write(buffer, 0, read)
                                        read = zipStream.read(buffer)
                                    }
                                }
                            }
                        }
                        zipStream.closeEntry()
                        entry = zipStream.nextEntry
                    }
                }
            }

            return runtimeParentDir
        }
    }
}
