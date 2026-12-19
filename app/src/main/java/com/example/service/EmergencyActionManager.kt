package com.example.service

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.telephony.SmsManager
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.sin

class EmergencyActionManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _isAlarmPlaying = MutableStateFlow(false)
    val isAlarmPlaying: StateFlow<Boolean> = _isAlarmPlaying.asStateFlow()

    private val _isCallSequenceActive = MutableStateFlow(false)
    val isCallSequenceActive: StateFlow<Boolean> = _isCallSequenceActive.asStateFlow()

    private val alarmStopRequested = AtomicBoolean(false)
    private val alarmGeneration = AtomicInteger(0)
    private var alarmThread: Thread? = null
    private var callSequenceJob: Job? = null

    fun triggerLoudAlarm(durationMs: Long = 3800L) {
        stopAlarm()
        alarmStopRequested.set(false)
        val myGeneration = alarmGeneration.incrementAndGet()
        _isAlarmPlaying.value = true

        val thread = Thread {
            var track: AudioTrack? = null
            try {
                boostAlarmStreamVolume()
                val sampleRate = 22050
                val totalSamples = ((sampleRate * durationMs) / 1000L).toInt().coerceAtLeast(sampleRate)
                val minBufBytes = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBufBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()

                val chunkSamples = 2048
                val buffer = ShortArray(chunkSamples)
                var written = 0
                val periodSamples = sampleRate / 4
                while (written < totalSamples &&
                    !alarmStopRequested.get() &&
                    alarmGeneration.get() == myGeneration &&
                    !Thread.currentThread().isInterrupted
                ) {
                    val count = minOf(chunkSamples, totalSamples - written)
                    for (i in 0 until count) {
                        val globalSample = written + i
                        val isHighPhase = (globalSample / periodSamples) % 2 == 0
                        val freq = if (isHighPhase) 1280.0 else 880.0
                        val harmonic = 0.25 * sin(2.0 * PI * (freq * 2.0) * globalSample / sampleRate)
                        val wave = sin(2.0 * PI * freq * globalSample / sampleRate) + harmonic
                        val normalized = (wave / 1.25).coerceIn(-1.0, 1.0)
                        buffer[i] = (normalized * Short.MAX_VALUE * 0.96).toInt().toShort()
                    }
                    track.write(buffer, 0, count)
                    written += count
                }
            } catch (_: Exception) {
            } finally {
                try {
                    track?.pause()
                    track?.flush()
                    track?.stop()
                } catch (_: Exception) {
                }
                try {
                    track?.release()
                } catch (_: Exception) {
                }
                if (alarmGeneration.get() == myGeneration) {
                    _isAlarmPlaying.value = false
                }
            }
        }
        alarmThread = thread
        thread.isDaemon = true
        thread.start()
    }

    fun stopAlarm() {
        alarmGeneration.incrementAndGet()
        alarmStopRequested.set(true)
        alarmThread?.interrupt()
        alarmThread = null
        _isAlarmPlaying.value = false
    }

    private fun boostAlarmStreamVolume() {
        try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
            if (currentVol < maxVol) {
                audioManager.setStreamVolume(AudioManager.STREAM_ALARM, maxVol, 0)
            }
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
    }

    fun sendDirectSmsToAll(rawPhoneNumbers: String, detectedSummary: String): Pair<Boolean, String> {
        if (!hasSmsPermission(context)) {
            return false to "مجوز ارسال پیامک (SEND_SMS) فعال نیست"
        }
        val numbers = parsePhoneNumbers(rawPhoneNumbers)
        if (numbers.isEmpty()) {
            return false to "شماره تلفن معتبری برای پیامک وارد نشده است"
        }

        val smsManager: SmsManager = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
        } catch (e: Exception) {
            return false to "سرویس پیامک در دسترس نیست"
        }

        val message = "هشدار دیدبان: اولین تشخیص -> $detectedSummary"
        var successCount = 0
        var lastError: String? = null

        for (phone in numbers) {
            try {
                val parts = smsManager.divideMessage(message)
                if (parts != null && parts.size > 1) {
                    smsManager.sendMultipartTextMessage(phone, null, parts, null, null)
                } else {
                    smsManager.sendTextMessage(phone, null, message, null, null)
                }
                successCount++
            } catch (_: SecurityException) {
                lastError = "محدودیت مجوز پیامک یا Allow restricted"
            } catch (e: Exception) {
                lastError = e.localizedMessage
            }
        }

        return if (successCount > 0) {
            true to "پیامک هشدار به $successCount از ${numbers.size} شماره ارسال شد"
        } else {
            false to "ارسال پیامک انجام نشد${if (lastError != null) " ($lastError)" else ""}"
        }
    }

    fun placeSequentialCall(
        rawPhoneNumbers: String,
        onStatusUpdate: (String) -> Unit
    ): Pair<Boolean, String> {
        if (!hasCallPermission(context)) {
            return false to "مجوز تماس مستقیم (CALL_PHONE) فعال نیست"
        }
        val numbers = parsePhoneNumbers(rawPhoneNumbers)
        if (numbers.isEmpty()) {
            return false to "شماره معتبری برای تماس وارد نشده است"
        }

        stopCallSequence()
        _isCallSequenceActive.value = true

        callSequenceJob = scope.launch {
            try {
                for (index in numbers.indices) {
                    val phone = numbers[index]
                    onStatusUpdate("در حال تماس با شماره ${index + 1} از ${numbers.size}: $phone")

                    val launched = launchSingleCall(phone)
                    if (!launched) {
                        onStatusUpdate("شروع تماس با $phone ناموفق بود؛ انتقال به شماره بعدی...")
                        delay(700L)
                        continue
                    }

                    if (index == numbers.lastIndex) {
                        // Last number dialed; await disconnect briefly so UI shows live state
                        if (hasPhoneStatePermission(context)) {
                            awaitCallEndedOrFailed()
                        } else {
                            delay(2000L)
                        }
                        onStatusUpdate("تماس با تمام شماره‌های فهرست (${numbers.size} شماره) انجام شد")
                        break
                    }

                    // Monitor if the callee rejected/hung up or call failed to connect
                    if (hasPhoneStatePermission(context)) {
                        awaitCallEndedOrFailed()
                        onStatusUpdate("تماس با $phone قطع یا بی‌پاسخ شد؛ شماره‌گیری نفر بعدی...")
                        delay(1300L)
                    } else {
                        // Without READ_PHONE_STATE fallback: allow ringing window before trying next
                        delay(20_000L)
                        onStatusUpdate("انتقال خودکار به شماره بعدی (${index + 2} از ${numbers.size})...")
                    }
                }
            } finally {
                _isCallSequenceActive.value = false
            }
        }

        return true to "تماس زنجیره‌ای با ${numbers.first()} شروع شد (${numbers.size} شماره)"
    }

    fun stopCallSequence() {
        callSequenceJob?.cancel()
        callSequenceJob = null
        _isCallSequenceActive.value = false
    }

    private fun launchSingleCall(cleanPhone: String): Boolean {
        return try {
            val callIntent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$cleanPhone")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(callIntent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun awaitCallEndedOrFailed() {
        val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            ?: run {
                delay(15_000L)
                return
            }

        val outcome = CompletableDeferred<Unit>()
        var sawOffhook = false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val callback = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                override fun onCallStateChanged(state: Int) {
                    when (state) {
                        TelephonyManager.CALL_STATE_OFFHOOK -> sawOffhook = true
                        TelephonyManager.CALL_STATE_IDLE -> {
                            if (sawOffhook && !outcome.isCompleted) {
                                outcome.complete(Unit)
                            }
                        }
                    }
                }
            }
            try {
                telephonyManager.registerTelephonyCallback(context.mainExecutor, callback)
                // Give up to 7s for OFFHOOK to engage; if it never connects, treat as failed
                val engaged = withTimeoutOrNull(7_000L) {
                    while (!sawOffhook && !outcome.isCompleted) {
                        delay(150L)
                    }
                    true
                } ?: false

                if (engaged && !outcome.isCompleted) {
                    // Wait for call to end/disconnect (hangup, busy, reject)
                    withTimeoutOrNull(65_000L) {
                        outcome.await()
                    }
                }
            } catch (_: SecurityException) {
                delay(18_000L)
            } catch (_: Exception) {
                delay(8_000L)
            } finally {
                try {
                    telephonyManager.unregisterTelephonyCallback(callback)
                } catch (_: Exception) {
                }
            }
        } else {
            awaitLegacyCallState(telephonyManager)
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun awaitLegacyCallState(telephonyManager: TelephonyManager) {
        val outcome = CompletableDeferred<Unit>()
        var sawOffhook = false
        val listener = object : android.telephony.PhoneStateListener() {
            override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                when (state) {
                    TelephonyManager.CALL_STATE_OFFHOOK -> sawOffhook = true
                    TelephonyManager.CALL_STATE_IDLE -> {
                        if (sawOffhook && !outcome.isCompleted) {
                            outcome.complete(Unit)
                        }
                    }
                }
            }
        }
        try {
            telephonyManager.listen(listener, android.telephony.PhoneStateListener.LISTEN_CALL_STATE)
            val engaged = withTimeoutOrNull(7_000L) {
                while (!sawOffhook && !outcome.isCompleted) {
                    delay(150L)
                }
                true
            } ?: false
            if (engaged && !outcome.isCompleted) {
                withTimeoutOrNull(65_000L) {
                    outcome.await()
                }
            }
        } catch (_: SecurityException) {
            delay(18_000L)
        } catch (_: Exception) {
            delay(8_000L)
        } finally {
            try {
                telephonyManager.listen(listener, android.telephony.PhoneStateListener.LISTEN_NONE)
            } catch (_: Exception) {
            }
        }
    }

    companion object {
        fun hasSmsPermission(context: Context): Boolean =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.SEND_SMS
            ) == PackageManager.PERMISSION_GRANTED

        fun hasCallPermission(context: Context): Boolean =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CALL_PHONE
            ) == PackageManager.PERMISSION_GRANTED

        fun hasPhoneStatePermission(context: Context): Boolean =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_PHONE_STATE
            ) == PackageManager.PERMISSION_GRANTED

        fun openAppSettingsForRestrictedPermissions(context: Context) {
            try {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Exception) {
            }
        }

        fun parsePhoneNumbers(raw: String): List<String> {
            return raw.split(',', '،', ';', '\n')
                .map { normalizePhoneNumber(it) }
                .filter { it.count { ch -> ch.isDigit() } >= 4 }
                .distinct()
        }

        fun normalizePhoneNumber(raw: String): String {
            val sb = StringBuilder()
            raw.trim().forEachIndexed { index, ch ->
                val mapped = when (ch) {
                    in '۰'..'۹' -> ('0'.code + (ch.code - '۰'.code)).toChar()
                    in '٠'..'٩' -> ('0'.code + (ch.code - '٠'.code)).toChar()
                    else -> ch
                }
                if (mapped.isDigit() || (mapped == '+' && sb.isEmpty() && index == 0)) {
                    sb.append(mapped)
                }
            }
            return sb.toString()
        }
    }
}
