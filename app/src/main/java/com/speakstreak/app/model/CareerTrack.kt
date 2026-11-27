/*
 * Feature: Career Track & Speaking Framework Models (CareerTrack)
 *
 * Detailed Overview:
 * Defines SpeakStreak's six workplace career tracks (Sales, HR, Finance, Healthcare, Ops, Tech)
 * and their paired structured speaking frameworks (PREP and STAR). Separating track identity
 * from daily prompt copy (DrillPrompt) keeps domain models crisp and extensible for multi-day
 * prompt rotations.
 *
 * Primary Use Cases:
 * 1. Track Selection Bento Grid: Provides display titles and two-word workplace focus subtitles.
 * 2. Framework Mapping: Supplies ordered single-letter step badges and step headings for PREP
 *    and STAR evaluation cards.
 */
package com.speakstreak.app.model

/**
 * Executive communication framework paired with each SpeakStreak career track.
 *
 * @property displayName Short badge text rendered on pills ("PREP" or "STAR").
 * @property stepLabels Ordered pairs of (single-letter badge, full step title).
 */
enum class SpeakingFramework(
    val displayName: String,
    val stepLabels: List<Pair<String, String>>,
) {
    PREP(
        displayName = "PREP",
        stepLabels = listOf(
            "P" to "Point",
            "R" to "Reason",
            "E" to "Example",
            "P" to "Point",
        ),
    ),
    STAR(
        displayName = "STAR",
        stepLabels = listOf(
            "S" to "Situation",
            "T" to "Task",
            "A" to "Action",
            "R" to "Result",
        ),
    ),
}

/**
 * Six workplace career tracks rendered in SpeakStreak's 2-column Track Selection Bento grid.
 *
 * @property title Short track label displayed on the Bento tile and recorder top bar.
 * @property subtitle Concise workplace communication focus area.
 * @property defaultFramework Executive speaking structure paired with this career track.
 */
enum class CareerTrack(
    val title: String,
    val subtitle: String,
    val defaultFramework: SpeakingFramework,
) {
    SALES(
        title = "Sales",
        subtitle = "Objection handling",
        defaultFramework = SpeakingFramework.PREP,
    ),
    HR(
        title = "HR",
        subtitle = "Team escalations",
        defaultFramework = SpeakingFramework.STAR,
    ),
    FINANCE(
        title = "Finance",
        subtitle = "Budget defense",
        defaultFramework = SpeakingFramework.PREP,
    ),
    HEALTHCARE(
        title = "Healthcare",
        subtitle = "Patient updates",
        defaultFramework = SpeakingFramework.PREP,
    ),
    OPS(
        title = "Ops",
        subtitle = "Vendor delays",
        defaultFramework = SpeakingFramework.STAR,
    ),
    TECH(
        title = "Tech",
        subtitle = "Incident debrief",
        defaultFramework = SpeakingFramework.STAR,
    ),
}
