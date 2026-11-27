/*
 * Feature: SpeakStreak Robolectric Resource, Parser & Telemetry Tests (ExampleRobolectricTest)
 *
 * Detailed Overview:
 * Robolectric test suite verifying SpeakStreak's Android string resources, org.json.JSONObject
 * CoachingResultParser (snake_case schema + 0..100 clarity_score clamping), and on-device
 * TelemetryEngine integration under the modular com.speakstreak.app architecture.
 *
 * Primary Use Cases:
 * 1. Resource Integrity: Verifies app_name resolves to "SpeakStreak".
 * 2. Sample Speech Telemetry: Verifies TelemetryEngine produces on-target WPM, per-word filler
 *    breakdown, and bundled pause duration from PromptCatalog's Sales sample speech.
 * 3. CoachingResultParser Verification: Verifies org.json.JSONObject parsing and 0..100 clamping.
 */
package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.speakstreak.app.ai.CoachingResultParser
import com.speakstreak.app.data.PromptCatalog
import com.speakstreak.app.model.CareerTrack
import com.speakstreak.app.model.PaceStatus
import com.speakstreak.app.telemetry.TelemetryEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    /**
     * Verifies the localized app_name resource equals "SpeakStreak".
     */
    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("SpeakStreak", appName)
    }

    /**
     * Verifies TelemetryEngine analyzes the Sales sample speech within the 125-155 WPM band
     * and computes per-word filler breakdown and millisecond pause telemetry.
     */
    @Test
    fun `telemetry engine analyzes sales sample speech accurately`() {
        val salesPrompt = PromptCatalog.getPromptForTrack(CareerTrack.SALES)
        val telemetry = TelemetryEngine.analyze(
            transcript = salesPrompt.sampleTranscript,
            elapsedSeconds = salesPrompt.sampleDurationSeconds,
            measuredLongestPauseMs = salesPrompt.sampleLongestPauseMs,
            isSampleSpeech = true,
            sampleDurationSeconds = salesPrompt.sampleDurationSeconds,
            sampleLongestPauseMs = salesPrompt.sampleLongestPauseMs,
        )

        assertTrue(telemetry.wordCount >= 35)
        assertEquals(PaceStatus.ON_TARGET, telemetry.paceStatus)
        assertTrue(telemetry.fillerCount >= 3)
        assertTrue(telemetry.fillerCountsByWord.isNotEmpty())
        assertEquals(salesPrompt.sampleLongestPauseMs, telemetry.longestPauseMs)
    }

    /**
     * Verifies CoachingResultParser parses the exact snake_case JSON schema via org.json.JSONObject
     * and clamps out-of-range clarity_score values strictly to 0..100.
     */
    @Test
    fun `coaching result parser parses snake case schema and clamps clarity score`() {
        val salesPrompt = PromptCatalog.getPromptForTrack(CareerTrack.SALES)
        val highScoreJson = """
            {
              "clarity_score": 135,
              "framework_used": "PREP",
              "one_line_verdict": "Strong ROI anchor diluted by early filler words.",
              "top_fix": "Drop opening 'uh' and lead with 16 hours saved per month.",
              "rewritten_answer": "Holding our current tier protects 16 hours of monthly GST reconciliation savings.",
              "framework_breakdown": [
                { "step": "Point", "text": "Hold the commercial tier to protect onboarding support." },
                { "step": "Reason", "text": "Discounting removes dedicated GST reconciliation support." },
                { "step": "Example", "text": "Your Mumbai finance team already saves 16 hours monthly." },
                { "step": "Point", "text": "Sign the annual agreement today to lock current terms." }
              ]
            }
        """.trimIndent()

        val result = CoachingResultParser.parse(rawJson = highScoreJson, drillPrompt = salesPrompt)
        assertEquals(100, result.clarityScore)
        assertEquals("PREP", result.frameworkName)
        assertEquals("Strong ROI anchor diluted by early filler words.", result.oneLineVerdict)
        assertEquals(4, result.frameworkSteps.size)

        val negativeScoreJson = highScoreJson.replace("\"clarity_score\": 135", "\"clarity_score\": -12")
        val clampedLow = CoachingResultParser.parse(rawJson = negativeScoreJson, drillPrompt = salesPrompt)
        assertEquals(0, clampedLow.clarityScore)
    }
}
