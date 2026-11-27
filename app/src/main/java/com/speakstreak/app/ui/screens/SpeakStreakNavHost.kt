/*
 * Feature: SpeakStreak Duolingo Path Navigation Host (SpeakStreakNavHost)
 *
 * Detailed Overview:
 * Connects SpeakStreak's four Compose destinations using Jetpack Navigation Compose backed by a
 * single shared SpeakStreakViewModel exposing one immutable StateFlow<SpeakStreakUiState>:
 * - ROUTE_HOME_PATH ("home_path"): Duolingo top-bar Domain Switcher + Unit Header + winding 4-node path.
 * - ROUTE_SKILL_LESSON ("skill_lesson"): Lesson 1 (Sharp Opener) & Lesson 2 (Cut the Fluff) interactive checks.
 * - ROUTE_DRILL_RECORDER ("drill_recorder"): Lesson 3 (Voice Drill) & Lesson 4 (Boss Roleplay) 60s STT recorder.
 * - ROUTE_COACHING_RESULT ("coaching_result"): Dynamic character score reaction + Gemini 4 coaching breakdown.
 *
 * Primary Use Cases:
 * 1. Archetype Routing: Routes SHARP_OPENER / CUT_THE_FLUFF nodes to InteractiveSkillLessonScreen
 *    and VOICE_DRILL / BOSS_ROLEPLAY nodes to DrillRecorderScreen.
 * 2. Audio Hygiene: Stops CharacterVoicePlayer cleanly whenever popping or advancing routes.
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
import com.speakstreak.app.model.LessonType
import com.speakstreak.app.ui.viewmodel.SpeakStreakViewModel

/** Unique Navigation route for HomePathScreen. */
const val ROUTE_HOME_PATH = "home_path"

/** Unique Navigation route for InteractiveSkillLessonScreen (Lessons 1 & 2). */
const val ROUTE_SKILL_LESSON = "skill_lesson"

/** Unique Navigation route for DrillRecorderScreen (Lessons 3 & 4). */
const val ROUTE_DRILL_RECORDER = "drill_recorder"

/** Unique Navigation route for CoachingResultScreen. */
const val ROUTE_COACHING_RESULT = "coaching_result"

/**
 * Root Navigation Compose host coordinating all 4 Duolingo path screens and shared StateFlow state.
 *
 * @param viewModel Shared SpeakStreakViewModel scoped to MainActivity.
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
        startDestination = ROUTE_HOME_PATH,
    ) {
        composable(ROUTE_HOME_PATH) {
            HomePathScreen(
                uiState = uiState,
                onSelectTrack = viewModel::selectTrack,
                onToggleTheme = viewModel::toggleTheme,
                onSelectLesson = { lesson ->
                    SpeakStreakLogger.logFunctionCall(
                        fn = "SpeakStreakNavHost.onSelectLesson",
                        params = mapOf(
                            "lessonId" to lesson.id,
                            "lessonType" to lesson.type.name,
                        ),
                    )
                    viewModel.openLesson(lesson)
                    when (lesson.type) {
                        LessonType.SHARP_OPENER,
                        LessonType.CUT_THE_FLUFF,
                        -> navController.navigate(ROUTE_SKILL_LESSON)

                        LessonType.VOICE_DRILL,
                        LessonType.BOSS_ROLEPLAY,
                        -> navController.navigate(ROUTE_DRILL_RECORDER)
                    }
                },
                onSpeakPepTalk = viewModel::toggleCharacterVoice,
            )
        }

        composable(ROUTE_SKILL_LESSON) {
            InteractiveSkillLessonScreen(
                uiState = uiState,
                onBack = {
                    SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakNavHost.popFromSkillLesson")
                    viewModel.stopCharacterVoice()
                    navController.popBackStack()
                },
                onToggleCharacterVoice = {
                    val lesson = uiState.activeLesson
                    viewModel.toggleCharacterVoice(
                        text = lesson.characterPromptLine,
                        character = lesson.character,
                    )
                },
                onSelectOption = viewModel::selectMultipleChoiceOption,
                onToggleWordChip = viewModel::toggleWordChip,
                onSubmitCheck = viewModel::submitSkillCheck,
                onRetryCheck = viewModel::retrySkillCheck,
                onContinueAfterPass = {
                    SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakNavHost.continueAfterSkillPass")
                    viewModel.stopCharacterVoice()
                    navController.popBackStack(ROUTE_HOME_PATH, inclusive = false)
                },
            )
        }

        composable(ROUTE_DRILL_RECORDER) {
            DrillRecorderScreen(
                uiState = uiState,
                onBack = {
                    SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakNavHost.popFromDrillRecorder")
                    viewModel.stopRecording()
                    viewModel.stopCharacterVoice()
                    navController.popBackStack()
                },
                onToggleCharacterVoice = {
                    viewModel.toggleCharacterVoice(
                        text = uiState.activePrompt.scenarioText,
                        character = uiState.activeLesson.character,
                    )
                },
                onStartRecording = viewModel::startRecording,
                onStopRecording = viewModel::stopRecording,
                onPermissionDenied = viewModel::onRecordAudioPermissionDenied,
                onTranscriptChange = viewModel::onTranscriptEdited,
                onToggleSampleSpeech = viewModel::toggleSampleSpeech,
                onGetCoaching = {
                    SpeakStreakLogger.logFunctionCall(
                        fn = "SpeakStreakNavHost.navigateToCoachingResult",
                        params = mapOf(
                            "lessonId" to uiState.activeLesson.id,
                            "wordCount" to uiState.wordCount,
                        ),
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
                isCharacterSpeaking = uiState.isCharacterSpeaking,
                onBack = {
                    SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakNavHost.popToDrillRecorder")
                    viewModel.stopCharacterVoice()
                    navController.popBackStack()
                },
                onContinuePath = {
                    SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakNavHost.continueToHomePath")
                    viewModel.stopCharacterVoice()
                    navController.popBackStack(ROUTE_HOME_PATH, inclusive = false)
                },
                onRetryDrill = {
                    SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakNavHost.retryDrill")
                    viewModel.stopCharacterVoice()
                    viewModel.prepareFreshDrill()
                    navController.popBackStack(ROUTE_DRILL_RECORDER, inclusive = false)
                },
                onRetryCoaching = viewModel::retryLastCoachingRequest,
                onSpeakReaction = viewModel::toggleCharacterVoice,
            )
        }
    }
}
