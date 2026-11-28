/*
 * Feature: Zero-Asset Procedural 16-Bit 44.1kHz PCM Musical WAV Synthesizer (PcmSoundSynthesizer)
 *
 * Detailed Overview:
 * Procedurally synthesizes warm, musical Duolingo-grade UI sound effects in pure Kotlin without
 * shipping external binary audio files or falling back to harsh telephone ToneGenerator DTMF beeps.
 * Every clip is generated at 44,100 Hz, 16-bit signed little-endian mono PCM using:
 * - Phase-continuous fundamental sine waves enriched with a soft warm second harmonic (2f) and
 *   subtle bell-like third harmonic shimmer (3f) on chimes/fanfares.
 * - Click-free raised-cosine attack ramps (3.5ms–6ms), natural exponential musical decay envelopes,
 *   and gentle tail fade-outs eliminating speaker pops.
 * - Standard 44-byte RIFF/WAVE PCM headers cached once inside File(cacheDir, AppConfig.SFX_CACHE_SUBDIR)
 *   for instant SoundPool loading.
 *
 * Synthesized Sound Palette:
 * 1. BUTTON_TAP: 55ms crisp soft tactile pop (smooth sweep 680Hz -> 420Hz).
 * 2. MIC_START: 85ms clean rising two-note blip (C5 523.25Hz -> G5 783.99Hz).
 * 3. MIC_STOP: 85ms clean soft falling two-note blip (G5 783.99Hz -> C5 523.25Hz).
 * 4. ANSWER_CORRECT: 220ms bright rising major triad chime (C5 -> E5 -> G5).
 * 5. ANSWER_WRONG: 200ms soft muted descending two-note boop (310Hz -> 230Hz).
 * 6. LESSON_START: 260ms energetic upbeat 3-note start arpeggio (C5 -> E5 -> G5).
 * 7. LESSON_COMPLETE: 520ms celebratory 4-note C-major fanfare chord (C5 -> E5 -> G5 -> C6).
 *
 * Primary Use Cases:
 * 1. Background SoundPool Preloading: Generates and caches all 7 WAV clips on Dispatchers.IO.
 * 2. Deterministic JVM Unit Testing: Validates RIFF/WAVE headers, durations, and non-silent waveforms.
 */
package com.speakstreak.app.audio

import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.logging.SpeakStreakLogger
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Pure Kotlin procedural musical synthesizer producing valid 44.1kHz 16-bit mono WAV files.
 */
object PcmSoundSynthesizer {

    /** Standard RIFF/WAVE PCM header byte length. */
    const val WAV_HEADER_BYTES: Int = 44

    // Musical pitch frequencies (Hz) in equal temperament
    private const val NOTE_C5_HZ: Double = 523.25
    private const val NOTE_E5_HZ: Double = 659.25
    private const val NOTE_G5_HZ: Double = 783.99
    private const val NOTE_C6_HZ: Double = 1046.50

    /**
     * Descriptor for a single musical note layered onto a synthesized timeline.
     *
     * @property frequencyHz Fundamental pitch in Hertz.
     * @property startMs Onset time in milliseconds within the clip.
     * @property durationMs Active ringing window in milliseconds.
     * @property amplitude Peak normalized amplitude before mix scaling.
     * @property attackMs Anti-click raised-cosine attack duration in milliseconds.
     * @property decayTauMs Exponential decay time constant in milliseconds.
     * @property secondHarmonic Weight of the warm 2x octave harmonic.
     * @property thirdHarmonic Weight of the subtle 3x bell shimmer harmonic.
     */
    private data class ScheduledTone(
        val frequencyHz: Double,
        val startMs: Double,
        val durationMs: Double,
        val amplitude: Double,
        val attackMs: Double = 5.0,
        val decayTauMs: Double = 110.0,
        val secondHarmonic: Double = 0.22,
        val thirdHarmonic: Double = 0.05,
    )

