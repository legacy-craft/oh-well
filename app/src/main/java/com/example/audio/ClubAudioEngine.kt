package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * 100% offline warm acoustic PCM sound synthesizer (zero external audio files).
 * Uses cascaded 2-pole low-pass filtering on noise and strictly rounded harmonic
 * envelopes to avoid any harsh or metallic overtones.
 */
class ClubAudioEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeDealTicks = AtomicInteger(0)

    @Volatile
    var isMuted: Boolean = false

    fun unlock() {
        // Placeholder hook called on user interaction
    }

    fun release() {
        scope.cancel()
    }

    /** Soft muted wool-felt tap when dealing each card round. */
    fun playDealTick() {
        if (isMuted) return
        if (activeDealTicks.incrementAndGet() > 4) {
            activeDealTicks.decrementAndGet()
            return
        }
        scope.launch {
            try {
                if (isMuted) return@launch
                val durationMs = 55
                val count = (sampleRate * durationMs) / 1000
                val buffer = ShortArray(count)
                val alpha = 0.08
                var lp1 = 0.0
                var lp2 = 0.0
                val bodyFreq = 115.0 + Random.nextDouble() * 24.0

                for (i in 0 until count) {
                    val t = i.toDouble() / sampleRate
                    val white = Random.nextDouble() * 2.0 - 1.0
                    lp1 += alpha * (white - lp1)
                    lp2 += alpha * (lp1 - lp2)
                    val attack = (t / 0.006).coerceAtMost(1.0)
                    val env = attack * exp(-t * 55.0)
                    val body = sin(2.0 * PI * bodyFreq * t) * 0.25 * exp(-t * 60.0)
                    val sample = (lp2 * env * 1.1 + body) * 0.52
                    buffer[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
                }
                playPcm(buffer)
            } finally {
                activeDealTicks.decrementAndGet()
            }
        }
    }

    /** Warm cushioned thump simulating a card landing on green baize felt. */
    fun playCardLay(isTrump: Boolean) {
        if (isMuted) return
        scope.launch {
            val durationMs = if (isTrump) 115 else 85
            val count = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(count)
            val pitchScale = 0.92 + Random.nextDouble() * 0.16
            val baseFreq = (if (isTrump) 104.0 else 128.0) * pitchScale
            val alpha = if (isTrump) 0.07 else 0.095
            var lp1 = 0.0
            var lp2 = 0.0

            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val attack = (t / 0.007).coerceAtMost(1.0)
                // Double-pole filtered soft wool noise (no metallic fizz)
                val white = Random.nextDouble() * 2.0 - 1.0
                lp1 += alpha * (white - lp1)
                lp2 += alpha * (lp1 - lp2)
                val noiseEnv = attack * exp(-t * if (isTrump) 32.0 else 44.0)
                // Rounded wooden-table thump
                val bodyFreq = baseFreq * exp(-t * 10.0)
                val body = sin(2.0 * PI * bodyFreq * t) * attack * exp(-t * if (isTrump) 22.0 else 30.0)
                val sample = lp2 * noiseEnv * 0.95 + body * (if (isTrump) 0.42 else 0.28)
                buffer[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.56).toInt().toShort()
            }
            playPcm(buffer)
        }
    }

    /** Gentle velvet felt whoosh when sweeping the 4 trick cards to the winner. */
    fun playTrickSweep() {
        if (isMuted) return
        scope.launch {
            val durationMs = 260
            val count = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(count)
            var lp1 = 0.0
            var lp2 = 0.0
            for (i in 0 until count) {
                val p = i.toDouble() / count
                val env = sin(PI * p) * sin(PI * p)
                val alpha = 0.04 + 0.06 * sin(PI * p)
                val white = Random.nextDouble() * 2.0 - 1.0
                lp1 += alpha * (white - lp1)
                lp2 += alpha * (lp1 - lp2)
                buffer[i] = ((lp2 * env * 1.45).coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.48).toInt().toShort()
            }
            playPcm(buffer)
        }
    }

    /** Soft two-stage deck split and cushioned re-stack thud. */
    fun playDeckCut() {
        if (isMuted) return
        scope.launch {
            val durationMs = 300
            val count = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(count)
            var lp1 = 0.0
            var lp2 = 0.0
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val white = Random.nextDouble() * 2.0 - 1.0
                val alpha = if (t < 0.15) 0.07 else 0.055
                lp1 += alpha * (white - lp1)
                lp2 += alpha * (lp1 - lp2)
                val slideEnv = if (t < 0.14) sin(PI * (t / 0.14)) * 0.95 else 0.0
                val stackT = (t - 0.17).coerceAtLeast(0.0)
                val stackNoise = if (t >= 0.17) lp2 * exp(-stackT * 30.0) * 1.1 else 0.0
                val stackThud = if (t >= 0.17) {
                    val atk = (stackT / 0.008).coerceAtMost(1.0)
                    sin(2.0 * PI * 102.0 * exp(-stackT * 8.0) * stackT) * atk * exp(-stackT * 26.0) * 0.34
                } else 0.0
                val sample = lp2 * slideEnv + stackNoise + stackThud
                buffer[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.56).toInt().toShort()
            }
            playPcm(buffer)
        }
    }

    /** Warm, sober mellow low A-minor triad (pure sine/warm octave, zero metallic beat). */
    fun playClassicOhWellChord() {
        if (isMuted) return
        scope.launch {
            val durationMs = 880
            val count = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(count)
            val freqs = doubleArrayOf(110.0, 164.81, 220.0, 261.63) // A2, E3, A3, C4
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val attack = (t / 0.065).coerceAtMost(1.0)
                val decay = exp(-t * 2.8)
                var sum = 0.0
                for (f in freqs) {
                    sum += sin(2.0 * PI * f * t)
                }
                val sample = (sum / freqs.size) * attack * decay
                buffer[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.38).toInt().toShort()
            }
            playPcm(buffer)
        }
    }

    /** Gentle rounded descending woodwind motif (pure soft tones, no tinny harmonics). */
    fun playModernMissedMotif() {
        if (isMuted) return
        scope.launch {
            val notes = doubleArrayOf(293.66, 261.63, 220.0) // D4 -> C4 -> A3
            val noteMs = 190
            val totalSamples = (sampleRate * noteMs * notes.size) / 1000
            val buffer = ShortArray(totalSamples)
            var idx = 0
            for (freq in notes) {
                val nCount = (sampleRate * noteMs) / 1000
                for (i in 0 until nCount) {
                    if (idx >= totalSamples) break
                    val t = i.toDouble() / sampleRate
                    val attack = (t / 0.025).coerceAtMost(1.0)
                    val release = (1.0 - (i.toDouble() / nCount)).coerceAtLeast(0.0)
                    val env = attack * release * exp(-t * 4.2)
                    val tone = sin(2.0 * PI * freq * t) * 0.88 + sin(2.0 * PI * freq * 0.5 * t) * 0.12
                    buffer[idx++] = (tone * env * 0.34 * Short.MAX_VALUE).toInt().toShort()
                }
            }
            playPcm(buffer)
        }
    }

    /** Warm, soft muted-horn "wah-wah-wah" sad trombone (no harsh sawtooth buzz). */
    fun playSadTrombone() {
        if (isMuted) return
        scope.launch {
            val segments = listOf(
                Triple(261.63, 254.0, 270), // C4
                Triple(246.94, 239.0, 270), // B3
                Triple(233.08, 225.0, 290), // Bb3
                Triple(220.00, 188.0, 640)  // A3 -> slide gently down
            )
            val gapMs = 55
            val gapSamples = (sampleRate * gapMs) / 1000
            val totalSamples = segments.sumOf { (sampleRate * it.third) / 1000 + gapSamples }
            val buffer = ShortArray(totalSamples)
            var idx = 0
            var phase = 0.0

            for ((segIndex, seg) in segments.withIndex()) {
                val (startF, endF, durMs) = seg
                val nSamples = (sampleRate * durMs) / 1000
                val isLast = segIndex == segments.lastIndex
                for (i in 0 until nSamples) {
                    if (idx >= totalSamples) break
                    val p = i.toDouble() / nSamples
                    val t = i.toDouble() / sampleRate
                    val vibrato = if (isLast) sin(2.0 * PI * 5.2 * t) * 3.8 * p else 0.0
                    val f = startF + (endF - startF) * p + vibrato
                    phase += 2.0 * PI * f / sampleRate
                    val attack = (p / 0.18).coerceAtMost(1.0)
                    val release = if (isLast) (1.0 - p * p).coerceAtLeast(0.0) else ((1.0 - p) / 0.25).coerceAtMost(1.0)
                    val env = attack * release
                    // Warm rounded horn: dominant fundamental + subtle gentle 2nd harmonic only
                    val horn = (sin(phase) * 0.82 + sin(phase * 2.0) * 0.18 * (0.5 + 0.5 * sin(PI * p)))
                    buffer[idx++] = (horn * env * 0.36 * Short.MAX_VALUE).toInt().toShort()
                }
                idx = (idx + gapSamples).coerceAtMost(totalSamples)
            }
            playPcm(buffer)
        }
    }

    private fun playPcm(pcm: ShortArray) {
        var track: AudioTrack? = null
        try {
            val byteSize = pcm.size * 2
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
                .setBufferSizeInBytes(byteSize.coerceAtLeast(2048))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            val sleepMs = ((pcm.size.toLong() * 1000L) / sampleRate) + 55L
            Thread.sleep(sleepMs)
            track.stop()
        } catch (_: Exception) {
            // AudioTrack may fail silently on headless/muted containers
        } finally {
            try {
                track?.release()
            } catch (_: Exception) {
            }
        }
    }
}
