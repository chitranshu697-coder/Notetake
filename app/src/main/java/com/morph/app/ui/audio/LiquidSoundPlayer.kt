package com.morph.app.ui.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.view.HapticFeedbackConstants
import android.view.View
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesizes and plays a subtle, soothing "liquid droplet" UI tap sound purely
 * in code using Android's [AudioTrack] (PCM 16-bit mono, 44100 Hz) with zero
 * external audio files.
 *
 * The PCM waveform is generated once and cached in memory. Playback runs on a
 * single background executor so calls from the UI thread never drop frames, and
 * rapid consecutive taps restart cleanly without glitches or crashes.
 */
object LiquidSoundPlayer {

    // --- Easy-to-tweak sound parameters ---
    const val SAMPLE_RATE_HZ: Int = 44_100
    const val START_FREQ_HZ: Double = 320.0
    const val END_FREQ_HZ: Double = 680.0
    const val SWEEP_DURATION_MS: Double = 80.0
    const val TOTAL_DURATION_MS: Int = 135
    const val FADE_IN_MS: Double = 12.0
    const val DECAY_RATE: Double = 4.6
    const val VOLUME: Double = 0.18 // ~18% peak amplitude (soft & subtle)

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
     * Calling this is optional — [playTap] also lazily initializes on first use.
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
                synchronized(lock) {
                    if (track.state != AudioTrack.STATE_INITIALIZED) return@synchronized
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.stop()
                    }
                    track.reloadStaticData()
                    track.play()
                }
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
                runCatching {
                    audioTrack?.stop()
                    audioTrack?.release()
                }
                audioTrack = null
            }
        }
    }

    private fun ensureTrackInitialized(): AudioTrack? {
        audioTrack?.let {
            if (it.state == AudioTrack.STATE_INITIALIZED) return it
        }
        synchronized(lock) {
            audioTrack?.let {
                if (it.state == AudioTrack.STATE_INITIALIZED) return it
            }

            val samples = pcmBuffer ?: generateDropletPcm().also { pcmBuffer = it }
            val bufferSizeBytes = samples.size * 2

            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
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
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                    .apply {
                        if (state == AudioTrack.STATE_INITIALIZED) {
                            write(samples, 0, samples.size)
                        }
                    }
            }.getOrNull()

            if (track != null && track.state == AudioTrack.STATE_INITIALIZED) {
                audioTrack = track
                return track
            }
            return null
        }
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
            // Smooth ease-out pitch ramp from startFreqHz up to endFreqHz
            val sweepProgress = (i / sweepSamples).coerceIn(0.0, 1.0)
            val easedProgress = 1.0 - (1.0 - sweepProgress) * (1.0 - sweepProgress)
            val freq = startFreqHz + (endFreqHz - startFreqHz) * easedProgress

            phase += 2.0 * PI * freq / sampleRateHz
            val sine = sin(phase)

            // Gentle cosine-like fade-in (first 12 ms) to avoid any start click
            val attack = if (i < fadeInSamples) {
                0.5 * (1.0 - kotlin.math.cos(PI * (i / fadeInSamples)))
            } else {
                1.0
            }

            // Smooth exponential decay tail reaching near-zero at the end
            val normalizedTime = i.toDouble() / totalSamples
            val decay = exp(-decayRate * normalizedTime)

            // Extra tiny tail taper on the final 5 ms to guarantee zero pop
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
