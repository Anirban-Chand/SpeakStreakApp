/*
 * Feature: Android API 33+ On-Device Speech Model Availability & Download Helper (SpeechModelHelper)
 *
 * Detailed Overview:
 * Inspects Android's on-device SpeechRecognizer language packs for Indian English
 * (AppConfig.STT_DEFAULT_LOCALE = "en-IN") using API 33+ RecognitionSupport APIs and triggers
 * background model downloads when supported but not yet installed—without ever blocking live
 * recording or manual/sample fallback flows:
 * 1. Availability Check: Verifies SpeechRecognizer.isOnDeviceRecognitionAvailable(context). When
 *    unavailable on a device/emulator, emits SpeechModelState.FallbackOnlineOnly cleanly.
 * 2. Language Pack Inspection: Calls SpeechRecognizer.checkRecognitionSupport(intent, executor,
 *    RecognitionSupportCallback) on the Main thread to inspect installedOnDeviceLanguages,
 *    pendingOnDeviceLanguages, and supportedOnDeviceLanguages for "en-IN".
 * 3. API-Adaptive Download Trigger:
 *    - On API 34+ (Build.VERSION_CODES.UPSIDE_DOWN_CAKE): Uses the 3-argument
 *      triggerModelDownload(intent, executor, ModelDownloadListener) to stream progress (0..100),
 *      completion, scheduling, and errors into SpeechModelState.
 *    - On API 33 (TIRAMISU): Falls back to the 1-argument triggerModelDownload(intent) cleanly.
 *
 * Primary Use Cases:
 * 1. Startup / Recorder Readiness: Invoked by SpeakStreakViewModel to surface a compact non-blocking
 *    status chip (Ready, Downloading %, Installed, FallbackOnlineOnly, Error) on DrillRecorderScreen.
 * 2. Lifecycle Safety: Destroys any temporary on-device SpeechRecognizer instance on the Main thread
 *    as soon as inspection/download finishes or when ViewModel.onCleared() executes.
 */
package com.speakstreak.app.speech

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.ModelDownloadListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.logging.SpeakStreakLogger

/**
 * Finite status hierarchy describing the on-device "en-IN" speech recognition model pack.
 */
sealed interface SpeechModelState {
    /** Initial/ready state when on-device recognition is available and ready for use. */
    data object Ready : SpeechModelState

    /** On-device "en-IN" language pack download is scheduled or actively downloading (0..100%). */
    data class Downloading(val progress: Int) : SpeechModelState

    /** On-device "en-IN" language pack is verified installed locally. */
    data object Installed : SpeechModelState

    /** Device lacks on-device STT for "en-IN"; standard fallback SpeechRecognizer will be used. */
    data object FallbackOnlineOnly : SpeechModelState

    /** Non-fatal error occurred while checking or downloading the on-device language pack. */
    data class Error(val message: String) : SpeechModelState
}

/**
 * Main-thread-safe helper checking and provisioning Android API 33+ on-device "en-IN" STT packs.
 *
 * @property context Application context used to query SpeechRecognizer support safely.
 */
