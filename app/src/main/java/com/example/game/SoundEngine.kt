package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight zero-asset PCM synthesizer generating dynamic engine RPM roar, gear shift harmonics,
 * tire screech during drifts, nitro turbine whoosh, countdown beeps, and collision crunch.
 */
class SoundEngine {
    private val sampleRate = 22050
    @Volatile var enabled: Boolean = true
    @Volatile private var running = false
    @Volatile private var engineActive = false
    @Volatile private var rpmNorm = 0.15f
    @Volatile private var throttle = 0f
    @Volatile private var driftIntensity = 0f
    @Volatile private var nitroIntensity = 0f

    @Volatile private var beepFreq = 0f
    @Volatile private var beepSamplesLeft = 0
    @Volatile private var crashSamplesLeft = 0

    private var thread: Thread? = null
    private var track: AudioTrack? = null

    fun start() {
        if (running) return
        running = true
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(2048)

        track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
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
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        runCatching { track?.play() }

        thread = Thread({
            val bufSize = 512
            val buf = ShortArray(bufSize)
            var phase1 = 0.0
            var phase2 = 0.0
            var beepPhase = 0.0
            var lastNoise = 0f
            val rng = Random(13)

            while (running) {
                if (!enabled || (!engineActive && beepSamplesLeft <= 0 && crashSamplesLeft <= 0)) {
                    buf.fill(0)
                    runCatching { track?.write(buf, 0, bufSize) }
                    try { Thread.sleep(16) } catch (_: InterruptedException) {}
                    continue
                }

                val r = rpmNorm.coerceIn(0f, 1.15f)
                val baseFreq = 58.0 + r * 175.0
                val th = throttle.coerceIn(0f, 1f)
                val dr = driftIntensity.coerceIn(0f, 1f)
                val ni = nitroIntensity.coerceIn(0f, 1f)

                for (i in 0 until bufSize) {
                    var sample = 0f

                    if (engineActive) {
                        phase1 += (2.0 * PI * baseFreq) / sampleRate
                        phase2 += (2.0 * PI * baseFreq * 2.02) / sampleRate
                        if (phase1 > 2.0 * PI) phase1 -= 2.0 * PI
                        if (phase2 > 2.0 * PI) phase2 -= 2.0 * PI

                        // Warm saw/harmonic supercar roar
                        val engine = (sin(phase1) * 0.55 + sin(phase2) * 0.30 + sin(phase1 * 3.0) * 0.15).toFloat()
                        val engineGain = 0.11f + th * 0.12f + ni * 0.08f
                        sample += engine * engineGain

                        val white = rng.nextFloat() * 2f - 1f
                        // Tire screech band-ish noise
                        if (dr > 0.05f) {
                            val screechTone = sin(phase2 * 5.2).toFloat() * 0.45f
                            sample += (white * 0.45f + screechTone * 0.55f) * dr * 0.15f
                        }
                        // Nitro jet whoosh (smoothed low-passed noise)
                        if (ni > 0.05f) {
                            lastNoise = lastNoise * 0.86f + white * 0.14f
                            sample += lastNoise * ni * 0.34f
                        }
                    }

                    // Crisp countdown / lap chime
                    if (beepSamplesLeft > 0) {
                        beepPhase += (2.0 * PI * beepFreq) / sampleRate
                        val env = (beepSamplesLeft / 2800f).coerceIn(0f, 1f)
                        sample += sin(beepPhase).toFloat() * 0.32f * env
                        beepSamplesLeft--
                    }

                    // Collision crunch
                    if (crashSamplesLeft > 0) {
                        val env = (crashSamplesLeft / 3400f).coerceIn(0f, 1f)
                        sample += (rng.nextFloat() * 2f - 1f) * 0.42f * env * env
                        crashSamplesLeft--
                    }

                    buf[i] = (sample.coerceIn(-0.98f, 0.98f) * 32000f).toInt().toShort()
                }

                runCatching { track?.write(buf, 0, bufSize) }
            }
        }, "ApexSoundThread").apply {
            isDaemon = true
            start()
        }
    }

    fun updateTelemetry(
        active: Boolean,
        rpm: Float,
        throttleInput: Float,
        drift: Float,
        nitro: Float,
    ) {
        engineActive = active
        rpmNorm = rpm
        throttle = throttleInput
        driftIntensity = drift
        nitroIntensity = nitro
    }

    fun playBeep(high: Boolean) {
        if (!enabled) return
        beepFreq = if (high) 880f else 440f
        beepSamplesLeft = if (high) 5200 else 3200
    }

    fun playLapChime() {
        if (!enabled) return
        beepFreq = 1046f
        beepSamplesLeft = 4800
    }

    fun playCrash() {
        if (!enabled) return
        crashSamplesLeft = 3600
    }

    fun release() {
        running = false
        thread?.interrupt()
        thread = null
        runCatching {
            track?.pause()
            track?.flush()
            track?.release()
        }
        track = null
    }
}
