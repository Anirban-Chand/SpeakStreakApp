/*
 * Feature: Duolingo-Grade Procedural Sound Effect Catalog (SoundEffect)
 *
 * Detailed Overview:
 * Enumerates the 7 interactive sound effects synthesized procedurally in 16-bit 44.1kHz mono PCM
 * by PcmSoundSynthesizer and played with sub-millisecond latency via SoundEffectsManager's
 * Android SoundPool—requiring ZERO external binary .mp3/.ogg/.wav assets:
 * 1. BUTTON_TAP: Crisp soft tactile pop (55ms pitch sweep 680Hz -> 420Hz) for Duo3DButton, word
 *    chips, multiple-choice cards, domain switcher, back buttons, and theme/sound toggles.
 * 2. MIC_START: Clean rising two-note blip (523Hz -> 784Hz, ~85ms) before speech capture starts.
 * 3. MIC_STOP: Clean soft falling two-note blip (784Hz -> 523Hz, ~85ms) when speech capture pauses/stops.
 * 4. ANSWER_CORRECT: Bright Duolingo-style rising chime (C5 -> E5 -> G5, ~220ms) on skill check pass.
 * 5. ANSWER_WRONG: Soft muted descending two-note boop (310Hz -> 230Hz, ~200ms) on skill check retry.
 * 6. LESSON_START: Energetic upbeat 3-note start arpeggio (C5 -> E5 -> G5, ~260ms) when opening a path node.
 * 7. LESSON_COMPLETE: Celebratory 4-note major fanfare chord (C5 -> E5 -> G5 -> C6, ~520ms) on lesson completion.
 *
 * Primary Use Cases:
 * 1. Cache File Mapping: Supplies deterministic WAV cache filenames under context.cacheDir.
 * 2. Gain Normalization: Pairs subtle button-tap gain with richer chime/fanfare gain from AppConfig.
 */
package com.speakstreak.app.audio

import com.speakstreak.app.config.AppConfig

/**
 * Semantic UI and gamification sound effects synthesized on-device and preloaded into SoundPool.
 *
 * @property cacheFileName Deterministic WAV filename stored inside context.cacheDir.
 * @property defaultGain Normalized [0f..1f] SoundPool left/right playback volume from AppConfig.
 */
enum class SoundEffect(
    val cacheFileName: String,
    val defaultGain: Float,
) {
    /** Crisp soft tactile pop (55ms sweep 680Hz -> 420Hz) for buttons, chips, and toggles. */
    BUTTON_TAP(
        cacheFileName = "button_tap.wav",
        defaultGain = AppConfig.SFX_BUTTON_TAP_VOLUME,
    ),

    /** Clean rising two-note blip (523Hz -> 784Hz, ~85ms) played before opening the microphone. */
    MIC_START(
        cacheFileName = "mic_start.wav",
        defaultGain = AppConfig.SFX_MASTER_VOLUME,
    ),

    /** Clean soft falling two-note blip (784Hz -> 523Hz, ~85ms) played when stopping the microphone. */
    MIC_STOP(
        cacheFileName = "mic_stop.wav",
        defaultGain = AppConfig.SFX_MASTER_VOLUME,
    ),

    /** Bright Duolingo-style rising chime (C5 -> E5 -> G5, ~220ms) on correct skill answers. */
    ANSWER_CORRECT(
        cacheFileName = "answer_correct.wav",
        defaultGain = AppConfig.SFX_MASTER_VOLUME,
    ),

    /** Soft muted descending two-note boop (310Hz -> 230Hz, ~200ms) on incorrect skill answers. */
    ANSWER_WRONG(
        cacheFileName = "answer_wrong.wav",
        defaultGain = AppConfig.SFX_MASTER_VOLUME,
    ),

    /** Energetic upbeat 3-note arpeggio (C5 -> E5 -> G5, ~260ms) when starting any path lesson. */
    LESSON_START(
        cacheFileName = "lesson_start.wav",
        defaultGain = AppConfig.SFX_MASTER_VOLUME,
    ),

    /** Celebratory 4-note major fanfare chord (C5 -> E5 -> G5 -> C6, ~520ms) on lesson completion. */
    LESSON_COMPLETE(
        cacheFileName = "lesson_complete.wav",
        defaultGain = AppConfig.SFX_MASTER_VOLUME,
    ),
}
