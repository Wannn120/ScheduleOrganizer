package com.example.scheduleorganizer.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL

/**
 * OpenAI-compatible client with basic retry/backoff and clearer errors.
 */
class OpenAIClient(private val apiKey: String, private val model: String = "gpt-3.5-turbo") : AIClient {
    override suspend fun chat(prompt: String): String = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) throw IllegalStateException("API key not configured")

        var lastError: Exception? = null
        val maxAttempts = 3
        var attempt = 0

        while (attempt < maxAttempts) {
            attempt++
            try {
                val endpoint = URL("https://api.openai.com/v1/chat/completions")
                val conn = (endpoint.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Authorization", "Bearer $apiKey")
                    setRequestProperty("Content-Type", "application/json")
                    doOutput = true
                    connectTimeout = 15000
                    readTimeout = 30000
                }

                val body = JSONObject().apply {
                    put("model", model)
                    put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt)))
                    put("max_tokens", 800)
                }

                BufferedOutputStream(conn.outputStream).use { out ->
                    out.write(body.toString().toByteArray(Charsets.UTF_8))
                    out.flush()
                }

                val code = conn.responseCode
                val reader = BufferedReader(InputStreamReader(if (code in 200..299) conn.inputStream else conn.errorStream))
                val responseText = reader.readText()
                reader.close()
                conn.disconnect()

                if (code !in 200..299) {
                    throw IllegalStateException("OpenAI API error (code=$code): $responseText")
                }

                // parse response safely
                try {
                    val json = JSONObject(responseText)
                    val choices = json.optJSONArray("choices")
                    if (choices != null && choices.length() > 0) {
                        val message = choices.getJSONObject(0).optJSONObject("message")
                        if (message != null) return@withContext message.optString("content", responseText)
                    }
                } catch (e: Exception) {
                    // fall through to return raw response
                }
                return@withContext responseText
            } catch (e: SocketTimeoutException) {
                lastError = e
            } catch (e: Exception) {
                lastError = e
                // for some errors, break early if unrecoverable
                if (e is IllegalStateException && e.message?.contains("API key") == true) break
            }

            // backoff before retrying
            val backoff = 500L * attempt
            delay(backoff)
        }

        throw lastError ?: IllegalStateException("Unknown OpenAI client error")
    }

    suspend fun validate(): Boolean = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext false
        try {
            val endpoint = URL("https://api.openai.com/v1/models")
            val conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Authorization", "Bearer $apiKey")
                connectTimeout = 8000
                readTimeout = 8000
            }
            val code = conn.responseCode
            conn.disconnect()
            return@withContext code in 200..299
        } catch (e: Exception) {
            return@withContext false
        }
    }
}


