/*
 * Feature: SpeakStreak Duolingo Path Navigation Host with Smooth Slide + Fade Transitions (SpeakStreakNavHost)
 *
 * Detailed Overview:
 * Connects SpeakStreak's four Compose destinations using Jetpack Navigation Compose with smooth
 * horizontal slide + fade transitions (AppConfig.NAV_TRANSITION_DURATION_MS, FastOutSlowInEasing)
 * backed by a single shared SpeakStreakViewModel exposing one StateFlow<SpeakStreakUiState>:
 * - ROUTE_HOME_PATH ("home_path"): Duolingo top-bar Domain Switcher + Unit Header + Bezier 4-node path.
 * - ROUTE_SKILL_LESSON ("skill_lesson"): Lesson 1 (Sharp Opener) & Lesson 2 (Cut the Fluff).
 * - ROUTE_DRILL_RECORDER ("drill_recorder"): Lesson 3 (Voice Drill) & Lesson 4 (Boss Roleplay).
 * - ROUTE_COACHING_RESULT ("coaching_result"): Interactive character stage + Gemini 4 breakdown.
 *
 * Primary Use Cases:
 * 1. Smooth Archetype Routing: Horizontal push/pop slide + fade transitions across all screens.
 * 2. Audio Hygiene: Stops CharacterVoicePlayer cleanly whenever popping or advancing routes.
 */
package com.speakstreak.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.speakstreak.app.audio.SoundEffect
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.LessonType
import com.speakstreak.app.model.SpeakingScreenMode
import com.speakstreak.app.ui.viewmodel.SpeakStreakViewModel

/** Unique Navigation route for HomePathScreen. */
const val ROUTE_HOME_PATH = "home_path"

/** Unique Navigation route for InteractiveSkillLessonScreen (Lessons 1 & 2). */
const val ROUTE_SKILL_LESSON = "skill_lesson"

/** Unique Navigation route for DrillRecorderScreen (Lessons 3 & 4). */
const val ROUTE_DRILL_RECORDER = "drill_recorder"

/** Unique Navigation route for CoachingResultScreen. */
const val ROUTE_COACHING_RESULT = "coaching_result"

/** Unique Navigation route for ProfilePreferencesScreen. */
const val ROUTE_PROFILE_PREFERENCES = "profile_preferences"

/**
 * Root Navigation Compose host coordinating all 4 Duolingo path screens with horizontal slide + fade transitions.
 *
 * @param viewModel Shared SpeakStreakViewModel scoped to MainActivity.
 */
@Composable
fun SpeakStreakNavHost(
    viewModel: SpeakStreakViewModel = viewModel(),
    onRoomChanged: (Boolean) -> Unit = {},
) {
    LaunchedEffect(Unit) {
        SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakNavHost")
    }

    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val duration = AppConfig.NAV_TRANSITION_DURATION_MS
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val inActionOpsRoom = currentRoute == ROUTE_DRILL_RECORDER &&
        uiState.speakingMode == SpeakingScreenMode.ACTION_OPS
    LaunchedEffect(inActionOpsRoom) {
        onRoomChanged(inActionOpsRoom)
    }

    var didAutoRoute by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!didAutoRoute) {
            didAutoRoute = true
            if (uiState.defaultLandingMode == SpeakingScreenMode.ACTION_OPS) {
                viewModel.openActionOpsMode()
                navController.navigate(ROUTE_DRILL_RECORDER) {
                    launchSingleTop = true
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = ROUTE_HOME_PATH,
        enterTransition = {
            slideInHorizontally(
                initialOffsetX = { fullWidth -> (fullWidth * 0.22f).toInt() },
                animationSpec = tween(duration, easing = FastOutSlowInEasing),
            ) + fadeIn(animationSpec = tween(duration))
        },
        exitTransition = {
            slideOutHorizontally(
                targetOffsetX = { fullWidth -> -(fullWidth * 0.14f).toInt() },
                animationSpec = tween(duration, easing = FastOutSlowInEasing),
            ) + fadeOut(animationSpec = tween(duration))
        },
        popEnterTransition = {
            slideInHorizontally(
                initialOffsetX = { fullWidth -> -(fullWidth * 0.18f).toInt() },
                animationSpec = tween(duration, easing = FastOutSlowInEasing),
            ) + fadeIn(animationSpec = tween(duration))
        },
        popExitTransition = {
            slideOutHorizontally(
                targetOffsetX = { fullWidth -> (fullWidth * 0.22f).toInt() },
                animationSpec = tween(duration, easing = FastOutSlowInEasing),
            ) + fadeOut(animationSpec = tween(duration))
        },
    ) {
        composable(ROUTE_HOME_PATH) {
            HomePathScreen(
                uiState = uiState,
                onSelectTrack = viewModel::selectTrack,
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
                onOpenActionOps = {
                    SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakNavHost.openActionOps")
                    viewModel.openActionOpsMode()
                    navController.navigate(ROUTE_DRILL_RECORDER)
                },
                onOpenProfile = {
                    SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakNavHost.openProfilePreferences")
                    navController.navigate(ROUTE_PROFILE_PREFERENCES) {
                        launchSingleTop = true
                    }
                },
                onStartRecording = viewModel::startRecording,
                onStopRecording = viewModel::stopRecording,
                onPermissionDenied = viewModel::onRecordAudioPermissionDenied,
                onToggleSampleSpeech = viewModel::toggleSampleSpeech,
                onGetCoaching = {
                    if (viewModel.requestGeminiCoaching()) {
                        navController.navigate(ROUTE_COACHING_RESULT)
                    }
                },
            )
        }

        composable(ROUTE_PROFILE_PREFERENCES) {
            ProfilePreferencesScreen(
                uiState = uiState,
                onBack = {
                    SpeakStreakLogger.logFunctionCall(fn = "SpeakStreakNavHost.popFromProfilePreferences")
                    navController.popBackStack()
                },
                onSavePreferences = viewModel::saveProfileSettings,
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
                    viewModel.playSound(SoundEffect.LESSON_COMPLETE)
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
                onSelectSpeakingMode = viewModel::selectSpeakingMode,
                onLoadExampleUtterance = viewModel::loadExampleUtterance,
                onProposeOpsAction = viewModel::proposeOpsAction,
                onApproveOpsAction = { editedArgs, polishedDispatch ->
                    viewModel.executeOpsAction(
                        approved = true,
                        editedArgs = editedArgs,
                        polishedDispatch = polishedDispatch,
                    )
                },
                onRejectOpsAction = {
                    viewModel.executeOpsAction(
                        approved = false,
                        editedArgs = emptyMap(),
                        polishedDispatch = null,
                    )
                },
                onResetOpsDispatch = viewModel::resetOpsDispatch,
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
                    viewModel.prepareFreshDrill()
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
