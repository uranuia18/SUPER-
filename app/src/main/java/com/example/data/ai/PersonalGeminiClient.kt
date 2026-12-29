package com.example.data.ai

import android.util.Base64
import com.example.data.model.AiAudioResult
import com.example.data.model.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

/**
 * Lightweight zero-dependency Gemini Developer API REST client used exclusively
 * when a learner saves their own personal Gemini API key on-device.
 *
 * Security notes:
 * - Always sends the API key in the `x-goog-api-key` HTTP header (never in the URL).
 * - Never logs API keys or authorization headers.
 */
internal class PersonalGeminiClient(
    private val tokenTracker: AiTokenTracker? = null
) {

    private val defaultModelCandidates = listOf(
        "gemini-3.5-flash-lite",
        "gemini-3.1-flash-lite",
        "gemini-flash-latest",
        "gemini-3.8-flash",
        "gemini-4-hydrogen"
    )

    private val ttsModelCandidates = listOf(
        GeminiModelConfig.TTS_MODEL
    )

    /**
     * Validates the API key against GET /v1beta/models (zero generation quota cost)
     * and returns the best available Flash model name for this key.
     */
    suspend fun validateKey(
        rawKey: String,
        appLanguage: AppLanguage = AppLanguage.ENGLISH
    ): Result<String> = withContext(Dispatchers.IO) {
        val clean = rawKey.trim()
        if (clean.length < 20 || clean.any { it.isWhitespace() }) {
            return@withContext Result.failure(
                IllegalArgumentException(
                    when (appLanguage) {
                        AppLanguage.ARABIC -> "مفتاح API غير صالح. انسخ المفتاح الكامل من Google AI Studio دون مسافات."
                        AppLanguage.FRENCH -> "Clé API invalide. Copiez la clé complète depuis Google AI Studio sans espaces."
                        AppLanguage.ENGLISH -> "Invalid API key format. Copy the full key from Google AI Studio without spaces."
                    }
                )
            )
        }

        val url = URL("$BASE_URL/models?pageSize=100")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = VALIDATE_READ_TIMEOUT_MS
            setRequestProperty("x-goog-api-key", clean)
            setRequestProperty("Accept", "application/json")
        }

        try {
            val code = conn.responseCode
            val body = readBody(conn, code)
            if (code in 200..299) {
                val chosen = pickBestModel(body) ?: defaultModelCandidates.first()
                Result.success(chosen)
            } else {
                Result.failure(buildHttpException(code, body, appLanguage))
            }
        } catch (e: IOException) {
            Result.failure(Exception(mapNetworkError(e, appLanguage)))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn.disconnect()
        }
    }

    suspend fun generateJson(
        apiKey: String,
        preferredModel: String?,
        systemInstruction: String,
        prompt: String,
        maxOutputTokens: Int = 8192,
        appLanguage: AppLanguage = AppLanguage.ENGLISH,
        onModelSelected: (String) -> Unit = {}
    ): String {
        val payload = JSONObject()
            .put("system_instruction", textContent(null, systemInstruction))
            .put("contents", JSONArray().put(textContent("user", prompt)))
            .put(
                "generationConfig",
                JSONObject()
                    .put("responseMimeType", "application/json")
                    .put("maxOutputTokens", maxOutputTokens)
                    .put("temperature", 0.3)
            )
        val text = generateWithModelFallback(apiKey, preferredModel, payload, appLanguage, onModelSelected)
        return stripJsonFences(text)
    }

    suspend fun generateText(
        apiKey: String,
        preferredModel: String?,
        systemInstruction: String,
        prompt: String,
        maxOutputTokens: Int = 4096,
        appLanguage: AppLanguage = AppLanguage.ENGLISH,
        onModelSelected: (String) -> Unit = {}
    ): String {
        val payload = JSONObject()
            .put("system_instruction", textContent(null, systemInstruction))
            .put("contents", JSONArray().put(textContent("user", prompt)))
            .put(
                "generationConfig",
                JSONObject()
                    .put("maxOutputTokens", maxOutputTokens)
                    .put("temperature", 0.4)
            )
        return generateWithModelFallback(apiKey, preferredModel, payload, appLanguage, onModelSelected).trim()
    }

    suspend fun generateChat(
        apiKey: String,
        preferredModel: String?,
        systemInstruction: String,
        contents: JSONArray,
        maxOutputTokens: Int = 4096,
        appLanguage: AppLanguage = AppLanguage.ENGLISH,
        onModelSelected: (String) -> Unit = {}
    ): String {
        val payload = JSONObject()
            .put("system_instruction", textContent(null, systemInstruction))
            .put("contents", contents)
            .put(
                "generationConfig",
                JSONObject()
                    .put("maxOutputTokens", maxOutputTokens)
                    .put("temperature", 0.45)
            )
        return generateWithModelFallback(apiKey, preferredModel, payload, appLanguage, onModelSelected).trim()
    }

    suspend fun generateWithInlineAudio(
        apiKey: String,
        preferredModel: String?,
        systemInstruction: String,
        audioBytes: ByteArray,
        mimeType: String,
        prompt: String,
        maxOutputTokens: Int = 4096,
        appLanguage: AppLanguage = AppLanguage.ENGLISH,
        onModelSelected: (String) -> Unit = {}
    ): String {
        val base64Audio = Base64.encodeToString(audioBytes, Base64.NO_WRAP)
        val parts = JSONArray()
            .put(
                JSONObject().put(
                    "inline_data",
                    JSONObject()
                        .put("mime_type", mimeType)
                        .put("data", base64Audio)
                )
            )
            .put(JSONObject().put("text", prompt))
        val userContent = JSONObject()
            .put("role", "user")
            .put("parts", parts)

        val payload = JSONObject()
            .put("system_instruction", textContent(null, systemInstruction))
            .put("contents", JSONArray().put(userContent))
            .put(
                "generationConfig",
                JSONObject()
                    .put("responseMimeType", "application/json")
                    .put("maxOutputTokens", maxOutputTokens)
                    .put("temperature", 0.25)
            )
        val text = generateWithModelFallback(apiKey, preferredModel, payload, appLanguage, onModelSelected)
        return stripJsonFences(text)
    }

    suspend fun generateTtsAudio(
        apiKey: String,
        text: String,
        voiceName: String,
        slow: Boolean,
        appLanguage: AppLanguage = AppLanguage.ENGLISH
    ): AiAudioResult = withContext(Dispatchers.IO) {
        val styleInstruction = if (slow) {
            "Read the following German sentence slowly, clearly, and distinctly for a German language learner. Pronounce every syllable and umlaut carefully:\n"
        } else {
            "Read the following German sentence aloud in a natural, clear standard German voice (Hochdeutsch):\n"
        }
        val payload = JSONObject()
            .put("contents", JSONArray().put(textContent("user", "$styleInstruction$text")))
            .put(
                "generationConfig",
                JSONObject()
                    .put("responseModalities", JSONArray().put("AUDIO"))
                    .put(
                        "speechConfig",
                        JSONObject().put(
                            "voiceConfig",
                            JSONObject().put(
                                "prebuiltVoiceConfig",
                                JSONObject().put("voiceName", voiceName)
                            )
                        )
                    )
            )

        var lastError: Exception? = null
        for (model in ttsModelCandidates.distinct()) {
            val result = executePostGenerate(apiKey, model, payload, TTS_READ_TIMEOUT_MS)
            when (result) {
                is PostOutcome.Success -> {
                    val audio = extractInlineAudio(result.body)
                    if (audio != null) return@withContext audio
                    lastError = IllegalStateException(
                        when (appLanguage) {
                            AppLanguage.ARABIC -> "لم يُرجع مفتاح Gemini صوتاً لهذه الجملة. يمكنك استخدام صوت الجهاز."
                            AppLanguage.FRENCH -> "Votre clé Gemini n'a pas renvoyé d'audio. Utilisez la voix de l'appareil."
                            AppLanguage.ENGLISH -> "Your Gemini key did not return audio. You can use the device voice instead."
                        }
                    )
                }

                is PostOutcome.HttpError -> {
                    if (result.code in listOf(400, 401, 403)) {
                        lastError = buildHttpException(result.code, result.body, appLanguage)
                        if (result.code in listOf(401, 403)) throw lastError
                    } else if (result.code in listOf(404, 429, 503, 504)) {
                        lastError = buildHttpException(result.code, result.body, appLanguage)
                        continue
                    } else {
                        throw buildHttpException(result.code, result.body, appLanguage)
                    }
                }

                is PostOutcome.NetworkError -> {
                    throw Exception(mapNetworkError(result.error, appLanguage))
                }
            }
        }
        throw lastError ?: IllegalStateException(
            when (appLanguage) {
                AppLanguage.ARABIC -> "خدمة الصوت غير متاحة لمفتاحك حالياً. استخدم صوت الجهاز."
                AppLanguage.FRENCH -> "La voix IA n'est pas disponible avec votre clé. Utilisez la voix de l'appareil."
                AppLanguage.ENGLISH -> "AI voice is unavailable for your key right now. Use the device voice instead."
            }
        )
    }

    private suspend fun generateWithModelFallback(
        apiKey: String,
        preferredModel: String?,
        payload: JSONObject,
        appLanguage: AppLanguage,
        onModelSelected: (String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val candidates = buildList {
            if (!preferredModel.isNullOrBlank()) add(preferredModel.trim())
            addAll(defaultModelCandidates)
        }.distinct()

        var lastError: Exception? = null
        for (model in candidates) {
            val tunedPayload = withLowThinkingConfig(payload, model)
            var outcome = executePostGenerate(apiKey, model, tunedPayload, READ_TIMEOUT_MS)

            // Compatibility retry: if a model rejects thinkingConfig with HTTP 400, retry once without it.
            if (outcome is PostOutcome.HttpError &&
                outcome.code == 400 &&
                tunedPayload !== payload &&
                "thinking" in outcome.body.lowercase()
            ) {
                outcome = executePostGenerate(apiKey, model, payload, READ_TIMEOUT_MS)
            }

            when (outcome) {
                is PostOutcome.Success -> {
                    recordUsage(outcome.body)
                    val extracted = extractText(outcome.body)
                    if (extracted.isNotBlank()) {
                        if (model != preferredModel) onModelSelected(model)
                        return@withContext extracted
                    }
                    lastError = IllegalStateException("Gemini returned an empty response.")
                }

                is PostOutcome.HttpError -> {
                    val err = buildHttpException(outcome.code, outcome.body, appLanguage)
                    lastError = err
                    // Try the next model on 404 (not found on this key) or transient overload/quota errors.
                    if (outcome.code in listOf(404, 429, 503, 504)) {
                        continue
                    }
                    throw err
                }

                is PostOutcome.NetworkError -> {
                    throw Exception(mapNetworkError(outcome.error, appLanguage))
                }
            }
        }
        throw lastError ?: IllegalStateException(
            when (appLanguage) {
                AppLanguage.ARABIC -> "تعذر الاتصال بنموذج Gemini باستخدام مفتاحك."
                AppLanguage.FRENCH -> "Impossible d'atteindre un modèle Gemini avec votre clé."
                AppLanguage.ENGLISH -> "Could not reach a compatible Gemini model with your key."
            }
        )
    }

    private fun executePostGenerate(
        apiKey: String,
        modelName: String,
        payload: JSONObject,
        readTimeoutMs: Int
    ): PostOutcome {
        val normalizedModel = modelName.removePrefix("models/")
        val url = URL("$BASE_URL/models/$normalizedModel:generateContent")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = readTimeoutMs
            setRequestProperty("x-goog-api-key", apiKey.trim())
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            conn.outputStream.use { out ->
                out.write(payload.toString().toByteArray(Charsets.UTF_8))
                out.flush()
            }
            val code = conn.responseCode
            val body = readBody(conn, code)
            if (code in 200..299) {
                PostOutcome.Success(body)
            } else {
                PostOutcome.HttpError(code, body)
            }
        } catch (e: IOException) {
            PostOutcome.NetworkError(e)
        } finally {
            conn.disconnect()
        }
    }

    private fun pickBestModel(modelsListJson: String): String? {
        val root = runCatching { JSONObject(modelsListJson) }.getOrNull() ?: return null
        val models = root.optJSONArray("models") ?: return null
        val valid = mutableListOf<String>()
        for (i in 0 until models.length()) {
            val obj = models.optJSONObject(i) ?: continue
            val methods = obj.optJSONArray("supportedGenerationMethods") ?: continue
            var supportsGenerate = false
            for (j in 0 until methods.length()) {
                if (methods.optString(j) == "generateContent") {
                    supportsGenerate = true
                    break
                }
            }
            if (!supportsGenerate) continue
            val name = obj.optString("name").removePrefix("models/").trim()
            if (name.isBlank() || !name.startsWith("gemini-")) continue
            val lower = name.lowercase()
            if ("embedding" in lower || "tts" in lower || "image" in lower ||
                "audio" in lower || "robotics" in lower || "computer-use" in lower
            ) {
                continue
            }
            valid.add(name)
        }
        if (valid.isEmpty()) return null

        val preferredOrder = listOf(
            "gemini-3.5-flash-lite",
            "gemini-3.1-flash-lite",
            "gemini-flash-latest",
            "gemini-3.8-flash",
            "gemini-4-hydrogen"
        )
        preferredOrder.firstOrNull { it in valid }?.let { return it }
        valid.firstOrNull { "flash-lite" in it && "preview" !in it && "2.5" !in it && "2.0" !in it && "1.5" !in it }?.let { return it }
        valid.firstOrNull { "flash" in it && "preview" !in it && "2.5" !in it && "2.0" !in it && "1.5" !in it }?.let { return it }
        valid.firstOrNull { "flash" in it }?.let { return it }
        return valid.first()
    }

    /**
     * Attaches the lowest valid thinking level per model so personal keys don't burn
     * thousands of hidden thought tokens on straightforward German tutoring requests.
     */
    private fun withLowThinkingConfig(basePayload: JSONObject, modelName: String): JSONObject {
        val lower = modelName.lowercase()
        val thinkingLevel = when {
            "flash-lite" in lower -> "MINIMAL"
            "hydrogen" in lower || "3.8-flash" in lower || "3.5-flash" in lower || "3-flash" in lower -> "LOW"
            else -> return basePayload
        }
        val copy = JSONObject(basePayload.toString())
        val genCfg = copy.optJSONObject("generationConfig") ?: JSONObject().also { copy.put("generationConfig", it) }
        genCfg.put("thinkingConfig", JSONObject().put("thinkingLevel", thinkingLevel))
        return copy
    }

    private fun recordUsage(responseJson: String) {
        val tracker = tokenTracker ?: return
        val usage = runCatching { JSONObject(responseJson).optJSONObject("usageMetadata") }.getOrNull() ?: return
        val prompt = usage.optInt("promptTokenCount", 0)
        val output = usage.optInt("candidatesTokenCount", 0)
        val total = usage.optInt("totalTokenCount", prompt + output)
        if (total > 0 || prompt > 0 || output > 0) {
            tracker.recordTokens(prompt, output, total)
        }
    }

    private fun extractText(responseJson: String): String {
        val root = JSONObject(responseJson)
        val candidates = root.optJSONArray("candidates") ?: return ""
        if (candidates.length() == 0) return ""
        val parts = candidates.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            val part = parts.optJSONObject(i) ?: continue
            if (part.optBoolean("thought", false)) continue
            val txt = part.optString("text", "")
            if (txt.isNotEmpty()) sb.append(txt)
        }
        return sb.toString()
    }

    private fun extractInlineAudio(responseJson: String): AiAudioResult? {
        val root = JSONObject(responseJson)
        val candidates = root.optJSONArray("candidates") ?: return null
        if (candidates.length() == 0) return null
        val parts = candidates.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts") ?: return null
        for (i in 0 until parts.length()) {
            val part = parts.optJSONObject(i) ?: continue
            val inline = part.optJSONObject("inlineData") ?: part.optJSONObject("inline_data") ?: continue
            val dataB64 = inline.optString("data", "")
            if (dataB64.isBlank()) continue
            val mime = inline.optString("mimeType").ifBlank { inline.optString("mime_type", "audio/L16;rate=24000") }
            val bytes = Base64.decode(dataB64, Base64.DEFAULT)
            return AiAudioResult(bytes = bytes, mimeType = mime)
        }
        return null
    }

    private fun readBody(conn: HttpURLConnection, code: Int): String {
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        return stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
    }

    private fun buildHttpException(
        code: Int,
        body: String,
        appLanguage: AppLanguage
    ): Exception {
        val apiMessage = runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
        }.getOrDefault("")
        val message = when (code) {
            400, 401 -> when (appLanguage) {
                AppLanguage.ARABIC -> "مفتاح Gemini الشخصي غير صالح أو غير مقبول (HTTP $code). تأكد منه في إعدادات المفتاح."
                AppLanguage.FRENCH -> "Votre clé Gemini est invalide ou refusée (HTTP $code). Vérifiez-la dans les réglages."
                AppLanguage.ENGLISH -> "Your personal Gemini key is invalid or rejected (HTTP $code). Please check it in Key Settings."
            }
            403 -> when (appLanguage) {
                AppLanguage.ARABIC -> "تم رفض المفتاح (HTTP 403). تأكد من صلاحيات المفتاح في Google AI Studio."
                AppLanguage.FRENCH -> "Accès refusé pour votre clé (HTTP 403). Vérifiez les restrictions dans Google AI Studio."
                AppLanguage.ENGLISH -> "Access denied for your key (HTTP 403). Check key restrictions in Google AI Studio."
            }
            404 -> when (appLanguage) {
                AppLanguage.ARABIC -> "النموذج غير متاح لمفتاحك حالياً (HTTP 404)."
                AppLanguage.FRENCH -> "Modèle Gemini introuvable pour votre clé (HTTP 404)."
                AppLanguage.ENGLISH -> "Gemini model not found for your key (HTTP 404)."
            }
            429 -> when (appLanguage) {
                AppLanguage.ARABIC -> "تم تجاوز حصة مفتاح Gemini الشخصي. انتظر دقيقة وحاول مجدداً."
                AppLanguage.FRENCH -> "Quota de votre clé Gemini dépassé. Patientez une minute et réessayez."
                AppLanguage.ENGLISH -> "Your personal Gemini key quota or rate limit was reached. Wait a minute and retry."
            }
            else -> apiMessage.ifBlank {
                when (appLanguage) {
                    AppLanguage.ARABIC -> "حدث خطأ من Gemini (HTTP $code)."
                    AppLanguage.FRENCH -> "Erreur Gemini (HTTP $code)."
                    AppLanguage.ENGLISH -> "Gemini API error (HTTP $code)."
                }
            }
        }
        return Exception(message)
    }

    private fun mapNetworkError(e: IOException, appLanguage: AppLanguage): String {
        return when (e) {
            is SocketTimeoutException -> when (appLanguage) {
                AppLanguage.ARABIC -> "انتهت مهلة الاتصال بـ Gemini. حاول مرة أخرى."
                AppLanguage.FRENCH -> "La requête vers Gemini a expiré. Réessayez."
                AppLanguage.ENGLISH -> "The request to Gemini timed out. Please try again."
            }
            is UnknownHostException, is ConnectException -> when (appLanguage) {
                AppLanguage.ARABIC -> "لا يوجد اتصال بالإنترنت. اتصل بالإنترنت لاستخدام مفتاحك."
                AppLanguage.FRENCH -> "Pas de connexion Internet. Connectez-vous pour utiliser votre clé."
                AppLanguage.ENGLISH -> "No internet connection. Please connect to use your personal Gemini key."
            }
            else -> when (appLanguage) {
                AppLanguage.ARABIC -> "تعذر الاتصال بـ Gemini. تحقق من الإنترنت وحاول مجدداً."
                AppLanguage.FRENCH -> "Impossible de joindre Gemini. Vérifiez votre connexion."
                AppLanguage.ENGLISH -> "Could not reach Gemini. Check your connection and try again."
            }
        }
    }

    private sealed interface PostOutcome {
        data class Success(val body: String) : PostOutcome
        data class HttpError(val code: Int, val body: String) : PostOutcome
        data class NetworkError(val error: IOException) : PostOutcome
    }

    companion object {
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val VALIDATE_READ_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 50_000
        private const val TTS_READ_TIMEOUT_MS = 30_000

        fun textContent(role: String?, text: String): JSONObject = JSONObject().apply {
            if (!role.isNullOrBlank()) put("role", role)
            put("parts", JSONArray().put(JSONObject().put("text", text)))
        }

        fun stripJsonFences(raw: String): String {
            val trimmed = raw.trim()
            if (!trimmed.startsWith("```")) return trimmed
            val firstNewline = trimmed.indexOf('\n')
            val withoutStart = if (firstNewline >= 0) trimmed.substring(firstNewline + 1) else trimmed.removePrefix("```")
            return withoutStart.trimEnd().removeSuffix("```").trim()
        }
    }
}
