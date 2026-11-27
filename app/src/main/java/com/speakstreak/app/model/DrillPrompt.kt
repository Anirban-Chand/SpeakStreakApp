/*
 * Feature: Workplace Drill Prompt Model (DrillPrompt)
 *
 * Detailed Overview:
 * Models a single 60-second Indian workplace speaking scenario belonging to a CareerTrack.
 * Pairs the concise scenario prompt and target executive framework (PREP or STAR) with a
 * realistic, slightly messy sampleTranscript (containing natural workplace fillers), a calibrated
 * sampleDurationSeconds, and sampleLongestPauseMs so users can test the complete Telemetry ->
 * Gemini 4 -> Coaching Result loop without a live microphone.
 *
 * Primary Use Cases:
 * 1. Track Selection Preview: Displays today's scenario prompt and PREP/STAR framework badge.
 * 2. Drill Recorder Header & No-Mic Sample Mode: Supplies editable sample speech plus realistic
 *    speaking duration and pause telemetry when "Try Sample Speech" is toggled ON.
 * 3. Grounding Context: Provides exact scenario framing to GeminiCoachClient.
 */
package com.speakstreak.app.model

/**
 * Immutable 60-second workplace speaking scenario and bundled no-mic sample metadata.
 *
 * @property id Stable unique identifier for this workplace prompt.
 * @property track CareerTrack to which this scenario belongs.
 * @property framework Executive speaking framework coached for this prompt (PREP or STAR).
 * @property scenarioText Concise 60-second workplace prompt presented to the user.
 * @property sampleTranscript Slightly messy realistic transcript with filler words for no-mic testing.
 * @property sampleDurationSeconds Calibrated speaking duration in seconds for the bundled sampleTranscript.
 * @property sampleLongestPauseMs Calibrated longest hesitation pause in milliseconds for no-mic testing.
 */
data class DrillPrompt(
    val id: String,
    val track: CareerTrack,
    val framework: SpeakingFramework,
    val scenarioText: String,
    val sampleTranscript: String,
    val sampleDurationSeconds: Int,
    val sampleLongestPauseMs: Long,
)
