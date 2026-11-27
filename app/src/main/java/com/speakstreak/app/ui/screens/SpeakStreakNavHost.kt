/*
 * Feature: SpeakStreak Compose Navigation Host (SpeakStreakNavHost)
 *
 * Detailed Overview:
 * Connects SpeakStreak's three Compose screens using Jetpack Navigation Compose backed by a
 * single shared SpeakStreakViewModel exposing one immutable StateFlow<SpeakStreakUiState>:
 * - ROUTE_TRACK_SELECTION ("track_selection"): 6-track Bento picker & scenario preview.
 * - ROUTE_DRILL_RECORDER ("drill_recorder"): 60-second API 33+ speech recorder & sample toggle.
 * - ROUTE_COACHING_RESULT ("coaching_result"): Clarity score, telemetry, rewrite & PREP/STAR breakdown.
 *
 * Primary Use Cases:
 * 1. Linear Drill Flow: Track Selection -> Drill Recorder -> Coaching Result (guarded against
 *    blank transcripts before navigating).
 * 2. Clean Backstack Loops: "Pick Track" pops cleanly to Track Selection; "Retry Drill" prepares
 *    a fresh 60s rep and pops cleanly to Drill Recorder without stacking duplicate screens.
 */
package com.speakstreak.app.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.ui.viewmodel.SpeakStreakViewModel

/** Unique Navigation route for TrackSelectionScreen. */
const val ROUTE_TRACK_SELECTION = "track_selection"

/** Unique Navigation route for DrillRecorderScreen. */
const val ROUTE_DRILL_RECORDER = "drill_recorder"

/** Unique Navigation route for CoachingResultScreen. */
const val ROUTE_COACHING_RESULT = "coaching_result"

/**
 * Root Navigation Compose host coordinating screen transitions and single StateFlow state.
 *
 * @param viewModel Shared SpeakStreakViewModel instance scoped to the hosting Activity.
 */
@Composable
fun SpeakStreakNavHost(
    viewModel: SpeakStreakViewModel = viewModel(),
) {
    LaunchedEffect(Unit) {
        SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakNavHost")
    }

    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = ROUTE_TRACK_SELECTION,
    ) {
        composable(ROUTE_TRACK_SELECTION) {
            TrackSelectionScreen(
                uiState = uiState,
                onSelectTrack = viewModel::selectTrack,
                onStartDrill = {
                    SpeakStreakLogger.logFunctionCall(
                        fn = "SpeakStreakNavHost.navigateToDrillRecorder",
                        params = mapOf("track" to uiState.selectedTrack.name),
                    )
                    viewModel.prepareFreshDrill()
                    navController.navigate(ROUTE_DRILL_RECORDER)
                },
            )
        }

        composable(ROUTE_DRILL_RECORDER) {
            DrillRecorderScreen(
                uiState = uiState,
                onBack = {
                    SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakNavHost.popToTrackSelection")
                    navController.popBackStack()
                },
                onStartRecording = viewModel::startRecording,
                onStopRecording = viewModel::stopRecording,
                onPermissionDenied = viewModel::onRecordAudioPermissionDenied,
                onTranscriptChange = viewModel::onTranscriptEdited,
                onToggleSampleSpeech = viewModel::toggleSampleSpeech,
                onGetCoaching = {
                    SpeakStreakLogger.logFunctionCall(
                        fn = "SpeakStreakNavHost.navigateToCoachingResult",
                        params = mapOf("wordCount" to uiState.wordCount),
                    )
                    if (viewModel.requestGeminiCoaching()) {
                        navController.navigate(ROUTE_COACHING_RESULT)
                    }
                },
            )
        }

        composable(ROUTE_COACHING_RESULT) {
            CoachingResultScreen(
                streakDays = uiState.streakDays,
                coachingState = uiState.coachingState,
                onBack = {
                    SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakNavHost.popToDrillRecorder")
                    navController.popBackStack()
                },
                onPickTrack = {
                    SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakNavHost.pickTrack")
                    navController.popBackStack(ROUTE_TRACK_SELECTION, inclusive = false)
                },
                onRetryDrill = {
                    SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakNavHost.retryDrill")
                    viewModel.prepareFreshDrill()
                    navController.popBackStack(ROUTE_DRILL_RECORDER, inclusive = false)
                },
                onRetryCoaching = viewModel::retryLastCoachingRequest,
            )
        }
    }
}