    /**
     * Ensures all 7 SoundEffect WAV files exist and are non-empty inside [cacheRootDir],
     * generating any missing or invalid clip atomically.
     *
     * @param cacheRootDir Base cache directory (typically context.cacheDir).
     * @return Map associating every SoundEffect with its valid on-disk WAV File.
     */
    fun ensureCachedWavFiles(cacheRootDir: File): Map<SoundEffect, File> {
        SpeakStreakLogger.logFunctionCall(
            fn = "PcmSoundSynthesizer.ensureCachedWavFiles",
            params = mapOf("subdir" to AppConfig.SFX_CACHE_SUBDIR),
        )
        val sfxDir = File(cacheRootDir, AppConfig.SFX_CACHE_SUBDIR)
        if (!sfxDir.exists()) {
            sfxDir.mkdirs()
        }

        val result = LinkedHashMap<SoundEffect, File>(SoundEffect.entries.size)
        for (effect in SoundEffect.entries) {
            val targetFile = File(sfxDir, effect.cacheFileName)
            if (!targetFile.exists() || targetFile.length() <= WAV_HEADER_BYTES) {
                val wavBytes = synthesizeWavBytes(effect)
                targetFile.writeBytes(wavBytes)
            }
            result[effect] = targetFile
        }
        return result
    }