class SpeechModelHelper(
    private val context: Context,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var supportRecognizer: SpeechRecognizer? = null

    /**
     * Checks whether the "en-IN" on-device speech model is installed, pending, or downloadable,
     * and triggers a non-blocking model download when supported.
     *
     * @param localeTag BCP-47 locale tag to inspect (defaults to AppConfig.STT_DEFAULT_LOCALE).
     * @param onStateChanged Callback emitting SpeechModelState updates for compact UI rendering.
     */
    fun checkAndEnsureModel(
        localeTag: String = AppConfig.STT_DEFAULT_LOCALE,
        onStateChanged: (SpeechModelState) -> Unit,
    ) {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeechModelHelper.checkAndEnsureModel",
            params = mapOf(
                "localeTag" to localeTag,
                "sdkInt" to Build.VERSION.SDK_INT,
            ),
        )
        runOnMain {
            if (!isOnDeviceAvailableSafely()) {
                onStateChanged(SpeechModelState.FallbackOnlineOnly)
                return@runOnMain
            }

            destroyInternalOnMain()
            val recognizer = try {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            } catch (e: Exception) {
                SpeakStreakLogger.logError(
                    "SpeechModelHelper.checkAndEnsureModel",
                    "Failed to create on-device recognizer for support check",
                    e,
                )
                onStateChanged(SpeechModelState.FallbackOnlineOnly)
                return@runOnMain
            }
            supportRecognizer = recognizer

            val supportIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            }

            val mainExecutor = ContextCompat.getMainExecutor(context)
            try {
                recognizer.checkRecognitionSupport(
                    supportIntent,
                    mainExecutor,
                    object : RecognitionSupportCallback {
                        override fun onSupportResult(recognitionSupport: RecognitionSupport) {
                            handleSupportResultOnMain(
                                recognizer = recognizer,
                                supportIntent = supportIntent,
                                localeTag = localeTag,
                                support = recognitionSupport,
                                onStateChanged = onStateChanged,
                            )
                        }

                        override fun onError(error: Int) {
                            SpeakStreakLogger.logFunctionCall(
                                fn = "SpeechModelHelper.onSupportError",
                                params = mapOf("errorCode" to error),
                            )
                            destroyInternalOnMain()
                            onStateChanged(SpeechModelState.Error("Model check error ($error)"))
                        }
                    },
                )
            } catch (e: Exception) {
                SpeakStreakLogger.logError(
                    "SpeechModelHelper.checkAndEnsureModel",
                    "checkRecognitionSupport threw an exception",
                    e,
                )
                destroyInternalOnMain()
                onStateChanged(SpeechModelState.FallbackOnlineOnly)
            }
        }
    }

    /**
     * Releases any active on-device SpeechRecognizer used during model inspection or download.
     */
    fun destroy() {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeechModelHelper.destroy",
            params = mapOf("hadRecognizer" to (supportRecognizer != null)),
        )
        runOnMain {
            destroyInternalOnMain()
        }
    }

    /**
     * Evaluates RecognitionSupport language lists and triggers download if "en-IN" is supported
     * but not yet installed or pending.
     *
     * @param recognizer Active on-device SpeechRecognizer instance on Main thread.
     * @param supportIntent Recognition intent specifying the target locale.
     * @param localeTag Target BCP-47 locale tag (e.g., "en-IN").
     * @param support RecognitionSupport lists returned by the system service.
     * @param onStateChanged Callback receiving SpeechModelState transitions.
     */
    private fun handleSupportResultOnMain(
        recognizer: SpeechRecognizer,
        supportIntent: Intent,
        localeTag: String,
        support: RecognitionSupport,
        onStateChanged: (SpeechModelState) -> Unit,
    ) {
        val installed = support.installedOnDeviceLanguages
        val pending = support.pendingOnDeviceLanguages
        val supported = support.supportedOnDeviceLanguages

        SpeakStreakLogger.logFunctionCall(
            fn = "SpeechModelHelper.handleSupportResultOnMain",
            params = mapOf(
                "localeTag" to localeTag,
                "installedCount" to installed.size,
                "pendingCount" to pending.size,
                "supportedCount" to supported.size,
            ),
        )

        when {
            matchesLocale(installed, localeTag) -> {
                destroyInternalOnMain()
                onStateChanged(SpeechModelState.Installed)
            }

            matchesLocale(pending, localeTag) -> {
                destroyInternalOnMain()
                onStateChanged(SpeechModelState.Downloading(progress = 0))
            }

            matchesLocale(supported, localeTag) -> {
                triggerLocaleDownloadOnMain(
                    recognizer = recognizer,
                    supportIntent = supportIntent,
                    localeTag = localeTag,
                    onStateChanged = onStateChanged,
                )
            }

            else -> {
                destroyInternalOnMain()
                onStateChanged(SpeechModelState.FallbackOnlineOnly)
            }
        }
    }

    /**
     * Triggers an on-device language pack download using API 34+ ModelDownloadListener when
     * available, or the API 33 1-argument fallback otherwise.
     *
     * @param recognizer Active on-device SpeechRecognizer on Main thread.
     * @param supportIntent Recognition intent identifying the target locale.
     * @param localeTag Target BCP-47 locale tag.
     * @param onStateChanged State callback for UI progress/completion updates.
     */
    private fun triggerLocaleDownloadOnMain(
        recognizer: SpeechRecognizer,
        supportIntent: Intent,
        localeTag: String,
        onStateChanged: (SpeechModelState) -> Unit,
    ) {
        SpeakStreakLogger.logFunctionCall(
            fn = "SpeechModelHelper.triggerLocaleDownloadOnMain",
            params = mapOf(
                "localeTag" to localeTag,
                "usesApi34Listener" to (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE),
            ),
        )
        onStateChanged(SpeechModelState.Downloading(progress = 0))

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val mainExecutor = ContextCompat.getMainExecutor(context)
                recognizer.triggerModelDownload(
                    supportIntent,
                    mainExecutor,
                    object : ModelDownloadListener {
                        override fun onProgress(completedPercent: Int) {
                            onStateChanged(
                                SpeechModelState.Downloading(completedPercent.coerceIn(0, 100)),
                            )
                        }

                        override fun onSuccess() {
                            SpeakStreakLogger.logFunctionCall(
                                fn = "SpeechModelHelper.onDownloadSuccess",
                                params = mapOf("localeTag" to localeTag),
                            )
                            destroyInternalOnMain()
                            onStateChanged(SpeechModelState.Installed)
                        }

                        override fun onScheduled() {
                            SpeakStreakLogger.logFunctionCall(
                                fn = "SpeechModelHelper.onDownloadScheduled",
                                params = mapOf("localeTag" to localeTag),
                            )
                            destroyInternalOnMain()
                            onStateChanged(SpeechModelState.Downloading(progress = 0))
                        }

                        override fun onError(error: Int) {
                            SpeakStreakLogger.logFunctionCall(
                                fn = "SpeechModelHelper.onDownloadError",
                                params = mapOf("errorCode" to error),
                            )
                            destroyInternalOnMain()
                            onStateChanged(SpeechModelState.Error("Model download error ($error)"))
                        }
                    },
                )
            } else {
                recognizer.triggerModelDownload(supportIntent)
                destroyInternalOnMain()
                onStateChanged(SpeechModelState.Ready)
            }
        } catch (e: Exception) {
            SpeakStreakLogger.logError(
                "SpeechModelHelper.triggerLocaleDownloadOnMain",
                "triggerModelDownload failed",
                e,
            )
            destroyInternalOnMain()
            onStateChanged(SpeechModelState.Error(e.localizedMessage ?: "Download unavailable"))
        }
    }

    /**
     * Safely checks SpeechRecognizer.isOnDeviceRecognitionAvailable(context) guarding platform exceptions.
     *
     * @return True when Android reports on-device recognition availability.
     */
    private fun isOnDeviceAvailableSafely(): Boolean {
        return try {
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        } catch (e: Exception) {
            SpeakStreakLogger.logError(
                "SpeechModelHelper.isOnDeviceAvailableSafely",
                "On-device availability check failed",
                e,
            )
            false
        }
    }

    /**
     * Destroys any active supportRecognizer strictly on the Main thread.
     */
    private fun destroyInternalOnMain() {
        try {
            supportRecognizer?.destroy()
        } catch (e: Exception) {
            SpeakStreakLogger.logError(
                "SpeechModelHelper.destroyInternalOnMain",
                "Failed to destroy support recognizer",
                e,
            )
        }
        supportRecognizer = null
    }

    /**
     * Executes an action immediately on the Main thread or posts it via mainHandler.
     *
     * @param action Main-thread work block.
     */
    private fun runOnMain(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post(action)
        }
    }

    companion object {
        /**
         * Performs case-insensitive BCP-47 locale matching (normalizing '-' and '_') against
         * RecognitionSupport language lists.
         *
         * @param languages List of language tags returned by Android RecognitionSupport.
         * @param targetLocale Target BCP-47 locale tag (e.g., "en-IN").
         * @return True if targetLocale is present in languages.
         */
        fun matchesLocale(languages: List<String>, targetLocale: String): Boolean {
            SpeakStreakLogger.logFunctionCall(
                fn = "SpeechModelHelper.matchesLocale",
                params = mapOf(
                    "languageCount" to languages.size,
                    "targetLocale" to targetLocale,
                ),
            )
            val normalizedTarget = targetLocale.trim().replace('_', '-').lowercase()
            return languages.any { candidate ->
                candidate.trim().replace('_', '-').lowercase() == normalizedTarget
            }
        }
    }
}
