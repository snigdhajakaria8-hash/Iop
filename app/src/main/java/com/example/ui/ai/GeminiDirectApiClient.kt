package com.example.ui.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

private const val GEMINI_API_BASE = "https://generativelanguage.googleapis.com/v1beta"
private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

data class AiChatTurn(
    val role: String,
    val text: String
)

class GeminiHttpException(
    val statusCode: Int,
    override val message: String
) : IOException(message)

data class KeyValidationResult(
    val midFastModel: String,
    val turboFastModel: String,
    val availableCount: Int
)

/**
 * Direct Gemini REST API client with warm connection pooling and SSE streaming.
 * Sends the API key solely in the x-goog-api-key header (never in URL query parameters or logs).
 */
class GeminiDirectApiClient {
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(ConnectionPool(5, 5, TimeUnit.MINUTES))
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    private fun extractApiError(body: String?, fallback: String): String {
        if (body.isNullOrBlank()) return fallback
        return runCatching {
            val json = JSONObject(body)
            json.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() } ?: fallback
        }.getOrDefault(fallback)
    }

    private fun selectPreferredModels(available: List<String>): Pair<String, String> {
        val turboFastPreferred = listOf(
            "gemini-3.5-flash-lite",
            "gemini-2.5-flash-lite",
            "gemini-2.0-flash-lite",
            "gemini-2.5-flash",
            "gemini-2.0-flash"
        )
        val midFastPreferred = listOf(
            "gemini-3.5-flash-lite",
            "gemini-4-hydrogen",
            "gemini-3.8-flash",
            "gemini-2.5-flash",
            "gemini-2.0-flash"
        )

        val anyFlashLite = available.firstOrNull { "flash-lite" in it && "image" !in it && "tts" !in it }
        val anyFlash = available.firstOrNull { "flash" in it && "image" !in it && "tts" !in it }
        val anyTextGemini = available.firstOrNull {
            it.startsWith("gemini-") && "image" !in it && "tts" !in it && "embedding" !in it && "audio" !in it
        }

        val midFast = midFastPreferred.firstOrNull { it in available }
            ?: anyFlash
            ?: anyTextGemini
            ?: "gemini-3.5-flash-lite"
        val turboFast = turboFastPreferred.firstOrNull { it in available }
            ?: anyFlashLite
            ?: midFast

        return midFast to turboFast
    }

    suspend fun validateApiKey(rawKey: String, modelOverride: String): KeyValidationResult =
        withContext(Dispatchers.IO) {
            val apiKey = rawKey.trim()
            if (apiKey.isEmpty()) {
                throw IllegalArgumentException("Please enter an API key.")
            }

            val request = Request.Builder()
                .url("$GEMINI_API_BASE/models")
                .addHeader("x-goog-api-key", apiKey)
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string()
                if (!response.isSuccessful) {
                    val msg = extractApiError(rawBody, "HTTP ${response.code}: API key check failed.")
                    throw GeminiHttpException(response.code, msg)
                }

                val root = JSONObject(rawBody.orEmpty())
                val modelsArray = root.optJSONArray("models") ?: JSONArray()
                val usableModels = mutableListOf<String>()
                for (i in 0 until modelsArray.length()) {
                    val obj = modelsArray.optJSONObject(i) ?: continue
                    val methods = obj.optJSONArray("supportedGenerationMethods") ?: continue
                    var supportsGenerate = false
                    for (m in 0 until methods.length()) {
                        if (methods.optString(m) == "generateContent") {
                            supportsGenerate = true
                            break
                        }
                    }
                    if (!supportsGenerate) continue
                    val name = obj.optString("name").removePrefix("models/").trim()
                    if (name.isNotEmpty()) {
                        usableModels.add(name)
                    }
                }

                val cleanOverride = modelOverride.trim().removePrefix("models/")
                val (autoMidFast, autoTurboFast) = selectPreferredModels(usableModels)
                val finalMidFast = if (cleanOverride.isNotEmpty()) cleanOverride else autoMidFast
                val finalTurboFast = if (cleanOverride.isNotEmpty()) cleanOverride else autoTurboFast

                KeyValidationResult(
                    midFastModel = finalMidFast,
                    turboFastModel = finalTurboFast,
                    availableCount = usableModels.size
                )
            }
        }

    suspend fun streamChat(
        apiKey: String,
        modelName: String,
        thinkingLevel: String,
        systemInstruction: String,
        history: List<AiChatTurn>,
        prompt: String,
        maxOutputTokens: Int? = null,
        temperature: Double? = null,
        onChunk: (String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val cleanModel = modelName.trim().removePrefix("models/")
        val contentsJson = JSONArray()
        for (item in history) {
            if (item.text.isBlank()) continue
            val role = if (item.role == "model") "model" else "user"
            contentsJson.put(
                JSONObject()
                    .put("role", role)
                    .put("parts", JSONArray().put(JSONObject().put("text", item.text)))
            )
        }
        contentsJson.put(
            JSONObject()
                .put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", prompt)))
        )

        val generationConfig = JSONObject()
        if (cleanModel.startsWith("gemini-4") || cleanModel.startsWith("gemini-3")) {
            generationConfig.put("thinkingConfig", JSONObject().put("thinkingLevel", thinkingLevel))
        }
        if (maxOutputTokens != null) {
            generationConfig.put("maxOutputTokens", maxOutputTokens)
        }
        if (temperature != null) {
            generationConfig.put("temperature", temperature)
        }

        val payload = JSONObject()
            .put(
                "system_instruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
            )
            .put("contents", contentsJson)
        if (generationConfig.length() > 0) {
            payload.put("generationConfig", generationConfig)
        }

        val request = Request.Builder()
            .url("$GEMINI_API_BASE/models/$cleanModel:streamGenerateContent?alt=sse")
            .addHeader("x-goog-api-key", apiKey.trim())
            .addHeader("Accept", "text/event-stream")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val call = httpClient.newCall(request)
        val buffer = StringBuilder()

        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string()
                    val msg = extractApiError(errBody, "HTTP ${response.code}: Request failed.")
                    throw GeminiHttpException(response.code, msg)
                }

                val source = response.body?.byteStream()?.bufferedReader(Charsets.UTF_8)
                    ?: throw IOException("Empty response stream from Gemini API.")

                source.useLines { lines ->
                    for (line in lines) {
                        coroutineContext.ensureActive()
                        if (!line.startsWith("data:")) continue
                        val data = line.removePrefix("data:").trim()
                        if (data.isEmpty() || data == "[DONE]") continue

                        val json = runCatching { JSONObject(data) }.getOrNull() ?: continue
                        val candidates = json.optJSONArray("candidates") ?: continue
                        val firstCandidate = candidates.optJSONObject(0) ?: continue
                        val content = firstCandidate.optJSONObject("content") ?: continue
                        val parts = content.optJSONArray("parts") ?: continue
                        for (i in 0 until parts.length()) {
                            val part = parts.optJSONObject(i) ?: continue
                            if (part.optBoolean("thought", false)) continue
                            val text = part.optString("text", "")
                            if (text.isNotEmpty()) {
                                buffer.append(text)
                                onChunk(text)
                            }
                        }
                    }
                }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            call.cancel()
            throw e
        }

        buffer.toString()
    }

    suspend fun generateJsonContent(
        apiKey: String,
        modelName: String,
        systemInstruction: String,
        prompt: String,
        temperature: Double = 0.85,
        maxOutputTokens: Int = 700
    ): String = withContext(Dispatchers.IO) {
        val cleanModel = modelName.trim().removePrefix("models/")
        val generationConfig = JSONObject()
            .put("responseMimeType", "application/json")
            .put("temperature", temperature)
            .put("maxOutputTokens", maxOutputTokens)
        if (cleanModel.startsWith("gemini-4") || cleanModel.startsWith("gemini-3")) {
            generationConfig.put("thinkingConfig", JSONObject().put("thinkingLevel", "MINIMAL"))
        }

        val payload = JSONObject()
            .put(
                "system_instruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
            )
            .put(
                "contents",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                )
            )
            .put("generationConfig", generationConfig)

        val request = Request.Builder()
            .url("$GEMINI_API_BASE/models/$cleanModel:generateContent")
            .addHeader("x-goog-api-key", apiKey.trim())
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val call = httpClient.newCall(request)
        try {
            call.execute().use { response ->
                val rawBody = response.body?.string()
                if (!response.isSuccessful) {
                    val msg = extractApiError(rawBody, "HTTP ${response.code}: Request failed.")
                    throw GeminiHttpException(response.code, msg)
                }

                val root = JSONObject(rawBody.orEmpty())
                val candidates = root.optJSONArray("candidates")
                val parts = candidates?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
                val textBuilder = StringBuilder()
                if (parts != null) {
                    for (i in 0 until parts.length()) {
                        val part = parts.optJSONObject(i) ?: continue
                        if (part.optBoolean("thought", false)) continue
                        val text = part.optString("text", "")
                        if (text.isNotEmpty()) {
                            textBuilder.append(text)
                        }
                    }
                }
                val result = textBuilder.toString().trim()
                if (result.isEmpty()) {
                    throw IOException("AI returned an empty theme response.")
                }
                result
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            call.cancel()
            throw e
        }
    }
}
