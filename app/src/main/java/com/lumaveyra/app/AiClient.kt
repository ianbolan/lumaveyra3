package com.lumaveyra.app

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class AiProfileSuggestion(
    val text: Int,
    val spacing: Int,
    val contrast: Int,
    val warmth: Int,
    val motion: Boolean,
    val definition: Int,
    val tracking: Int,
    val sharpness: Int,
    val edgeBoost: Int,
    val weightBoost: Int,
    val characterGap: Int,
    val lineGap: Int,
    val focusMode: Boolean,
    val filterMode: Int,
    val explanation: String
)

internal object AiClient {
    suspend fun recommend(baseUrl: String, answers: List<Int>): AiProfileSuggestion =
        withContext(Dispatchers.IO) {
            require(baseUrl.startsWith("https://")) { "The AI endpoint must use HTTPS." }
            val connection = URL(baseUrl.trimEnd('/') + "/v1/recommendation").openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "POST"
                connection.connectTimeout = 12_000
                connection.readTimeout = 35_000
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.setRequestProperty("Accept", "application/json")
                val payload = JSONObject().put("answers", org.json.JSONArray(answers)).toString()
                connection.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                val response = try { JSONObject(responseText) } catch (_: Exception) {
                    throw IOException("The AI profile service returned an unreadable response.")
                }
                if (status !in 200..299) {
                    throw IOException(response.optString("error").ifBlank { "AI profile request failed ($status)." })
                }
                val values = response.getJSONObject("settings")
                val suggestion = AiProfileSuggestion(
                    text = values.getInt("text"),
                    spacing = values.getInt("spacing"),
                    contrast = values.getInt("contrast"),
                    warmth = values.getInt("warmth"),
                    motion = values.getBoolean("motion"),
                    definition = values.getInt("definition"),
                    tracking = values.getInt("tracking"),
                    sharpness = values.getInt("sharpness"),
                    edgeBoost = values.getInt("edgeBoost"),
                    weightBoost = values.getInt("weightBoost"),
                    characterGap = values.getInt("characterGap"),
                    lineGap = values.getInt("lineGap"),
                    focusMode = values.getBoolean("focusMode"),
                    filterMode = values.getInt("filterMode"),
                    explanation = response.optString("explanation")
                )
                require(suggestion.text in 14..30 && suggestion.spacing in 0..4 &&
                    suggestion.contrast in 0..3 && suggestion.warmth in 0..100 &&
                    suggestion.definition in 0..3 && suggestion.tracking in 0..4 &&
                    suggestion.sharpness in 0..3 && suggestion.edgeBoost in 0..4 &&
                    suggestion.weightBoost in 0..4 && suggestion.characterGap in 0..4 &&
                    suggestion.lineGap in 0..4 && suggestion.filterMode in 0..4) { "The AI profile values are outside supported limits." }
                suggestion
            } finally {
                connection.disconnect()
            }
        }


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
