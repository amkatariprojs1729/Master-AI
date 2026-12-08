package com.example.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

private val Context.aiProviderDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "master_ai_provider_factory"
)

enum class AiProviderType(
    val id: String,
    val label: String,
    val badge: String,
    val summary: String
) {
    GEMINI_FIREBASE(
        id = "gemini_firebase",
        label = "Gemini (Firebase AI)",
        badge = "Default • Keyless",
        summary = "Uses Firebase AI Logic (gemini-4-hydrogen + gemini-3.5-flash-lite failover) via App Check."
    ),
    OPENAI(
        id = "openai",
        label = "OpenAI API",
        badge = "BYO Key",
        summary = "Routes text, JSON roadmaps, and quizzes through OpenAI Chat Completions using your device-local key."
    ),
    FASTAPI_BACKEND(
        id = "fastapi_backend",
        label = "FastAPI Server",
        badge = "Self-Hosted",
        summary = "Connects to your Python FastAPI Master AI backend (e.g., localhost:8001 or 10.0.2.2:8001)."
    );

    companion object {
        fun fromId(raw: String?): AiProviderType =
            entries.firstOrNull { it.id == raw } ?: GEMINI_FIREBASE
    }
}

data class AiProviderConfig(
    val providerType: AiProviderType = AiProviderType.GEMINI_FIREBASE,
    val fastApiBaseUrl: String = AiProviderFactory.DEFAULT_FASTAPI_URL,
    val openAiApiKey: String = "",
    val openAiModel: String = "gpt-4o-mini",
    val fallbackToGeminiOnError: Boolean = false
)

sealed interface ProviderTestResult {
    data object Idle : ProviderTestResult
    data object Testing : ProviderTestResult
    data class Success(val message: String, val latencyMs: Long) : ProviderTestResult
    data class Error(val message: String) : ProviderTestResult
}

object AiProviderConfigStore {
    private val KEY_PROVIDER_TYPE = stringPreferencesKey("provider_type")
    private val KEY_FASTAPI_URL = stringPreferencesKey("fastapi_base_url")
    private val KEY_OPENAI_KEY = stringPreferencesKey("openai_api_key")
    private val KEY_OPENAI_MODEL = stringPreferencesKey("openai_model")
    private val KEY_FALLBACK_GEMINI = booleanPreferencesKey("fallback_to_gemini")

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var appContext: Context? = null

    private val _configFlow = MutableStateFlow(AiProviderConfig())
    val configFlow: StateFlow<AiProviderConfig> = _configFlow.asStateFlow()

    val currentConfig: AiProviderConfig
        get() = _configFlow.value

    fun init(context: Context) {
        if (appContext != null) return
        val appCtx = context.applicationContext
        appContext = appCtx
        scope.launch {
            appCtx.aiProviderDataStore.data.collect { prefs ->
                _configFlow.value = AiProviderConfig(
                    providerType = AiProviderType.fromId(prefs[KEY_PROVIDER_TYPE]),
                    fastApiBaseUrl = prefs[KEY_FASTAPI_URL]
                        ?.takeIf { it.isNotBlank() }
                        ?: AiProviderFactory.DEFAULT_FASTAPI_URL,
                    openAiApiKey = prefs[KEY_OPENAI_KEY].orEmpty(),
                    openAiModel = prefs[KEY_OPENAI_MODEL]
                        ?.takeIf { it.isNotBlank() }
                        ?: "gpt-4o-mini",
                    fallbackToGeminiOnError = prefs[KEY_FALLBACK_GEMINI] ?: false
                )
            }
        }
    }

    fun updateConfig(transform: (AiProviderConfig) -> AiProviderConfig) {
        val updated = transform(_configFlow.value)
        _configFlow.value = updated
        val ctx = appContext ?: return
        scope.launch {
            ctx.aiProviderDataStore.edit { prefs ->
                prefs[KEY_PROVIDER_TYPE] = updated.providerType.id
                prefs[KEY_FASTAPI_URL] = updated.fastApiBaseUrl
                prefs[KEY_OPENAI_KEY] = updated.openAiApiKey
                prefs[KEY_OPENAI_MODEL] = updated.openAiModel
                prefs[KEY_FALLBACK_GEMINI] = updated.fallbackToGeminiOnError
            }
        }
    }

    fun clearOpenAiKey() {
        updateConfig { it.copy(openAiApiKey = "") }
    }
}

