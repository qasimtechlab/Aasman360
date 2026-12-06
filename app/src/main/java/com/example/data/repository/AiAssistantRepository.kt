package com.example.data.repository

import com.example.core.preferences.AppLanguage
import com.example.core.security.SecureTokenManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

sealed class AiVerificationResult {
    data class Success(val modelName: String) : AiVerificationResult()
    data class Failure(val reason: AiErrorKind, val message: String) : AiVerificationResult()
}

enum class AiErrorKind {
    MISSING_TOKEN,
    INVALID_TOKEN,
    QUOTA_EXCEEDED,
    MODEL_UNAVAILABLE,
    NETWORK_ERROR
}

sealed class AiReplyResult {
    data class Success(val text: String, val modelUsed: String) : AiReplyResult()
    data class Failure(val kind: AiErrorKind, val message: String) : AiReplyResult()
}

data class AiObjectContext(
    val title: String,
    val category: String,
    val summary: String,
    val dataTimestamp: String,
    val source: String
)

/**
 * Connects to the generative AI REST service using ONLY the user's Android-Keystore-encrypted token.
 * Passes token in x-goog-api-key header (never in URL query string or logs) and strips any provider naming from user messages.
 */
class AiAssistantRepository(
    private val okHttpClient: OkHttpClient,
    private val tokenManager: SecureTokenManager
) {
    suspend fun verifyToken(rawToken: String): AiVerificationResult = withContext(Dispatchers.IO) {
        val token = rawToken.trim()
        if (token.isEmpty()) {
            return@withContext AiVerificationResult.Failure(
                AiErrorKind.MISSING_TOKEN,
                "Please paste your AI Token before testing."
            )
        }

        val discovered = discoverSupportedModels(token)
        return@withContext discovered.fold(
            onSuccess = { models ->
                val chosen = pickBestModel(models)
                    ?: return@withContext AiVerificationResult.Failure(
                        AiErrorKind.MODEL_UNAVAILABLE,
                        "No compatible text generation model is enabled for this AI Token."
                    )
                // Smoke-check minimal generateContent call to confirm quota & execution permission
                val testReply = executeGenerateContent(
                    token = token,
                    modelName = chosen,
                    systemInstruction = "Reply with OK.",
                    userPrompt = "Ping",
                    history = emptyList()
                )
                when (testReply) {
                    is AiReplyResult.Success -> {
                        tokenManager.savePreferredModel(chosen)
                        AiVerificationResult.Success(chosen)
                    }
                    is AiReplyResult.Failure -> AiVerificationResult.Failure(testReply.kind, testReply.message)
                }
            },
            onFailure = { err ->
                val msg = err.message ?: "Unable to verify AI Token."
                val kind = when {
                    msg.contains("401") || msg.contains("403") || msg.contains("INVALID") -> AiErrorKind.INVALID_TOKEN
                    msg.contains("429") -> AiErrorKind.QUOTA_EXCEEDED
                    else -> AiErrorKind.NETWORK_ERROR
                }
                AiVerificationResult.Failure(kind, sanitizeUserMessage(msg, kind))
            }
        )
    }

    suspend fun askAasmanAi(
        question: String,
        objectContext: AiObjectContext?,
        conversationHistory: List<Pair<String, String>>,
        language: AppLanguage,
        simpleMode: Boolean
    ): AiReplyResult = withContext(Dispatchers.IO) {
        val token = tokenManager.getToken()
            ?: return@withContext AiReplyResult.Failure(
                AiErrorKind.MISSING_TOKEN,
                "No AI Token configured. Add your token in Settings or Onboarding to activate Aasman AI."
            )

        val modelCandidates = buildList {
            tokenManager.getPreferredModel()?.let { add(it) }
            addAll(FALLBACK_MODELS)
        }.distinct()

        val sysPrompt = buildSystemPrompt(language, simpleMode, objectContext)

        var lastFailure: AiReplyResult.Failure? = null
        for (model in modelCandidates) {
            val res = executeGenerateContent(
                token = token,
                modelName = model,
                systemInstruction = sysPrompt,
                userPrompt = question,
                history = conversationHistory.takeLast(8)
            )
            when (res) {
                is AiReplyResult.Success -> {
                    tokenManager.savePreferredModel(model)
                    return@withContext res
                }
                is AiReplyResult.Failure -> {
                    lastFailure = res
                    if (res.kind == AiErrorKind.INVALID_TOKEN || res.kind == AiErrorKind.QUOTA_EXCEEDED) {
                        return@withContext res
                    }
                    // If model unavailable (404), try discovering available models once
                    if (res.kind == AiErrorKind.MODEL_UNAVAILABLE) {
                        val discovered = discoverSupportedModels(token).getOrNull().orEmpty()
                        val discoveredBest = pickBestModel(discovered)
                        if (discoveredBest != null && discoveredBest != model) {
                            val retry = executeGenerateContent(
                                token = token,
                                modelName = discoveredBest,
                                systemInstruction = sysPrompt,
                                userPrompt = question,
                                history = conversationHistory.takeLast(8)
                            )
                            if (retry is AiReplyResult.Success) {
                                tokenManager.savePreferredModel(discoveredBest)
                                return@withContext retry
                            }
                        }
                    }
                }
            }
        }
        return@withContext lastFailure ?: AiReplyResult.Failure(
            AiErrorKind.NETWORK_ERROR,
            "Unable to reach the AI service right now. Please check your connection."
        )
    }

    private fun discoverSupportedModels(token: String): Result<List<String>> {
        val req = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models")
            .header("x-goog-api-key", token)
            .get()
            .build()
        return try {
            okHttpClient.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val code = resp.code
                    return Result.failure(IllegalStateException("HTTP $code: ${extractApiError(bodyStr)}"))
                }
                val root = JSONObject(bodyStr)
                val arr = root.optJSONArray("models") ?: JSONArray()
                val names = mutableListOf<String>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val methods = obj.optJSONArray("supportedGenerationMethods")
                    var supportsGenerate = false
                    if (methods != null) {
                        for (j in 0 until methods.length()) {
                            if (methods.optString(j) == "generateContent") {
                                supportsGenerate = true
                                break
                            }
                        }
                    }
                    if (supportsGenerate) {
                        val rawName = obj.optString("name").removePrefix("models/")
                        if (rawName.isNotBlank()) names.add(rawName)
                    }
                }
                Result.success(names)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun pickBestModel(available: List<String>): String? {
        if (available.isEmpty()) return null
        val preferredOrder = listOf(
            "gemini-2.5-flash",
            "gemini-2.5-flash-lite",
            "gemini-2.0-flash",
            "gemini-2.5-pro",
            "gemini-1.5-flash"
        )
        for (pref in preferredOrder) {
            available.firstOrNull { it.equals(pref, ignoreCase = true) }?.let { return it }
        }
        return available.firstOrNull { it.contains("flash", ignoreCase = true) && !it.contains("image") && !it.contains("audio") }
            ?: available.firstOrNull()
    }

    private fun executeGenerateContent(
        token: String,
        modelName: String,
        systemInstruction: String,
        userPrompt: String,
        history: List<Pair<String, String>>
    ): AiReplyResult {
        val cleanModel = modelName.removePrefix("models/")
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent"

        val contentsArray = JSONArray()
        for ((role, text) in history) {
            val apiRole = if (role == "assistant") "model" else "user"
            contentsArray.put(
                JSONObject().apply {
                    put("role", apiRole)
                    put("parts", JSONArray().put(JSONObject().put("text", text)))
                }
            )
        }
        contentsArray.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
            }
        )

        val payload = JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemInstruction)))
            )
            put("contents", contentsArray)
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.4)
                    put("maxOutputTokens", 900)
                }
            )
        }

        val req = Request.Builder()
            .url(url)
            .header("x-goog-api-key", token)
            .post(payload.toString().toRequestBody(JSON_MEDIA))
            .build()

        return try {
            okHttpClient.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val detail = extractApiError(bodyStr)
                    val kind = when (resp.code) {
                        400, 401, 403 -> if (detail.contains("API key", ignoreCase = true) || detail.contains("token", ignoreCase = true) || resp.code in listOf(401, 403)) AiErrorKind.INVALID_TOKEN else AiErrorKind.MODEL_UNAVAILABLE
                        404 -> AiErrorKind.MODEL_UNAVAILABLE
                        429 -> AiErrorKind.QUOTA_EXCEEDED
                        else -> AiErrorKind.NETWORK_ERROR
                    }
                    return AiReplyResult.Failure(kind, sanitizeUserMessage(detail, kind))
                }

                val root = JSONObject(bodyStr)
                val candidates = root.optJSONArray("candidates")
                val first = candidates?.optJSONObject(0)
                val parts = first?.optJSONObject("content")?.optJSONArray("parts")
                val text = buildString {
                    if (parts != null) {
                        for (i in 0 until parts.length()) {
                            append(parts.optJSONObject(i)?.optString("text").orEmpty())
                        }
                    }
                }.trim()

                if (text.isBlank()) {
                    AiReplyResult.Failure(AiErrorKind.MODEL_UNAVAILABLE, "Empty response returned by AI service.")
                } else {
                    AiReplyResult.Success(text, cleanModel)
                }
            }
        } catch (e: Exception) {
            AiReplyResult.Failure(
                AiErrorKind.NETWORK_ERROR,
                "Network error communicating with AI service: ${e.localizedMessage ?: "Connection failed"}"
            )
        }
    }

    private fun buildSystemPrompt(
        language: AppLanguage,
        simpleMode: Boolean,
        ctx: AiObjectContext?
    ): String = buildString {
        appendLine("You are Aasman AI, the scientific assistant inside Aasman360 ('Explore Everything Above You').")
        appendLine("Strict scientific integrity rules:")
        appendLine("1. NEVER fabricate live positions, weather measurements, flight telemetry, or satellite orbital elements.")
        appendLine("2. Clearly distinguish propagated/estimated calculations (such as SGP4 satellite orbits or Keplerian planetary positions) from measured observations (such as ADS-B transponders or weather observations).")
        appendLine("3. Explicitly note when information is missing or unavailable.")
        appendLine("4. Never mention underlying AI model vendor names or API provider names.")
        if (simpleMode) {
            appendLine("5. Explain concepts clearly in accessible, plain language suitable for everyday skywatchers.")
        } else {
            appendLine("5. Provide crisp, detailed aerospace and astronomical explanations including orbital/physical terminology.")
        }
        if (language == AppLanguage.URDU) {
            appendLine("6. Respond primarily in natural, clear Urdu (اردو script) while keeping technical identifiers (like NORAD IDs or ICAO hex) legible.")
        } else {
            appendLine("6. Respond in clear English.")
        }
        if (ctx != null) {
            appendLine()
            appendLine("--- VERIFIED SELECTED OBJECT CONTEXT ---")
            appendLine("Object: ${ctx.title}")
            appendLine("Category: ${ctx.category}")
            appendLine("Source: ${ctx.source}")
            appendLine("Timestamp: ${ctx.dataTimestamp}")
            appendLine("Available measurements/details: ${ctx.summary}")
            appendLine("Explain and contextualize ONLY the verified data above without inventing additional live metrics.")
        }
    }

    private fun extractApiError(jsonBody: String): String {
        return runCatching {
            JSONObject(jsonBody).optJSONObject("error")?.optString("message").orEmpty()
        }.getOrDefault("").ifBlank { "Request failed" }
    }

    private fun sanitizeUserMessage(raw: String, kind: AiErrorKind): String = when (kind) {
        AiErrorKind.MISSING_TOKEN -> "No AI Token found. Please paste and save your token."
        AiErrorKind.INVALID_TOKEN -> "The supplied AI Token appears invalid or lacks permission. Please verify and paste a valid token."
        AiErrorKind.QUOTA_EXCEEDED -> "AI Token quota or rate limit reached. Please wait briefly or check your token quota."
        AiErrorKind.MODEL_UNAVAILABLE -> "Requested AI model is temporarily unavailable for this token."
        AiErrorKind.NETWORK_ERROR -> "Unable to connect to the AI service. Check your internet connection and retry."
    }

    companion object {
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
        private val FALLBACK_MODELS = listOf(
            "gemini-2.5-flash",
            "gemini-2.5-flash-lite",
            "gemini-2.0-flash"
        )
    }
}