    /**
     * Synthesizes a complete 44-byte RIFF/WAVE header + 16-bit mono 44.1kHz PCM payload for [effect].
     *
     * @param effect Target SoundEffect to synthesize.
     * @return Complete valid WAV file byte array.
     */
    fun synthesizeWavBytes(effect: SoundEffect): ByteArray {
        SpeakStreakLogger.logFunctionCall(
            fn = "PcmSoundSynthesizer.synthesizeWavBytes",
            params = mapOf("effect" to effect.name),
        )
        val samples: ShortArray = when (effect) {
            SoundEffect.BUTTON_TAP -> synthesizeFrequencySweep(
                totalDurationMs = 55.0,
                startFreqHz = 680.0,
                endFreqHz = 420.0,
                amplitude = 0.68,
                attackMs = 3.0,
                decayTauMs = 17.0,
                secondHarmonic = 0.18,
            )

            SoundEffect.MIC_START -> renderLayeredTimeline(
                totalDurationMs = 85.0,
                tones = listOf(
                    ScheduledTone(
                        frequencyHz = NOTE_C5_HZ,
                        startMs = 0.0,
                        durationMs = 46.0,
                        amplitude = 0.62,
                        attackMs = 3.5,
                        decayTauMs = 28.0,
                        secondHarmonic = 0.20,
                    ),
                    ScheduledTone(
                        frequencyHz = NOTE_G5_HZ,
                        startMs = 38.0,
                        durationMs = 47.0,
                        amplitude = 0.72,
                        attackMs = 3.5,
                        decayTauMs = 32.0,
                        secondHarmonic = 0.22,
                    ),
                ),
            )

            SoundEffect.MIC_STOP -> renderLayeredTimeline(
                totalDurationMs = 85.0,
                tones = listOf(
                    ScheduledTone(
                        frequencyHz = NOTE_G5_HZ,
                        startMs = 0.0,
                        durationMs = 45.0,
                        amplitude = 0.62,
                        attackMs = 3.5,
                        decayTauMs = 26.0,
                        secondHarmonic = 0.18,
                    ),
                    ScheduledTone(
                        frequencyHz = NOTE_C5_HZ,
                        startMs = 38.0,
                        durationMs = 47.0,
                        amplitude = 0.64,
                        attackMs = 3.5,
                        decayTauMs = 30.0,
                        secondHarmonic = 0.18,
                    ),
                ),
            )

            SoundEffect.ANSWER_CORRECT -> renderLayeredTimeline(
                totalDurationMs = 220.0,
                tones = listOf(
                    ScheduledTone(
                        frequencyHz = NOTE_C5_HZ,
                        startMs = 0.0,
                        durationMs = 110.0,
                        amplitude = 0.48,
                        attackMs = 4.5,
                        decayTauMs = 70.0,
                        secondHarmonic = 0.24,
                        thirdHarmonic = 0.06,
                    ),
                    ScheduledTone(
                        frequencyHz = NOTE_E5_HZ,
                        startMs = 52.0,
                        durationMs = 125.0,
                        amplitude = 0.52,
                        attackMs = 4.5,
                        decayTauMs = 80.0,
                        secondHarmonic = 0.24,
                        thirdHarmonic = 0.06,
                    ),
                    ScheduledTone(
                        frequencyHz = NOTE_G5_HZ,
                        startMs = 104.0,
                        durationMs = 116.0,
                        amplitude = 0.64,
                        attackMs = 4.5,
                        decayTauMs = 92.0,
                        secondHarmonic = 0.24,
                        thirdHarmonic = 0.07,
                    ),
                ),
            )

            SoundEffect.ANSWER_WRONG -> renderLayeredTimeline(
                totalDurationMs = 200.0,
                tones = listOf(
                    ScheduledTone(
                        frequencyHz = 310.0,
                        startMs = 0.0,
                        durationMs = 102.0,
                        amplitude = 0.56,
                        attackMs = 5.5,
                        decayTauMs = 68.0,
                        secondHarmonic = 0.15,
                        thirdHarmonic = 0.0,
                    ),
                    ScheduledTone(
                        frequencyHz = 230.0,
                        startMs = 88.0,
                        durationMs = 112.0,
                        amplitude = 0.58,
                        attackMs = 5.5,
                        decayTauMs = 78.0,
                        secondHarmonic = 0.14,
                        thirdHarmonic = 0.0,
                    ),
                ),
            )

            SoundEffect.LESSON_START -> renderLayeredTimeline(
                totalDurationMs = 260.0,
                tones = listOf(
                    ScheduledTone(
                        frequencyHz = NOTE_C5_HZ,
                        startMs = 0.0,
                        durationMs = 120.0,
                        amplitude = 0.46,
                        attackMs = 4.5,
                        decayTauMs = 75.0,
                        secondHarmonic = 0.22,
                        thirdHarmonic = 0.05,
                    ),
                    ScheduledTone(
                        frequencyHz = NOTE_E5_HZ,
                        startMs = 66.0,
                        durationMs = 135.0,
                        amplitude = 0.50,
                        attackMs = 4.5,
                        decayTauMs = 85.0,
                        secondHarmonic = 0.22,
                        thirdHarmonic = 0.05,
                    ),
                    ScheduledTone(
                        frequencyHz = NOTE_G5_HZ,
                        startMs = 132.0,
                        durationMs = 128.0,
                        amplitude = 0.62,
                        attackMs = 4.5,
                        decayTauMs = 98.0,
                        secondHarmonic = 0.24,
                        thirdHarmonic = 0.06,
                    ),
                ),
            )

            SoundEffect.LESSON_COMPLETE -> renderLayeredTimeline(
                totalDurationMs = 520.0,
                tones = listOf(
                    ScheduledTone(
                        frequencyHz = NOTE_C5_HZ,
                        startMs = 0.0,
                        durationMs = 520.0,
                        amplitude = 0.34,
                        attackMs = 5.0,
                        decayTauMs = 240.0,
                        secondHarmonic = 0.22,
                        thirdHarmonic = 0.05,
                    ),
                    ScheduledTone(
                        frequencyHz = NOTE_E5_HZ,
                        startMs = 74.0,
                        durationMs = 446.0,
                        amplitude = 0.36,
                        attackMs = 5.0,
                        decayTauMs = 230.0,
                        secondHarmonic = 0.22,
                        thirdHarmonic = 0.05,
                    ),
                    ScheduledTone(
                        frequencyHz = NOTE_G5_HZ,
                        startMs = 148.0,
                        durationMs = 372.0,
                        amplitude = 0.40,
                        attackMs = 5.0,
                        decayTauMs = 225.0,
                        secondHarmonic = 0.22,
                        thirdHarmonic = 0.06,
                    ),
                    ScheduledTone(
                        frequencyHz = NOTE_C6_HZ,
                        startMs = 222.0,
                        durationMs = 298.0,
                        amplitude = 0.50,
                        attackMs = 5.0,
                        decayTauMs = 220.0,
                        secondHarmonic = 0.20,
                        thirdHarmonic = 0.06,
                    ),
                ),
            )
        }

        return wrapPcmSamplesInWav(samples = samples, sampleRateHz = AppConfig.SFX_SAMPLE_RATE_HZ)
    }

