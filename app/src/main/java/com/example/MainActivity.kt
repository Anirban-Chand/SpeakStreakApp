/*
 * Feature: SpeakStreak Android Launcher Activity (MainActivity)
 *
 * Detailed Overview:
 * Single-activity Jetpack Compose entry point kept in the project's base namespace (com.example)
 * for AndroidManifest and resource stability while delegating all feature logic, Duolingo theming,
 * and navigation to the modular com.speakstreak.app architecture:
 * 1. App Check Bootstrap (CRITICAL): Invokes configureAppCheck(this, intent) strictly FIRST inside
 *    onCreate() before any Compose UI, ViewModel, or Firebase.ai(...) call runs.
 * 2. Zero-Recreate Reactive Theme Switching: Observes SpeakStreakViewModel's StateFlow<SpeakStreakUiState>
 *    and passes uiState.isDarkTheme directly to SpeakStreakTheme—never calling Activity.recreate()
 *    or AppCompatDelegate.setDefaultNightMode—so Light/Dark toggling is instantaneous and never
 *    restarts Firebase AI Logic or SpeechRecognizer.
 *
 * Primary Use Cases:
 * 1. Physical Device & Emulator Attestation: Guarantees DebugAppCheckProviderFactory runs first.
 * 2. Edge-to-Edge Duolingo Display: Smoothly switches between #131F24 Dark and #FFFFFF Light chrome.
 */
package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.speakstreak.app.data.ThemePreference
import com.speakstreak.app.firebase.configureAppCheck
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.ui.screens.SpeakStreakNavHost
import com.speakstreak.app.ui.theme.SpeakStreakTheme
import com.speakstreak.app.ui.viewmodel.SpeakStreakViewModel

/**
 * Single-activity Android launcher entry point mounting SpeakStreak's reactive Duolingo UI.
 */
class MainActivity : ComponentActivity() {

    /**
     * Configures Firebase App Check strictly first, enables edge-to-edge display, and mounts
     * SpeakStreakTheme + SpeakStreakNavHost driven by reactive Compose StateFlow state.
     *
     * @param savedInstanceState Previously saved instance state bundle, if available.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1 (CRITICAL): Configure Firebase App Check before UI, ViewModels, or Firebase.ai(...) calls.
        configureAppCheck(this, intent)

        SpeakStreakLogger.logFunctionCall(
            fn = "MainActivity.onCreate",
            params = mapOf("hasSavedState" to (savedInstanceState != null)),
        )

        // STEP 2: Enable full-bleed edge-to-edge display (SpeakStreakTheme dynamically updates bar icon contrast).
        enableEdgeToEdge()

        // STEP 3: Mount reactive Duolingo Light/Dark theme + 4-route Navigation Host.
        setContent {
            val viewModel: SpeakStreakViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            var isActionOpsRoom by rememberSaveable { mutableStateOf(false) }
            val effectiveDarkTheme = uiState.themePreference == ThemePreference.DARK

            SpeakStreakTheme(
                isDarkTheme = effectiveDarkTheme,
                isActionOpsRoom = isActionOpsRoom,
            ) {
                SpeakStreakNavHost(
                    viewModel = viewModel,
                    onRoomChanged = { inActionOps -> isActionOpsRoom = inActionOps },
                )
            }
        }
    }
}
