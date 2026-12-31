package com.morph.app.ui.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.View
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesizes and plays a subtle, soothing "liquid droplet" UI tap sound purely
 * in code using Android's [AudioTrack] (PCM 16-bit mono, 44100 Hz) with zero
 * external audio files.
 *
 * Uses [AudioTrack.MODE_STREAM] for rock-solid compatibility across Android OEMs
 * (Samsung, OnePlus/OxygenOS, Xiaomi, Realme, Pixel) where `MODE_STATIC` +
 * `reloadStaticData()` can silently fail to replay.
 *
 * Uses [AudioAttributes.USAGE_MEDIA] so the sound works even when system "Touch
 * sounds" are turned off, while still respecting the user's media volume slider.
 */
object LiquidSoundPlayer {

    private const val TAG = "LiquidSoundPlayer"

    // --- Easy-to-tweak sound parameters ---
    const val SAMPLE_RATE_HZ: Int = 44_100
    const val START_FREQ_HZ: Double = 320.0
    const val END_FREQ_HZ: Double = 720.0
    const val SWEEP_DURATION_MS: Double = 85.0
    const val TOTAL_DURATION_MS: Int = 140
    const val FADE_IN_MS: Double = 10.0
    const val DECAY_RATE: Double = 4.0
    const val VOLUME: Double = 0.35 // Effective peak ~0.23 after envelope (soft & audible)

    private val lock = Any()
    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "morph-liquid-sound").apply { isDaemon = true }
    }

    @Volatile
    private var pcmBuffer: ShortArray? = null

    @Volatile
    private var audioTrack: AudioTrack? = null

    @Volatile
    private var enabled: Boolean = true

    /** Toggle UI sound playback globally if desired. */
    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
    }

    /**
     * Pre-warms the cached waveform and AudioTrack off the main thread.
     */
    fun preload() {
        executor.execute { ensureTrackInitialized() }
    }

    /**
     * Plays the subtle liquid droplet tap sound asynchronously.
     * Safe to call directly from Compose click handlers / UI thread.
     */
    fun playTap() {
        if (!enabled) return
        executor.execute {
            runCatching {
                val track = ensureTrackInitialized() ?: return@runCatching
                val samples = pcmBuffer ?: generateDropletPcm().also { pcmBuffer = it }
                synchronized(lock) {
                    if (track.state != AudioTrack.STATE_INITIALIZED) return@synchronized
                    if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                        track.play()
                    }
                    // Write synchronously on our dedicated daemon thread so the UI
                    // thread never blocks and rapid taps play cleanly without glitches.
                    val written = track.write(samples, 0, samples.size, AudioTrack.WRITE_BLOCKING)
                    if (written < 0) {
                        Log.w(TAG, "AudioTrack write returned error $written, recreating track")
                        recreateTrackLocked()
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed to play liquid droplet sound", err)
            }
        }
    }

    /**
     * Convenience helper that pairs the liquid droplet sound with a soft
     * native haptic tick (`HapticFeedbackConstants.CLOCK_TICK`).
     */
    fun playTapWithHaptic(view: View) {
        runCatching {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        playTap()
    }

    /**
     * Releases the underlying [AudioTrack] if the app wants to explicitly free
     * native audio resources.
     */
    fun release() {
        executor.execute {
            synchronized(lock) {
                recreateTrackLocked(createNew = false)
            }
        }
    }

    private fun recreateTrackLocked(createNew: Boolean = true): AudioTrack? {
        runCatching {
            audioTrack?.stop()
            audioTrack?.release()
        }
        audioTrack = null
        return if (createNew) buildAndStartTrackLocked() else null
    }

    private fun ensureTrackInitialized(): AudioTrack? {
        audioTrack?.let {
            if (it.state == AudioTrack.STATE_INITIALIZED) return it
        }
        synchronized(lock) {
            audioTrack?.let {
                if (it.state == AudioTrack.STATE_INITIALIZED) return it
            }
            return buildAndStartTrackLocked()
        }
    }

    private fun buildAndStartTrackLocked(): AudioTrack? {
        val samples = pcmBuffer ?: generateDropletPcm().also { pcmBuffer = it }
        val minBytes = AudioTrack.getMinBufferSize(
            SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(0)
        val bufferSizeBytes = maxOf(minBytes, samples.size * 2)

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val format = AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE_HZ)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufferSizeBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
                .apply {
                    if (state == AudioTrack.STATE_INITIALIZED) {
                        play()
                    }
                }
        }.onFailure { err ->
            Log.w(TAG, "AudioTrack init failed", err)
        }.getOrNull()

        if (track != null && track.state == AudioTrack.STATE_INITIALIZED) {
            audioTrack = track
            return track
        }
        return null
    }

    /**
     * Generates a soft rising sine-wave droplet sweep with a gentle fade-in
     * and smooth exponential decay tail so there is no click or pop.
     */
    internal fun generateDropletPcm(
        sampleRateHz: Int = SAMPLE_RATE_HZ,
        startFreqHz: Double = START_FREQ_HZ,
        endFreqHz: Double = END_FREQ_HZ,
        sweepDurationMs: Double = SWEEP_DURATION_MS,
        totalDurationMs: Int = TOTAL_DURATION_MS,
        fadeInMs: Double = FADE_IN_MS,
        decayRate: Double = DECAY_RATE,
        volume: Double = VOLUME
    ): ShortArray {
        val totalSamples = (sampleRateHz * (totalDurationMs / 1000.0)).toInt().coerceAtLeast(1)
        val sweepSamples = (sampleRateHz * (sweepDurationMs / 1000.0)).coerceAtLeast(1.0)
        val fadeInSamples = (sampleRateHz * (fadeInMs / 1000.0)).coerceAtLeast(1.0)
        val samples = ShortArray(totalSamples)

        var phase = 0.0
        val clampedVolume = volume.coerceIn(0.0, 1.0)

        for (i in 0 until totalSamples) {
            val sweepProgress = (i / sweepSamples).coerceIn(0.0, 1.0)
            val easedProgress = 1.0 - (1.0 - sweepProgress) * (1.0 - sweepProgress)
            val freq = startFreqHz + (endFreqHz - startFreqHz) * easedProgress

            phase += 2.0 * PI * freq / sampleRateHz
            val sine = sin(phase)

            val attack = if (i < fadeInSamples) {
                0.5 * (1.0 - cos(PI * (i / fadeInSamples)))
            } else {
                1.0
            }

            val normalizedTime = i.toDouble() / totalSamples
            val decay = exp(-decayRate * normalizedTime)

            val tailSamples = (sampleRateHz * 0.005).coerceAtLeast(1.0)
            val remaining = totalSamples - 1 - i
            val tailFade = if (remaining < tailSamples) remaining / tailSamples else 1.0

            val amplitude = sine * attack * decay * tailFade * clampedVolume
            samples[i] = (amplitude * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }

        return samples
    }
}