    /**
     * Synthesizes a smooth phase-continuous frequency sweep with soft 2nd harmonic and raised-cosine
     * attack/tail envelope (ideal for Duolingo's crisp tactile pop).
     */
    private fun synthesizeFrequencySweep(
        totalDurationMs: Double,
        startFreqHz: Double,
        endFreqHz: Double,
        amplitude: Double,
        attackMs: Double,
        decayTauMs: Double,
        secondHarmonic: Double,
    ): ShortArray {
        val sampleRate = AppConfig.SFX_SAMPLE_RATE_HZ
        val totalSamples = ((totalDurationMs / 1_000.0) * sampleRate).roundToInt().coerceAtLeast(1)
        val output = ShortArray(totalSamples)
        var phase = 0.0

        for (i in 0 until totalSamples) {
            val tMs = (i.toDouble() / sampleRate) * 1_000.0
            val progress = (i.toDouble() / totalSamples.toDouble()).coerceIn(0.0, 1.0)
            val instantFreq = startFreqHz + (endFreqHz - startFreqHz) * progress
            phase += (2.0 * PI * instantFreq) / sampleRate

            val env = computeSmoothEnvelope(
                localMs = tMs,
                durationMs = totalDurationMs,
                attackMs = attackMs,
                decayTauMs = decayTauMs,
            )
            val rawWave = sin(phase) + (secondHarmonic * sin(2.0 * phase))
            val normalizedWave = (rawWave / (1.0 + secondHarmonic)) * amplitude * env
            output[i] = floatToPcm16(normalizedWave)
        }
        return output
    }

