package com.lumaveyra.app

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal object AiClient {
    suspend fun ask(baseUrl: String, question: String, preferences: String): String =
        withContext(Dispatchers.IO) {
            require(baseUrl.startsWith("https://")) { "The AI endpoint must use HTTPS." }
            val connection = URL(baseUrl.trimEnd('/') + "/v1/coach").openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "POST"
                connection.connectTimeout = 12_000
                connection.readTimeout = 30_000
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.setRequestProperty("Accept", "application/json")
                val payload = JSONObject()
                    .put("question", question.take(1200))
                    .put("preferences", preferences.take(180))
                    .toString()
                connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                val response = try { JSONObject(responseText) } catch (_: Exception) {
                    throw IOException("The AI service returned an unreadable response.")
                }
                if (status !in 200..299) {
                    throw IOException(response.optString("error").ifBlank { "AI request failed ($status)." })
                }
                response.optString("answer").takeIf { it.isNotBlank() }
                    ?: throw IOException("The AI service returned an empty answer.")
            } finally {
                connection.disconnect()
            }
        }
}
