package app.flameproject.recorder.data.ai

import android.util.Base64
import app.flameproject.recorder.data.local.AiProviderConfig
import app.flameproject.recorder.data.local.AiProviderType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

@Serializable
data class AiAnalysisResult(
    val transcript: String = "",
    val summary: String = ""
)

data class AiConnectionTestResult(
    val success: Boolean,
    val latencyMs: Long = 0L,
    val errorMessage: String? = null
)

data class UploadPayload(
    val bytes: ByteArray,
    val mimeType: String,
    val openAiFormat: String
)

/**
 * Direct client calls against the configured BYOK provider endpoint.
 */
class AiRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(300, TimeUnit.SECONDS)
        .writeTimeout(300, TimeUnit.SECONDS)
        .build()

    fun getDefaultBaseUrl(provider: AiProviderType): String = AiProviderDefaults.baseUrl(provider)

    fun getDefaultModel(provider: AiProviderType): String = AiProviderDefaults.model(provider)

    suspend fun testConnection(
        provider: AiProviderType,
        config: AiProviderConfig
    ): AiConnectionTestResult = withContext(Dispatchers.IO) {
        val apiKey = config.apiKey.trim()
        if (apiKey.isEmpty()) {
            return@withContext AiConnectionTestResult(false, 0L, "missing_api_key")
        }
        val baseUrl = config.baseUrl.ifBlank { getDefaultBaseUrl(provider) }.trimEnd('/')
        val model = config.model.ifBlank { getDefaultModel(provider) }
        val startedAt = System.currentTimeMillis()
        var attempt = 0
        while (attempt < TEST_MAX_ATTEMPTS) {
            attempt++
            try {
                val request = buildProbeRequest(provider, baseUrl, model, apiKey)
                client.newCall(request).execute().use { response ->
                    val latency = System.currentTimeMillis() - startedAt
                    if (response.isSuccessful) {
                        return@withContext AiConnectionTestResult(true, latency)
                    }
                    val body = runCatching { response.body?.string().orEmpty() }.getOrDefault("")
                    return@withContext AiConnectionTestResult(
                        false,
                        latency,
                        "HTTP ${response.code}: ${body.take(300)}"
                    )
                }
            } catch (e: IOException) {
                if (attempt >= TEST_MAX_ATTEMPTS) {
                    return@withContext AiConnectionTestResult(
                        false,
                        System.currentTimeMillis() - startedAt,
                        e.localizedMessage ?: "connection_failed"
                    )
                }
                delay(retryDelayMillis(attempt))
            }
        }
        AiConnectionTestResult(false, 0L, "connection_failed")
    }

    suspend fun analyzeAudio(
        provider: AiProviderType,
        config: AiProviderConfig,
        payload: UploadPayload,
        replyLanguageName: String
    ): AiAnalysisResult = withContext(Dispatchers.IO) {
        val apiKey = config.apiKey.trim()
        if (apiKey.isEmpty()) throw IOException("missing_api_key")
        val baseUrl = config.baseUrl.ifBlank { getDefaultBaseUrl(provider) }.trimEnd('/')
        val model = config.model.ifBlank { getDefaultModel(provider) }
        val userPrompt = buildUserPrompt(replyLanguageName)

        var attempt = 0
        var includeResponseFormat = provider != AiProviderType.GOOGLE
        while (attempt < MAX_ATTEMPTS) {
            attempt++
            try {
                val raw = executeAnalysisRequest(provider, baseUrl, model, apiKey, payload, userPrompt, includeResponseFormat)
                val extracted = extractJsonPayload(raw) ?: throw UnparseableOutputException()
                return@withContext json.decodeFromString<AiAnalysisResult>(extracted)
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpStatusException) {
                if (provider != AiProviderType.GOOGLE && includeResponseFormat && e.code == 400 &&
                    e.body.contains("response_format", ignoreCase = true)
                ) {
                    includeResponseFormat = false
                    attempt = 0
                    continue
                }
                if (e.isRetryable && attempt < MAX_ATTEMPTS) {
                    delay(retryDelayMillis(attempt))
                    continue
                }
                throw IOException("HTTP ${e.code}: ${e.body.take(300)}")
            } catch (e: UnparseableOutputException) {
                if (attempt < MAX_ATTEMPTS) {
                    delay(retryDelayMillis(attempt))
                    continue
                }
                throw IOException("unparseable_output")
            } catch (e: IOException) {
                if (attempt < MAX_ATTEMPTS) {
                    delay(retryDelayMillis(attempt))
                    continue
                }
                throw e
            }
        }
        throw IOException("analysis_failed")
    }

    private fun executeAnalysisRequest(
        provider: AiProviderType,
        baseUrl: String,
        model: String,
        apiKey: String,
        payload: UploadPayload,
        userPrompt: String,
        includeResponseFormat: Boolean
    ): String {
        val request = if (provider == AiProviderType.GOOGLE) {
            buildGoogleAnalysisRequest(baseUrl, model, apiKey, payload, userPrompt)
        } else {
            buildOpenAiAnalysisRequest(baseUrl, model, apiKey, payload, userPrompt, includeResponseFormat)
        }
        client.newCall(request).execute().use { response ->
            val body = runCatching { response.body?.string().orEmpty() }.getOrDefault("")
            if (!response.isSuccessful) throw HttpStatusException(response.code, body)
            return extractEnvelopeText(provider, body)
        }
    }

    private fun buildGoogleAnalysisRequest(
        baseUrl: String,
        model: String,
        apiKey: String,
        payload: UploadPayload,
        userPrompt: String
    ): Request {
        val url = "$baseUrl/models/$model:generateContent?key=$apiKey"
        val encoded = Base64.encodeToString(payload.bytes, Base64.NO_WRAP)
        val body = buildJsonObject {
            put("systemInstruction", buildJsonObject {
                put("parts", buildJsonArray {
                    add(buildJsonObject { put("text", SYSTEM_PROMPT) })
                })
            })
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", userPrompt) })
                        add(buildJsonObject {
                            put("inlineData", buildJsonObject {
                                put("mimeType", payload.mimeType)
                                put("data", encoded)
                            })
                        })
                    })
                })
            })
            put("generationConfig", buildJsonObject {
                put("temperature", 0.2)
                put("maxOutputTokens", 8192)
                put("responseMimeType", "application/json")
            })
        }.toString()
        return Request.Builder()
            .url(url)
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()
    }

    private fun buildOpenAiAnalysisRequest(
        baseUrl: String,
        model: String,
        apiKey: String,
        payload: UploadPayload,
        userPrompt: String,
        includeResponseFormat: Boolean
    ): Request {
        val url = "$baseUrl/chat/completions"
        val encoded = Base64.encodeToString(payload.bytes, Base64.NO_WRAP)
        val body = buildJsonObject {
            put("model", model)
            put("temperature", 0.2)
            put("stream", false)
            if (includeResponseFormat) {
                put("response_format", buildJsonObject { put("type", "json_object") })
            }
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", "system")
                    put("content", SYSTEM_PROMPT)
                })
                add(buildJsonObject {
                    put("role", "user")
                    put("content", buildJsonArray {
                        add(buildJsonObject {
                            put("type", "text")
                            put("text", userPrompt)
                        })
                        add(buildJsonObject {
                            put("type", "input_audio")
                            put("input_audio", buildJsonObject {
                                put("data", encoded)
                                put("format", payload.openAiFormat)
                            })
                        })
                    })
                })
            })
        }.toString()
        return Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody("application/json".toMediaType()))
            .build()
    }

    private fun buildProbeRequest(
        provider: AiProviderType,
        baseUrl: String,
        model: String,
        apiKey: String
    ): Request {
        return if (provider == AiProviderType.GOOGLE) {
            val url = "$baseUrl/models/$model:generateContent?key=$apiKey"
            val body = buildJsonObject {
                put("contents", buildJsonArray {
                    add(buildJsonObject {
                        put("parts", buildJsonArray {
                            add(buildJsonObject { put("text", "Reply ok") })
                        })
                    })
                })
            }.toString()
            Request.Builder().url(url).post(body.toRequestBody("application/json".toMediaType())).build()
        } else {
            val url = "$baseUrl/chat/completions"
            val body = buildJsonObject {
                put("model", model)
                put("max_tokens", 8)
                put("messages", buildJsonArray {
                    add(buildJsonObject {
                        put("role", "user")
                        put("content", "Reply ok")
                    })
                })
            }.toString()
            Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(body.toRequestBody("application/json".toMediaType()))
                .build()
        }
    }

    private fun extractEnvelopeText(provider: AiProviderType, body: String): String {
        val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
            ?: throw UnparseableOutputException()
        if (provider == AiProviderType.GOOGLE) {
            val parts = root["candidates"]?.jsonArray?.firstOrNull()?.jsonObject
                ?.get("content")?.jsonObject?.get("parts")?.jsonArray
                ?: return ""
            return parts.mapNotNull { part ->
                part.jsonObject["text"]?.jsonPrimitive?.content
            }.joinToString("")
        }
        val message = root["choices"]?.jsonArray?.firstOrNull()?.jsonObject
            ?.get("message")?.jsonObject ?: return ""
        return message["content"]?.jsonPrimitive?.content.orEmpty()
    }

    private fun extractJsonPayload(raw: String): String? {
        val trimmed = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val startIndex = trimmed.indexOf('{')
        val endIndex = trimmed.lastIndexOf('}')
        if (startIndex == -1 || endIndex <= startIndex) return null
        return trimmed.substring(startIndex, endIndex + 1)
    }

    private fun buildUserPrompt(replyLanguageName: String): String =
        "Listen to the attached recording. Transcribe the speech faithfully and write a short summary " +
            "of what the recording contains. Write both the transcript and the summary in $replyLanguageName. " +
            "Annotate non-speech sounds and ambient context inline in parentheses, for example (bird chirping) " +
            "or (coughing). Do not invent words that are not spoken. Return JSON only with keys " +
            "\"transcript\" and \"summary\"."

    private fun retryDelayMillis(attempt: Int): Long = when (attempt) {
        1 -> 800L
        2 -> 2000L
        else -> 4000L
    }

    private class HttpStatusException(val code: Int, val body: String) : IOException("HTTP $code") {
        val isRetryable: Boolean get() = code == 429 || code >= 500
    }

    private class UnparseableOutputException : IOException("unparseable_output")

    companion object {
        private const val MAX_ATTEMPTS = 3
        private const val TEST_MAX_ATTEMPTS = 2
        const val SYSTEM_PROMPT =
            "You are an audio transcription assistant. Accuracy of the transcript matters more than style. " +
                "Keep spoken filler words only where they carry meaning. Preserve paragraph breaks where the speaker pauses. " +
                "Also include every audible ambient sound and non-speech event in the transcript, such as birdsong, " +
                "coughing, and sighing, marking each one in parentheses inline at the point where it is heard."
    }
}
