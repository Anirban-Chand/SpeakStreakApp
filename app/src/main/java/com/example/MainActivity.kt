/*
 * Feature: SpeakStreak Android Launcher Activity (MainActivity)
 *
 * Detailed Overview:
 * Single-activity Jetpack Compose entry point kept in the project's base namespace (com.example)
 * for AndroidManifest and resource stability while delegating all feature logic, theming, and
 * navigation to the modular com.speakstreak.app architecture. Strictly enforces Firebase App
 * Check initialization via configureAppCheck(this, intent) before any Compose UI, ViewModel,
 * or Firebase AI Logic call runs.
 *
 * Primary Use Cases:
 * 1. App Check Bootstrap: Persists debug token extra synchronously or installs reCAPTCHA on release.
 * 2. Edge-to-Edge Dark Chrome: Configures dark transparent status/navigation bars over #0C0524.
 * 3. Root UI Mount: Renders SpeakStreakTheme { SpeakStreakNavHost() }.
 */
package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.speakstreak.app.firebase.configureAppCheck
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.ui.screens.SpeakStreakNavHost
import com.speakstreak.app.ui.theme.SpeakStreakTheme

/**
 * Single-activity Android launcher entry point mounting SpeakStreak's modular Compose UI.
 */
class MainActivity : ComponentActivity() {

    /**
     * Configures Firebase App Check, enables dark edge-to-edge display, and renders SpeakStreakNavHost.
     *
     * @param savedInstanceState Previously saved instance state bundle, if available.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI/ViewModel/Firebase operations.
        configureAppCheck(this, intent)

        SpeakStreakLogger.logFunctionCall(
            fn = "MainActivity.onCreate",
            params = mapOf("hasSavedState" to (savedInstanceState != null)),
        )

        // STEP 2: Enable edge-to-edge with dark system bars matching SpeakStreak's #0C0524 canvas.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        // STEP 3: Mount modular SpeakStreak theme and navigation graph.
        setContent {
            SpeakStreakTheme {
                SpeakStreakNavHost()
            }
        }
    }
}
