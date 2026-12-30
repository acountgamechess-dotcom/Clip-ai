package com.example.ui.motion

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class UiSoundType(val minCooldownMs: Long) {
    CLICK(50L),
    SOFT_TAP(45L),
    TOGGLE_ON(70L),
    TOGGLE_OFF(70L),
    SLIDER_TICK(80L),
    DROPDOWN_OPEN(90L),
    DROPDOWN_CLOSE(90L),
    TAB_SWITCH(65L),
    DRAG_PICK(90L),
    DRAG_DROP(90L),
    SUCCESS(180L),
    ERROR(200L)
}

/**
 * Lightweight, zero-permission, low-latency synthesized UI sound engine.
 * Prevents overlapping playback with per-type cooldowns and a single active track guard.
 */
class UiSoundEngine {

    private val sampleRate = 22_050
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "KlipAI-UiSound").apply { isDaemon = true }
    }
    private val released = AtomicBoolean(false)
    private val enabled = AtomicBoolean(true)
    private val lastPlayedMs = mutableMapOf<UiSoundType, AtomicLong>().apply {
        UiSoundType.entries.forEach { put(it, AtomicLong(0L)) }
    }
    private val lastGlobalMs = AtomicLong(0L)
    private val activeTrack = AtomicReference<AudioTrack?>(null)

    private val audioAttributes: AudioAttributes by lazy {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }

    private val audioFormat: AudioFormat by lazy {
        AudioFormat.Builder()
            .setSampleRate(sampleRate)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
    }

    private val pcmCache: Map<UiSoundType, ShortArray> by lazy {
        mapOf(
            UiSoundType.CLICK to synthPop(freqStart = 760.0, freqEnd = 420.0, durationMs = 28, amp = 0.24, decay = 95.0),
            UiSoundType.SOFT_TAP to synthPop(freqStart = 580.0, freqEnd = 360.0, durationMs = 20, amp = 0.16, decay = 130.0),
            UiSoundType.TOGGLE_ON to synthDualTone(f1 = 520.0, f2 = 860.0, durationMs = 70, amp = 0.22),
            UiSoundType.TOGGLE_OFF to synthDualTone(f1 = 760.0, f2 = 440.0, durationMs = 68, amp = 0.20),
            UiSoundType.SLIDER_TICK to synthPop(freqStart = 1150.0, freqEnd = 820.0, durationMs = 14, amp = 0.11, decay = 180.0),
            UiSoundType.DROPDOWN_OPEN to synthSweep(freqStart = 390.0, freqEnd = 680.0, durationMs = 82, amp = 0.18),
            UiSoundType.DROPDOWN_CLOSE to synthSweep(freqStart = 640.0, freqEnd = 340.0, durationMs = 76, amp = 0.16),
            UiSoundType.TAB_SWITCH to synthPop(freqStart = 640.0, freqEnd = 900.0, durationMs = 34, amp = 0.16, decay = 80.0),
            UiSoundType.DRAG_PICK to synthPop(freqStart = 420.0, freqEnd = 620.0, durationMs = 40, amp = 0.20, decay = 75.0),
            UiSoundType.DRAG_DROP to synthPop(freqStart = 520.0, freqEnd = 260.0, durationMs = 48, amp = 0.22, decay = 65.0),
            UiSoundType.SUCCESS to synthDualTone(f1 = 587.3, f2 = 880.0, durationMs = 155, amp = 0.22),
            UiSoundType.ERROR to synthDualTone(f1 = 310.0, f2 = 220.0, durationMs = 165, amp = 0.22)
        )
    }

    fun setEnabled(isEnabled: Boolean) {
        enabled.set(isEnabled)
    }

    fun play(type: UiSoundType) {
        if (released.get() || !enabled.get()) return
        val now = SystemClock.uptimeMillis()

        // Global anti-spam gate (prevents sound flooding during rapid taps/recomposition)
        val prevGlobal = lastGlobalMs.get()
        if (type != UiSoundType.SUCCESS && type != UiSoundType.ERROR && now - prevGlobal < 32L) return

        val bucket = lastPlayedMs[type] ?: return
        val prev = bucket.get()
        if (now - prev < type.minCooldownMs) return
        if (!bucket.compareAndSet(prev, now)) return
        lastGlobalMs.set(now)

        executor.execute {
            if (released.get() || !enabled.get()) return@execute
            playBufferInternal(pcmCache[type] ?: return@execute)
        }
    }

    private fun playBufferInternal(samples: ShortArray) {
        runCatching {
            activeTrack.getAndSet(null)?.let { old ->
                runCatching {
                    old.stop()
                    old.release()
                }
            }

            val byteSize = samples.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(audioAttributes)
                .setAudioFormat(audioFormat)
                .setBufferSizeInBytes(byteSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                track.release()
                return
            }

            track.write(samples, 0, samples.size)
            track.setNotificationMarkerPosition(samples.size)
            track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                override fun onMarkerReached(t: AudioTrack?) {
                    if (t != null && activeTrack.compareAndSet(t, null)) {
                        runCatching { t.release() }
                    } else {
                        runCatching { t?.release() }
                    }
                }

                override fun onPeriodicNotification(t: AudioTrack?) {}
            })
            activeTrack.set(track)
            track.play()
        }
    }

    fun release() {
        if (!released.compareAndSet(false, true)) return
        executor.execute {
            activeTrack.getAndSet(null)?.let { old ->
                runCatching {
                    old.stop()
                    old.release()
                }
            }
        }
        executor.shutdown()
    }

    private fun synthPop(freqStart: Double, freqEnd: Double, durationMs: Int, amp: Double, decay: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val progress = i.toDouble() / count.coerceAtLeast(1)
            val freq = freqStart + (freqEnd - freqStart) * progress
            phase += 2.0 * PI * freq / sampleRate
            val attack = (i.toDouble() / (sampleRate * 0.002).coerceAtLeast(1.0)).coerceIn(0.0, 1.0)
            val env = attack * exp(-t * decay)
            out[i] = (sin(phase) * env * amp * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthSweep(freqStart: Double, freqEnd: Double, durationMs: Int, amp: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val progress = i.toDouble() / count.coerceAtLeast(1)
            val eased = progress * (2.0 - progress)
            val freq = freqStart + (freqEnd - freqStart) * eased
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(progress * PI)
            out[i] = (sin(phase) * env * env * amp * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthDualTone(f1: Double, f2: Double, durationMs: Int, amp: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val split = (count * 0.44).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val inFirst = i < split
            val freq = if (inFirst) f1 else f2
            phase += 2.0 * PI * freq / sampleRate
            val localPos = if (inFirst) i.toDouble() / split else (i - split).toDouble() / (count - split).coerceAtLeast(1)
            val attack = (localPos * 14.0).coerceIn(0.0, 1.0)
            val decay = exp(-localPos * (if (inFirst) 2.2 else 3.4))
            val sample = (sin(phase) + 0.16 * sin(phase * 2.0)) / 1.16
            out[i] = (sample * attack * decay * amp * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }
}
