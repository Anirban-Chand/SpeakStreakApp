package com.speakstreak.app.ai

import com.speakstreak.app.config.AppConfig
import com.speakstreak.app.logging.SpeakStreakLogger
import com.speakstreak.app.model.OpsActionRecord
import com.speakstreak.app.model.OpsExecutionResult
import com.speakstreak.app.model.OpsProposalResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Lightweight HTTP/JSON client talking to SpeakStreak's Cloud Run ADK Action Ops backend.
 * Uses HttpURLConnection + org.json on Dispatchers.IO with 30s connect/read timeouts.
 */
class OpsAgentClient(
    private val baseUrl: String = AppConfig.OPS_AGENT_BASE_URL,
    private val timeoutMs: Int = AppConfig.OPS_AGENT_TIMEOUT_MS,
) {

    /**
     * Sends an on-device voice transcript + telemetry snapshot to `POST /ops/propose`.
     */
    suspend fun proposeAction(
        transcript: String,
        track: String,
        speakerId: String,
        telemetry: Map<String, Any>,
    ): OpsProposalResult {
        SpeakStreakLogger.logFunctionCall(
            fn = "OpsAgentClient.proposeAction",
            params = mapOf(
                "track" to track,
                "speakerId" to speakerId,
                "charLength" to transcript.length,
            ),
        )
        val body = JSONObject().apply {
            put("transcript", transcript)
            put("track", track)
            put("speaker_id", speakerId)
            put("telemetry", mapToJsonObject(telemetry))
        }
        val response = postJson(path = "/ops/propose", body = body)
        val status = response.optString("status", "")
        return when (status) {
            "AWAITING_CONFIRMATION" -> OpsProposalResult.AwaitingConfirmation(
                sessionId = response.getString("session_id"),
                approvalId = response.optString("approval_id", ""),
                toolName = response.optString("tool_name", ""),
                riskTier = response.optString("risk_tier", "HIGH"),
                proposedArgs = jsonObjectToMap(response.optJSONObject("proposed_args")),
                agentNote = response.optString("agent_note", ""),
            )

            "NO_ACTION" -> OpsProposalResult.NoAction(
                message = response.optString("message", "No operational action detected."),
            )

            else -> throw IOException("Unexpected /ops/propose status: '$status'")
        }
    }

    /**
     * Submits the human-in-the-loop decision (and optional edited field overrides) to `POST /ops/execute`.
     */
    suspend fun executeAction(
        sessionId: String,
        approved: Boolean,
        overrides: Map<String, Any>?,
    ): OpsExecutionResult {
        SpeakStreakLogger.logFunctionCall(
            fn = "OpsAgentClient.executeAction",
            params = mapOf(
                "sessionId" to sessionId,
                "approved" to approved,
                "overrideCount" to (overrides?.size ?: 0),
            ),
        )
        val body = JSONObject().apply {
            put("session_id", sessionId)
            put("approved", approved)
            if (overrides != null) {
                put("overrides", mapToJsonObject(overrides))
            } else {
                put("overrides", JSONObject.NULL)
            }
        }
        val response = postJson(path = "/ops/execute", body = body)
        val status = response.optString("status", "")
        return if (status == "REJECTED" || !approved) {
            OpsExecutionResult.Rejected(
                toolName = response.optString("tool_name", ""),
                summary = response.optString(
                    "summary",
                    "Action cancelled by operator. No backend write occurred.",
                ),
            )
        } else {
            OpsExecutionResult.Executed(
                auditId = response.optString("audit_id", ""),
                toolName = response.optString("tool_name", ""),
                finalPayload = jsonObjectToMap(response.optJSONObject("final_payload")),
                summary = response.optString("summary", ""),
            )
        }
    }

    /**
     * Fetches the latest persisted ops audit records from `GET /ops/actions?limit=...`.
     */
    suspend fun fetchRecentActions(limit: Int = 10): List<OpsActionRecord> {
        SpeakStreakLogger.logFunctionCall(
            fn = "OpsAgentClient.fetchRecentActions",
            params = mapOf("limit" to limit),
        )
        val response = getJson(path = "/ops/actions?limit=$limit")
        val actionsArray = response.optJSONArray("actions") ?: JSONArray()
        val records = ArrayList<OpsActionRecord>(actionsArray.length())
        for (i in 0 until actionsArray.length()) {
            val item = actionsArray.optJSONObject(i) ?: continue
            records.add(
                OpsActionRecord(
                    auditId = item.optString("audit_id", ""),
                    toolName = item.optString("tool_name", ""),
                    riskTier = item.optString("risk_tier", ""),
                    status = item.optString("status", ""),
                    payload = jsonObjectToMap(item.optJSONObject("payload")),
                    speakerId = item.optString("speaker_id", ""),
                    telemetry = jsonObjectToMap(item.optJSONObject("telemetry")),
                    createdAt = item.optString("created_at", ""),
                ),
            )
        }
        return records
    }

    private suspend fun postJson(path: String, body: JSONObject): JSONObject =
        withContext(Dispatchers.IO) {
            executeHttpJson(
                method = "POST",
                urlString = "${baseUrl.trimEnd('/')}$path",
                requestBody = body.toString(),
            )
        }

    private suspend fun getJson(path: String): JSONObject =
        withContext(Dispatchers.IO) {
            executeHttpJson(
                method = "GET",
                urlString = "${baseUrl.trimEnd('/')}$path",
                requestBody = null,
            )
        }

    private fun executeHttpJson(
        method: String,
        urlString: String,
        requestBody: String?,
    ): JSONObject {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("Accept", "application/json")
            if (requestBody != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
        }
        return try {
            if (requestBody != null) {
                connection.outputStream.use { out ->
                    out.write(requestBody.toByteArray(Charsets.UTF_8))
                }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }
            val rawText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IOException("HTTP $code from $urlString: ${rawText.take(300)}")
            }
            if (rawText.isBlank()) JSONObject() else JSONObject(rawText)
        } finally {
            connection.disconnect()
        }
    }

    private fun mapToJsonObject(map: Map<String, Any>): JSONObject {
        val obj = JSONObject()
        for ((key, value) in map) {
            obj.put(key, toJsonValue(value))
        }
        return obj
    }

    private fun toJsonValue(value: Any?): Any = when (value) {
        null -> JSONObject.NULL
        is Map<*, *> -> {
            val nested = JSONObject()
            for ((k, v) in value) {
                if (k != null) nested.put(k.toString(), toJsonValue(v))
            }
            nested
        }
        is Iterable<*> -> {
            val arr = JSONArray()
            for (item in value) arr.put(toJsonValue(item))
            arr
        }
        is Boolean, is Int, is Long, is Double, is Float, is String -> value
        else -> value.toString()
    }

    private fun jsonObjectToMap(obj: JSONObject?): Map<String, Any> {
        if (obj == null) return emptyMap()
        val result = LinkedHashMap<String, Any>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val raw = obj.opt(key)
            if (raw != null && raw != JSONObject.NULL) {
                result[key] = fromJsonValue(raw)
            }
        }
        return result
    }

    private fun fromJsonValue(raw: Any): Any = when (raw) {
        is JSONObject -> jsonObjectToMap(raw)
        is JSONArray -> buildList {
            for (i in 0 until raw.length()) {
                val item = raw.opt(i)
                if (item != null && item != JSONObject.NULL) {
                    add(fromJsonValue(item))
                }
            }
        }
        else -> raw
    }
}
