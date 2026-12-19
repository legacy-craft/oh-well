package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * 100% offline procedural PCM sound engine (Android AudioTrack, zero external audio assets).
 * Synthesizes:
 * - Card placement thump on green baize felt (subtle pitch jitter, fuller body for trumps)
 * - Trick collection soft felt whoosh/rustle
 * - Classic 1930 missed bid sober low club chord
 * - Modern missed bid ironic descending motif
 * - Modern "0 bid, 1 trick" sad trombone wah-wah-wah
 */
class ClubAudioEngine {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var isMuted: Boolean = false

    @Volatile
    private var unlocked: Boolean = false

    fun unlock() {
        unlocked = true
    }

    fun playCardLay(isTrump: Boolean) {
        if (isMuted) return
        unlocked = true
        scope.launch {
            val durationMs = if (isTrump) 115 else 85
            val count = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(count)
            val pitchScale = 0.90 + Random.nextDouble() * 0.22
            val baseFreq = (if (isTrump) 118.0 else 152.0) * pitchScale
            var lpState = 0.0
            val lpAlpha = if (isTrump) 0.19 else 0.25

            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                // Filtered noise simulating wool felt brush
                val white = Random.nextDouble() * 2.0 - 1.0
                lpState += lpAlpha * (white - lpState)
                val noiseEnv = exp(-t * if (isTrump) 32.0 else 44.0)
                // Warm body thump
                val bodyFreq = baseFreq * exp(-t * 14.0)
                val body = sin(2.0 * PI * bodyFreq * t) * exp(-t * if (isTrump) 26.0 else 36.0)
                val sample = (lpState * noiseEnv * 0.55 + body * (if (isTrump) 0.62 else 0.44))
                buffer[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.72).toInt().toShort()
            }
            playPcm(buffer)
        }
    }

    fun playTrickSweep() {
        if (isMuted) return
        unlocked = true
        scope.launch {
            val durationMs = 240
            val count = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(count)
            var lpState = 0.0
            for (i in 0 until count) {
                val p = i.toDouble() / count
                val env = sin(PI * p) * sin(PI * p)
                val alpha = 0.08 + 0.18 * sin(PI * p)
                val white = Random.nextDouble() * 2.0 - 1.0
                lpState += alpha * (white - lpState)
                buffer[i] = (lpState * env * 0.62 * Short.MAX_VALUE).toInt().toShort()
            }
            playPcm(buffer)
        }
    }

    fun playDeckCut() {
        if (isMuted) return
        unlocked = true
        scope.launch {
            val durationMs = 270
            val count = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(count)
            var lpState = 0.0
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val white = Random.nextDouble() * 2.0 - 1.0
                val alpha = if (t < 0.14) 0.22 else 0.16
                lpState += alpha * (white - lpState)
                // Stage 1: crisp split slide; Stage 2: re-stack soft thud on green baize
                val slideEnv = if (t < 0.13) sin(PI * (t / 0.13)) * 0.55 else 0.0
                val stackT = (t - 0.15).coerceAtLeast(0.0)
                val stackNoise = if (t >= 0.15) lpState * exp(-stackT * 36.0) * 0.65 else 0.0
                val stackThud = if (t >= 0.15) {
                    sin(2.0 * PI * 128.0 * exp(-stackT * 10.0) * stackT) * exp(-stackT * 30.0) * 0.42
                } else 0.0
                val sample = lpState * slideEnv + stackNoise + stackThud
                buffer[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.72).toInt().toShort()
            }
            playPcm(buffer)
        }
    }

    fun playClassicOhWellChord() {
        if (isMuted) return
        unlocked = true
        scope.launch {
            val durationMs = 820
            val count = (sampleRate * durationMs) / 1000
            val buffer = ShortArray(count)
            // Sober English club minor-6th low chord (D3, F3, A3, B2)
            val freqs = doubleArrayOf(123.47, 146.83, 174.61, 220.0)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val attack = (t / 0.04).coerceAtMost(1.0)
                val decay = exp(-t * 3.1)
                var sum = 0.0
                for (f in freqs) {
                    sum += sin(2.0 * PI * f * t) * 0.75 + sin(2.0 * PI * f * 2.0 * t) * 0.12
                }
                val sample = (sum / freqs.size) * attack * decay
                buffer[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.55).toInt().toShort()
            }
            playPcm(buffer)
        }
    }

    fun playModernMissedMotif() {
        if (isMuted) return
        unlocked = true
        scope.launch {
            val notes = doubleArrayOf(311.13, 277.18, 246.94) // Eb4 -> C#4 -> B3 ironic drop
            val noteMs = 155
            val totalSamples = (sampleRate * noteMs * notes.size) / 1000
            val buffer = ShortArray(totalSamples)
            var idx = 0
            for (freq in notes) {
                val nCount = (sampleRate * noteMs) / 1000
                for (i in 0 until nCount) {
                    if (idx >= totalSamples) break
                    val t = i.toDouble() / sampleRate
                    val env = (t / 0.015).coerceAtMost(1.0) * exp(-t * 7.5)
                    val tone = sin(2.0 * PI * freq * t) * 0.75 +
                        sin(2.0 * PI * freq * 2.0 * t) * 0.18 +
                        sin(2.0 * PI * freq * 3.0 * t) * 0.07
                    buffer[idx++] = (tone * env * 0.48 * Short.MAX_VALUE).toInt().toShort()
                }
            }
            playPcm(buffer)
        }
    }

    fun playSadTrombone() {
        if (isMuted) return
        unlocked = true
        scope.launch {
            // Classic "wah - wah - wah - waaaah" (D4 -> C#4 -> C4 -> B3 glide with vibrato)
            val segments = listOf(
                Triple(293.66, 286.0, 260),
                Triple(277.18, 270.0, 260),
                Triple(261.63, 255.0, 270),
                Triple(246.94, 212.0, 620)
            )
            val gapMs = 45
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
                    val vibrato = if (isLast) sin(2.0 * PI * 6.0 * t) * 5.0 * p else 0.0
                    val f = startF + (endF - startF) * p + vibrato
                    phase += 2.0 * PI * f / sampleRate
                    val attack = (p / 0.12).coerceAtMost(1.0)
                    val release = if (isLast) (1.0 - p * p).coerceAtLeast(0.0) else ((1.0 - p) / 0.2).coerceAtMost(1.0)
                    val env = attack * release
                    // Warm brass-like harmonic stack (muted sawtooth feel)
                    val brass = (sin(phase) * 0.60 +
                        sin(phase * 2.0) * 0.28 +
                        sin(phase * 3.0) * 0.16 +
                        sin(phase * 4.0) * 0.08) * (0.65 + 0.35 * sin(PI * p))
                    buffer[idx++] = (brass * env * 0.45 * Short.MAX_VALUE).toInt().toShort()
                }
                idx = (idx + gapSamples).coerceAtMost(totalSamples)
            }
            playPcm(buffer)
        }
    }

    private fun playPcm(pcm: ShortArray) {
        try {
            val byteSize = pcm.size * 2
            val track = AudioTrack.Builder()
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
            val sleepMs = ((pcm.size.toLong() * 1000L) / sampleRate) + 120L
            Thread.sleep(sleepMs)
            track.stop()
            track.release()
        } catch (_: Exception) {
            // AudioTrack may fail silently on headless/muted containers
        }
    }
}