    /**
     * Renders and mixes one or more overlapping ScheduledTones onto a 44.1kHz mono PCM timeline.
     */
    private fun renderLayeredTimeline(
        totalDurationMs: Double,
        tones: List<ScheduledTone>,
    ): ShortArray {
        val sampleRate = AppConfig.SFX_SAMPLE_RATE_HZ
        val totalSamples = ((totalDurationMs / 1_000.0) * sampleRate).roundToInt().coerceAtLeast(1)
        val mixBuffer = DoubleArray(totalSamples)

        for (tone in tones) {
            val startIdx = ((tone.startMs / 1_000.0) * sampleRate).roundToInt().coerceIn(0, totalSamples)
            val endIdx = (((tone.startMs + tone.durationMs) / 1_000.0) * sampleRate)
                .roundToInt()
                .coerceIn(startIdx, totalSamples)
            val harmonicNorm = 1.0 + tone.secondHarmonic + tone.thirdHarmonic
            var phase = 0.0
            val phaseStep = (2.0 * PI * tone.frequencyHz) / sampleRate

            for (idx in startIdx until endIdx) {
                val localMs = ((idx - startIdx).toDouble() / sampleRate) * 1_000.0
                val env = computeSmoothEnvelope(
                    localMs = localMs,
                    durationMs = tone.durationMs,
                    attackMs = tone.attackMs,
                    decayTauMs = tone.decayTauMs,
                )
                val wave = sin(phase) +
                    (tone.secondHarmonic * sin(2.0 * phase)) +
                    (tone.thirdHarmonic * sin(3.0 * phase))
                mixBuffer[idx] += (wave / harmonicNorm) * tone.amplitude * env
                phase += phaseStep
            }
        }

        // Prevent clipping if sustained fanfare chords exceed 0.96 peak
        val peak = mixBuffer.maxOfOrNull { kotlin.math.abs(it) } ?: 0.0
        val headroomScale = if (peak > 0.94) 0.94 / peak else 1.0

        val pcm = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            pcm[i] = floatToPcm16(mixBuffer[i] * headroomScale)
        }
        return pcm
    }

    /**
     * Computes a click-free raised-cosine attack + exponential musical decay + 5ms tail fade-out.
     */
    private fun computeSmoothEnvelope(
        localMs: Double,
        durationMs: Double,
        attackMs: Double,
        decayTauMs: Double,
    ): Double {
        val attack = if (localMs < attackMs && attackMs > 0.0) {
            0.5 * (1.0 - cos(PI * (localMs / attackMs)))
        } else {
            1.0
        }
        val decayElapsed = (localMs - attackMs).coerceAtLeast(0.0)
        val decay = exp(-decayElapsed / decayTauMs.coerceAtLeast(1.0))

        val releaseWindowMs = 6.0
        val remainingMs = (durationMs - localMs).coerceAtLeast(0.0)
        val tailFade = if (remainingMs < releaseWindowMs) {
            0.5 * (1.0 - cos(PI * (remainingMs / releaseWindowMs)))
        } else {
            1.0
        }
        return (attack * decay * tailFade).coerceIn(0.0, 1.0)
    }

    /**
     * Clamps a normalized [-1.0..1.0] sample to a signed 16-bit PCM Short.
     */
    private fun floatToPcm16(value: Double): Short {
        val clamped = value.coerceIn(-1.0, 1.0)
        val scaled = (clamped * 32_767.0).roundToInt()
        return scaled.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }

    /**
     * Wraps 16-bit signed mono PCM samples in a valid 44-byte little-endian RIFF/WAVE header.
     *
     * @param samples Mono 16-bit PCM sample buffer.
     * @param sampleRateHz Sample rate in Hz (44,100).
     * @return Complete WAV byte array ready for SoundPool.load(path, 1).
     */
    fun wrapPcmSamplesInWav(samples: ShortArray, sampleRateHz: Int): ByteArray {
        val channels = AppConfig.SFX_CHANNELS
        val bitsPerSample = AppConfig.SFX_BITS_PER_SAMPLE
        val byteRate = sampleRateHz * channels * (bitsPerSample / 8)
        val blockAlign = (channels * (bitsPerSample / 8)).toShort()
        val dataByteSize = samples.size * 2
        val riffChunkSize = 36 + dataByteSize

        val buffer = ByteBuffer
            .allocate(WAV_HEADER_BYTES + dataByteSize)
            .order(ByteOrder.LITTLE_ENDIAN)

        // RIFF descriptor
        buffer.put('R'.code.toByte())
        buffer.put('I'.code.toByte())
        buffer.put('F'.code.toByte())
        buffer.put('F'.code.toByte())
        buffer.putInt(riffChunkSize)
        buffer.put('W'.code.toByte())
        buffer.put('A'.code.toByte())
        buffer.put('V'.code.toByte())
        buffer.put('E'.code.toByte())

        // fmt sub-chunk (16-byte PCM)
        buffer.put('f'.code.toByte())
        buffer.put('m'.code.toByte())
        buffer.put('t'.code.toByte())
        buffer.put(' '.code.toByte())
        buffer.putInt(16)
        buffer.putShort(1.toShort()) // AudioFormat = 1 (Linear PCM)
        buffer.putShort(channels.toShort())
        buffer.putInt(sampleRateHz)
        buffer.putInt(byteRate)
        buffer.putShort(blockAlign)
        buffer.putShort(bitsPerSample.toShort())

        // data sub-chunk
        buffer.put('d'.code.toByte())
        buffer.put('a'.code.toByte())
        buffer.put('t'.code.toByte())
        buffer.put('a'.code.toByte())
        buffer.putInt(dataByteSize)

        for (sample in samples) {
            buffer.putShort(sample)
        }
        return buffer.array()
    }
}
