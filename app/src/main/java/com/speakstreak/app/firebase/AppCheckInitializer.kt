/*
 * Feature: Firebase App Check Bootstrap & Launch Intent Wiring (AppCheckInitializer)
 *
 * Detailed Overview:
 * Configures Firebase initialization (Firebase.initialize) and Firebase App Check strictly inside
 * MainActivity.onCreate() BEFORE any Jetpack Compose UI, ViewModel, or Firebase.ai(...) call runs.
 * Strictly avoids hardcoding any debug secret or token in source files or Git:
 * 1. Debug Builds (BuildConfig.DEBUG):
 *    - If launched by the AI Studio emulator harness with the FIREBASE_APPCHECK_DEBUG_TOKEN
 *      Intent extra, synchronously persists it into Firebase's App Check debug SharedPreferences
 *      via commit() (never apply()) so the harness-registered debug token is active immediately.
 *    - Installs DebugAppCheckProviderFactory.getInstance() via
 *      Firebase.appCheck.installAppCheckProviderFactory(...) (never overwritten by Play Integrity
 *      or reCAPTCHA in debug builds).
 *    - Triggers a non-blocking debug pre-flight getAppCheckToken(false) call so Android's
 *      DebugAppCheckProvider generates/logs its local device debug secret eagerly on physical
 *      devices (e.g., Samsung Galaxy S24 Ultra) and logs redacted attestation status via
 *      SpeakStreakLogger without ever printing raw token or secret values.
 * 2. Release Builds (!BuildConfig.DEBUG):
 *    - Safely resolves recaptcha_site_key via resources.getIdentifier() and installs
 *      RecaptchaAppCheckProviderFactory via Firebase.appCheck.installAppCheckProviderFactory(...).
 *
 * Primary Use Cases:
 * 1. Zero-Key Gemini 4 Attestation: Authorizes Firebase.ai(backend = GenerativeBackend.googleAI())
 *    calls across both AI Studio emulators and physical USB-debugged Android devices.
 * 2. Safe Diagnostic Visibility: Emits Log.i("SpeakStreak", ...) breadcrumbs via SpeakStreakLogger
 *    confirming active provider mode and attestation health while never logging raw secrets.
 */
package com.speakstreak.app.firebase

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import com.google.firebase.initialize
import com.speakstreak.app.logging.SpeakStreakLogger

private const val TAG = "AppCheckInit"

// SDK and runtime-harness contract key names only (no debug token value is ever hardcoded).
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

@Volatile
private var isAppCheckConfigured: Boolean = false

/**
 * Initializes Firebase via Firebase.initialize(context) and installs the appropriate App Check
 * provider factory via Firebase.appCheck.installAppCheckProviderFactory(...).
 * Must execute first in MainActivity.onCreate() before UI, ViewModels, or Firebase.ai(...) calls.
 *
 * @param context Activity context used for Firebase initialization and SharedPreferences/resource lookup.
 * @param intent Activity launch intent optionally carrying FIREBASE_APPCHECK_DEBUG_TOKEN at runtime.
 */
@SuppressLint("ApplySharedPref", "DiscouragedApi")
fun configureAppCheck(context: Context, intent: Intent?) {
    SpeakStreakLogger.logFunctionCall(
        fn = "configureAppCheck",
        params = mapOf(
            "isDebug" to BuildConfig.DEBUG,
            "hasIntent" to (intent != null),
            "alreadyConfigured" to isAppCheckConfigured,
            "packageName" to context.packageName,
        ),
    )
    if (isAppCheckConfigured) return
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            Firebase.initialize(context = context)
        }

        if (BuildConfig.DEBUG) {
            val injectedDebugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            val hasInjectedToken = !injectedDebugToken.isNullOrEmpty()
            if (hasInjectedToken) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE,
                )
                // Synchronous commit() prevents racing DebugAppCheckProviderFactory initialization.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, injectedDebugToken)
                    .commit()
            }

            Firebase.appCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance(),
            )

            SpeakStreakLogger.logFunctionCall(
                fn = "configureAppCheck.debugProviderInstalled",
                params = mapOf(
                    "provider" to "DebugAppCheckProviderFactory",
                    "tokenSource" to if (hasInjectedToken) "launch_intent_extra" else "sdk_generated_local_secret",
                ),
            )

            // Eagerly exercise DebugAppCheckProvider on physical devices so SDK logs its debug
            // secret immediately under tag DebugAppCheckProvider and surfaces unregistered-token errors.
            Firebase.appCheck.getAppCheckToken(false)
                .addOnSuccessListener {
                    SpeakStreakLogger.logFunctionCall(
                        fn = "configureAppCheck.debugPreflightResult",
                        params = mapOf("attestationStatus" to "SUCCESS"),
                    )
                }
                .addOnFailureListener { error ->
                    SpeakStreakLogger.logError(
                        context = "configureAppCheck.debugPreflightResult",
                        message = "App Check debug token exchange failed (ensure device's DebugAppCheckProvider UUID is registered in Firebase Console -> App Check -> Manage debug tokens)",
                        throwable = error,
                    )
                }
        } else {
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName,
            )
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    Firebase.appCheck.installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey),
                    )
                    SpeakStreakLogger.logFunctionCall(
                        fn = "configureAppCheck.releaseProviderInstalled",
                        params = mapOf("provider" to "RecaptchaAppCheckProviderFactory"),
                    )
                } else {
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
        isAppCheckConfigured = true
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
        SpeakStreakLogger.logError("configureAppCheck", "Failed to initialize Firebase App Check", e)
    }
}
