package com.lumaveyra.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Calls the LUMAVEYRA server-side AI gateway. Provider credentials are never stored in the APK.
 * Configure -PVISION_AI_ENDPOINT=https://your-worker.example/ when building after deploying backend/worker.js.
 */
object AiVisionClient {
    suspend fun ask(question: String, profile: String): String = withContext(Dispatchers.IO) {
        val endpoint = BuildConfig.VISION_AI_ENDPOINT.trim()
        require(endpoint.startsWith("https://")) {
            "A secure HTTPS AI backend endpoint has not been configured."
        }
        val connection = (URL(endpoint.trimEnd('/') + "/vision").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 12000
            readTimeout = 30000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val payload = JSONObject()
                .put("question", question.take(2000))
                .put("profile", profile.take(200))
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) error("AI service returned HTTP $status")
            JSONObject(body).optString("answer").takeIf { it.isNotBlank() }
                ?: error("AI service returned an empty response")
        } finally {
            connection.disconnect()
        }
    }
}