object AiProviderFactory {
    private const val TAG = "AiProviderFactory"
    const val DEFAULT_FASTAPI_URL = "http://10.0.2.2:8001"
    const val LOCALHOST_FASTAPI_URL = "http://localhost:8001"
    private const val OPENAI_CHAT_URL = "https://api.openai.com/v1/chat/completions"
    private const val OPENAI_MODELS_URL = "https://api.openai.com/v1/models"

    val supportedOpenAiModels = listOf("gpt-4o-mini", "gpt-4o", "o4-mini")

    fun sanitizeFastApiBaseUrl(raw: String): Result<String> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("FastAPI server URL cannot be empty."))
        }
        if (trimmed.any { it.isWhitespace() }) {
            return Result.failure(IllegalArgumentException("Server URL must not contain spaces."))
        }
        val uri = runCatching { URI(trimmed) }.getOrElse {
            return Result.failure(IllegalArgumentException("Invalid URL syntax."))
        }
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme != "http" && scheme != "https") {
            return Result.failure(IllegalArgumentException("Only http:// or https:// URLs are supported."))
        }
        if (!uri.userInfo.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("Do not embed credentials in the server URL."))
        }
        val host = uri.host?.trim().orEmpty()
        if (host.isEmpty()) {
            return Result.failure(IllegalArgumentException("Server URL must include a valid host (e.g. 10.0.2.2:8001)."))
        }
        val normalized = trimmed.trimEnd('/')
        return Result.success(normalized)
    }

    suspend fun checkFastApiHealth(rawUrl: String): ProviderTestResult = withContext(Dispatchers.IO) {
        val cleanUrl = sanitizeFastApiBaseUrl(rawUrl).getOrElse {
            return@withContext ProviderTestResult.Error(it.message ?: "Invalid server URL.")
        }
        val start = System.currentTimeMillis()
        try {
            val (code, body) = executeGet("$cleanUrl/health", bearerToken = null)
            val finalPair = if (code == 404) {
                executeGet(cleanUrl, bearerToken = null)
            } else {
                code to body
            }
            val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            if (finalPair.first in 200..299) {
                val preview = finalPair.second.trim().take(120).ifEmpty { "HTTP ${finalPair.first} OK" }
                ProviderTestResult.Success("FastAPI reachable ($preview)", elapsed)
            } else {
                ProviderTestResult.Error("Server returned HTTP ${finalPair.first}.")
            }
        } catch (e: Exception) {
            Log.w(TAG, "FastAPI health check failed", e)
            ProviderTestResult.Error(
                e.localizedMessage ?: "Unable to reach $cleanUrl. Ensure FastAPI is running on port 8001."
            )
        }
    }

    suspend fun testOpenAiConnection(rawKey: String, model: String): ProviderTestResult = withContext(Dispatchers.IO) {
        val key = rawKey.trim()
        if (key.isEmpty()) {
            return@withContext ProviderTestResult.Error("Enter an OpenAI API key first.")
        }
        val start = System.currentTimeMillis()
        try {
            val safeModel = model.trim().ifBlank { "gpt-4o-mini" }
            val (code, body) = executeGet("$OPENAI_MODELS_URL/$safeModel", bearerToken = key)
            val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            if (code in 200..299) {
                ProviderTestResult.Success("OpenAI verified ($safeModel ready)", elapsed)
            } else {
                ProviderTestResult.Error(extractApiErrorMessage(code, body, "OpenAI"))
            }
        } catch (e: Exception) {
            Log.w(TAG, "OpenAI connection check failed", e)
            ProviderTestResult.Error(e.localizedMessage ?: "Failed to connect to OpenAI API.")
        }
    }

    suspend fun generateJsonViaOpenAi(
        apiKey: String,
        model: String,
        prompt: String,
        schemaHint: String,
        maxTokens: Int
    ): String = withContext(Dispatchers.IO) {
        val key = apiKey.trim()
        require(key.isNotEmpty()) {
            "OpenAI API key is not configured. Open Profile -> AI Provider Factory to enter your key or switch to Gemini."
        }
        val safeModel = model.trim().ifBlank { "gpt-4o-mini" }
        val systemMsg = """
            You are Master AI's Universal Mastery Engine.
            Return ONLY raw, valid JSON (no markdown code fences, no extra prose) matching this exact structure:
            $schemaHint
        """.trimIndent()

        val payload = JSONObject().apply {
            put("model", safeModel)
            put("messages", JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", systemMsg))
                put(JSONObject().put("role", "user").put("content", prompt))
            })
            put("response_format", JSONObject().put("type", "json_object"))
            if (safeModel.startsWith("o", ignoreCase = true)) {
                put("max_completion_tokens", maxTokens)
            } else {
                put("max_tokens", maxTokens)
            }
        }

        val (code, body) = executePostJson(OPENAI_CHAT_URL, payload, bearerToken = key)
        if (code !in 200..299) {
            error(extractApiErrorMessage(code, body, "OpenAI"))
        }
        extractOpenAiMessageContent(body)
            ?: error("OpenAI returned an empty completion.")
    }

    fun streamChatViaOpenAi(
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<Pair<String, String>>,
        userMessage: String
    ): Flow<String> = flow {
        val key = apiKey.trim()
        require(key.isNotEmpty()) {
            "OpenAI API key is not configured. Open Profile -> AI Provider Factory to enter your key or switch to Gemini."
        }
        val safeModel = model.trim().ifBlank { "gpt-4o-mini" }
        val messages = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            history.forEach { (role, content) ->
                val openAiRole = if (role == "USER") "user" else "assistant"
                put(JSONObject().put("role", openAiRole).put("content", content))
            }
            put(JSONObject().put("role", "user").put("content", userMessage))
        }
        val payload = JSONObject().apply {
            put("model", safeModel)
            put("messages", messages)
            put("stream", true)
        }

        val conn = (URL(OPENAI_CHAT_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 45_000
            setRequestProperty("Authorization", "Bearer $key")
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "text/event-stream")
        }
        try {
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (code !in 200..299) {
                val errBody = conn.errorStream?.bufferedReader()?.readText().orEmpty()
                error(extractApiErrorMessage(code, errBody, "OpenAI"))
            }
            val acc = StringBuilder()
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val line = reader.readLine() ?: break
                    val delta = parseSseDeltaLine(line) ?: continue
                    if (delta == "[DONE]") break
                    if (delta.isNotEmpty()) {
                        acc.append(delta)
                        emit(acc.toString())
                    }
                }
            }
            if (acc.isBlank()) error("OpenAI stream returned an empty response.")
        } finally {
            conn.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    suspend fun generateJsonViaFastApi(
        rawBaseUrl: String,
        taskName: String,
        prompt: String,
        schemaHint: String
    ): String = withContext(Dispatchers.IO) {
        val baseUrl = sanitizeFastApiBaseUrl(rawBaseUrl).getOrThrow()
        val masterPayload = JSONObject().apply {
            put("task", taskName)
            put("prompt", prompt)
            put("response_format", "json")
            put("schema_hint", schemaHint)
        }

        val candidateEndpoints = listOf(
            "$baseUrl/api/v1/master-ai/generate" to masterPayload,
            "$baseUrl/api/generate" to masterPayload,
            "$baseUrl/v1/chat/completions" to JSONObject().apply {
                put("model", "master-ai")
                put("messages", JSONArray().apply {
                    put(
                        JSONObject().put("role", "system")
                            .put("content", "Return ONLY valid JSON matching:\n$schemaHint")
                    )
                    put(JSONObject().put("role", "user").put("content", prompt))
                })
                put("response_format", JSONObject().put("type", "json_object"))
            }
        )

        var lastCode = 0
        var lastBody = ""
        for ((url, payload) in candidateEndpoints) {
            val (code, body) = executePostJson(url, payload, bearerToken = null)
            lastCode = code
            lastBody = body
            if (code == 404 || code == 405) continue
            if (code !in 200..299) {
                error(extractApiErrorMessage(code, body, "FastAPI"))
            }
            return@withContext unwrapFastApiJsonResponse(body)
        }
        error(extractApiErrorMessage(lastCode, lastBody, "FastAPI"))
    }

    fun streamChatViaFastApi(
        rawBaseUrl: String,
        systemPrompt: String,
        history: List<Pair<String, String>>,
        userMessage: String
    ): Flow<String> = flow {
        val baseUrl = sanitizeFastApiBaseUrl(rawBaseUrl).getOrThrow()
        val historyArr = JSONArray().apply {
            history.forEach { (role, content) ->
                put(
                    JSONObject()
                        .put("role", if (role == "USER") "user" else "assistant")
                        .put("content", content)
                )
            }
        }
        val teachingPayload = JSONObject().apply {
            put("system_instruction", systemPrompt)
            put("history", historyArr)
            put("message", userMessage)
        }
        val openAiCompatPayload = JSONObject().apply {
            put("model", "master-ai")
            put("messages", JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", systemPrompt))
                for (i in 0 until historyArr.length()) {
                    put(historyArr.getJSONObject(i))
                }
                put(JSONObject().put("role", "user").put("content", userMessage))
            })
        }

        val candidates = listOf(
            "$baseUrl/api/v1/teaching/chat" to teachingPayload,
            "$baseUrl/api/teaching/chat" to teachingPayload,
            "$baseUrl/v1/chat/completions" to openAiCompatPayload
        )

        var lastCode = 0
        var lastBody = ""
        for ((url, payload) in candidates) {
            val (code, body) = executePostJson(url, payload, bearerToken = null)
            lastCode = code
            lastBody = body
            if (code == 404 || code == 405) continue
            if (code !in 200..299) {
                error(extractApiErrorMessage(code, body, "FastAPI"))
            }
            val text = unwrapFastApiTextResponse(body)
            emit(text)
            return@flow
        }
        error(extractApiErrorMessage(lastCode, lastBody, "FastAPI"))
    }.flowOn(Dispatchers.IO)

    internal fun parseSseDeltaLine(line: String): String? {
        val trimmed = line.trim()
        if (!trimmed.startsWith("data:")) return null
        val payload = trimmed.removePrefix("data:").trim()
        if (payload == "[DONE]") return "[DONE]"
        return runCatching {
            val json = JSONObject(payload)
            val choices = json.optJSONArray("choices") ?: return@runCatching ""
            if (choices.length() == 0) return@runCatching ""
            val delta = choices.getJSONObject(0).optJSONObject("delta") ?: return@runCatching ""
            delta.optString("content", "")
        }.getOrNull()
    }

    internal fun unwrapFastApiJsonResponse(rawBody: String): String {
        val trimmed = rawBody.trim()
        val obj = runCatching { JSONObject(trimmed) }.getOrNull()
            ?: return trimmed
        extractOpenAiMessageContent(trimmed)?.let { return stripCodeFenceIfNeeded(it) }
        for (key in listOf("json_text", "data", "result", "output", "content", "text")) {
            obj.optJSONObject(key)?.let { nested ->
                return nested.toString()
            }
            val cleaned = stripCodeFenceIfNeeded(obj.optString(key))
            if (cleaned.startsWith("{") || cleaned.startsWith("[")) {
                return cleaned
            }
        }
        return stripCodeFenceIfNeeded(trimmed)
    }

    private fun unwrapFastApiTextResponse(rawBody: String): String {
        val trimmed = rawBody.trim()
        val obj = runCatching { JSONObject(trimmed) }.getOrNull()
            ?: return trimmed.ifBlank { error("FastAPI server returned an empty response.") }
        extractOpenAiMessageContent(trimmed)?.let { return it }
        for (key in listOf("reply", "response", "explanation", "content", "message", "text")) {
            val str = obj.optString(key).trim()
            if (str.isNotEmpty()) return str
        }
        return trimmed
    }

    private fun stripCodeFenceIfNeeded(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val firstNewline = trimmed.indexOf('\n')
        val lastFence = trimmed.lastIndexOf("```")
        return if (firstNewline > 0 && lastFence > firstNewline) {
            trimmed.substring(firstNewline + 1, lastFence).trim()
        } else trimmed
    }

    private fun extractOpenAiMessageContent(rawBody: String): String? {
        return runCatching {
            val json = JSONObject(rawBody)
            val choices = json.optJSONArray("choices") ?: return@runCatching null
            if (choices.length() == 0) return@runCatching null
            val msg = choices.getJSONObject(0).optJSONObject("message") ?: return@runCatching null
            msg.optString("content").trim().takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    private fun executeGet(url: String, bearerToken: String?): Pair<Int, String> {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
            if (!bearerToken.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $bearerToken")
            }
        }
        return readHttpResponse(conn)
    }

    private fun executePostJson(url: String, payload: JSONObject, bearerToken: String?): Pair<Int, String> {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 45_000
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            if (!bearerToken.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $bearerToken")
            }
        }
        conn.outputStream.use { os ->
            os.write(payload.toString().toByteArray(Charsets.UTF_8))
        }
        return readHttpResponse(conn)
    }

    private fun readHttpResponse(conn: HttpURLConnection): Pair<Int, String> {
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
            }.orEmpty()
            code to body
        } finally {
            conn.disconnect()
        }
    }

    private fun extractApiErrorMessage(code: Int, rawBody: String, providerLabel: String): String {
        val parsed = runCatching {
            val root = JSONObject(rawBody)
            root.optJSONObject("error")?.optString("message")
                ?.takeIf { it.isNotBlank() }
                ?: root.optString("detail").takeIf { it.isNotBlank() }
                ?: root.optString("message").takeIf { it.isNotBlank() }
        }.getOrNull()
        return if (!parsed.isNullOrBlank()) {
            "$providerLabel ($code): $parsed"
        } else {
            "$providerLabel request failed (HTTP $code)."
        }
    }
}
