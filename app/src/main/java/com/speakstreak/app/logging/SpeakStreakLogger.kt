/*
 * Feature: Centralized Info-Level Audit & GenAI Logger (SpeakStreakLogger)
 *
 * Detailed Overview:
 * Provides structured android.util.Log.i("SpeakStreak", ...) instrumentation for every public
 * function call and every Firebase AI Logic GenAI invocation across SpeakStreak. Automatically
 * strips inline binary/audio payloads (base64 data URIs, raw byte-array dumps) and redacts API
 * keys or bearer tokens so diagnostic logs remain rich, verifiable, and leak-free.
 *
 * Primary Use Cases:
 * 1. Function Call Tracing: logFunctionCall(fn, params) records method entry and sanitized inputs
 *    at INFO level across ViewModels, telemetry, speech capture, data stores, and AI clients.
 * 2. GenAI Call Auditing: logGenAiCall(model, config, prompt, output) emits the complete model ID,
 *    generation configuration, grounded prompt, and structured JSON output in a single audit record.
 * 3. Error Observability: logError(context, message, throwable) logs failures transparently to Logcat.
 * 4. Pure JVM Test Safety: Safely absorbs RuntimeException when android.util.Log is unmocked in
 *    local JUnit tests.
 */
package com.speakstreak.app.logging

import android.util.Log
import com.speakstreak.app.config.AppConfig

/**
 * Structured logging facade using android.util.Log.i("SpeakStreak", ...) with inline-data stripping
 * and credential redaction.
 */
object SpeakStreakLogger {

    private val apiKeyPattern = Regex("AIza[0-9A-Za-z\\-_]{20,}")
    private val bearerPattern = Regex("Bearer\\s+[0-9A-Za-z\\-._~+/]+=*", RegexOption.IGNORE_CASE)
    private val tokenParamPattern = Regex("(api[_-]?key|token|secret|password)\\s*[:=]\\s*[^\\s,}\\]]+", RegexOption.IGNORE_CASE)
    private val inlineDataUriPattern = Regex("data:[a-zA-Z0-9/+\\-.]+;base64,[A-Za-z0-9+/=]+")
    private val rawBase64BlobPattern = Regex("[A-Za-z0-9+/]{256,}={0,2}")

    /**
     * Logs an INFO entry recording a public function call and its sanitized parameters.
     *
     * @param fn Descriptive function name (e.g., "TelemetryEngine.analyze").
     * @param params Key-value map of parameter names and values passed into the function.
     */
    fun logFunctionCall(
        fn: String,
        params: Map<String, Any?> = emptyMap(),
    ) {
        val serializedParams = if (params.isEmpty()) {
            "{}"
        } else {
            params.entries.joinToString(prefix = "{", postfix = "}") { (key, value) ->
                "$key=${formatValue(value)}"
            }
        }
        safeLogInfo("FN_CALL | fn=$fn | params=$serializedParams")
    }

    /**
     * Logs an INFO audit record capturing a full GenAI call: model, config, prompt, and raw output.
     * Strips inline binary/audio data and redacts any API keys or tokens before logging.
     *
     * @param model Gemini model identifier used for the call.
     * @param config Map of generation config parameters (temperature, thinkingLevel, mimeType, timeoutMs, etc.).
     * @param prompt Full text prompt transmitted to Gemini.
     * @param output Raw response text/JSON returned by Gemini (or error summary if failed).
     */
    fun logGenAiCall(
        model: String,
        config: Map<String, Any?>,
        prompt: String,
        output: String,
    ) {
        val serializedConfig = config.entries.joinToString(prefix = "{", postfix = "}") { (key, value) ->
            "$key=${formatValue(value)}"
        }
        safeLogInfo(
            "GENAI_CALL | model=${sanitize(model)} | config=$serializedConfig | " +
                "prompt=${sanitize(prompt)} | output=${sanitize(output)}",
        )
    }

    /**
     * Logs an ERROR entry when a runtime operation, speech recognition call, or GenAI request fails.
     *
     * @param context Component and method name where the failure occurred.
     * @param message Human-readable error summary.
     * @param throwable Optional exception for stack trace visibility.
     */
    fun logError(
        context: String,
        message: String,
        throwable: Throwable? = null,
    ) {
        try {
            val sanitizedMessage = "ERROR | context=${sanitize(context)} | message=${sanitize(message)}"
            if (throwable != null) {
                Log.e(AppConfig.LOG_TAG, sanitizedMessage, throwable)
            } else {
                Log.e(AppConfig.LOG_TAG, sanitizedMessage)
            }
        } catch (_: RuntimeException) {
            // Safe no-op in pure JVM JUnit tests where android.util.Log is stubbed.
        }
    }

    /**
     * Sanitizes a string by stripping inline binary/audio blobs and redacting API keys or tokens.
     *
     * @param rawInput Unfiltered string intended for Logcat.
     * @return Safe sanitized string with inline data removed and secrets redacted.
     */
    fun sanitize(rawInput: String): String {
        var result = inlineDataUriPattern.replace(rawInput, "[INLINE_DATA_STRIPPED]")
        result = rawBase64BlobPattern.replace(result, "[INLINE_BINARY_STRIPPED]")
        result = apiKeyPattern.replace(result, "[REDACTED_API_KEY]")
        result = bearerPattern.replace(result, "Bearer [REDACTED_TOKEN]")
        result = tokenParamPattern.replace(result) { match ->
            val key = match.groupValues[1]
            "$key=[REDACTED]"
        }
        return result
    }

    /**
     * Formats any parameter value safely, replacing raw ByteArray audio buffers with byte-length placeholders.
     *
     * @param value Arbitrary parameter value passed to logging helpers.
     * @return Sanitized string representation.
     */
    private fun formatValue(value: Any?): String {
        return when (value) {
            null -> "null"
            is ByteArray -> "[INLINE_AUDIO_OR_BYTES_STRIPPED:${value.size}B]"
            else -> sanitize(value.toString())
        }
    }

    /**
     * Safely emits an android.util.Log.i line under AppConfig.LOG_TAG without throwing in JVM tests.
     *
     * @param payload Formatted log payload.
     */
    private fun safeLogInfo(payload: String) {
        try {
            Log.i(AppConfig.LOG_TAG, payload)
        } catch (_: RuntimeException) {
            // Safe no-op in pure JVM JUnit tests where android.util.Log is stubbed.
        }
    }
}
