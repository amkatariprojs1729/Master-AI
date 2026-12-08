package com.example.data

import android.graphics.Bitmap
import android.util.Base64
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.ai.LiveGenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max

enum class ImageAspectChoice(
    val label: String,
    val sdkRatio: AspectRatio
) {
    SQUARE_1_1("1:1 Square", AspectRatio.SQUARE_1x1),
    LANDSCAPE_16_9("16:9 Wide", AspectRatio.LANDSCAPE_16x9),
    PORTRAIT_9_16("9:16 Tall", AspectRatio.PORTRAIT_9x16)
}

enum class LiveVoiceChoice(
    val voiceName: String,
    val subtitle: String
) {
    AOEDE("Aoede", "Warm & clear"),
    PUCK("Puck", "Upbeat & inquisitive"),
    CHARON("Charon", "Calm & methodical"),
    KORE("Kore", "Crisp & analytical")
}

enum class VideoAspectRatio(
    val wireValue: String,
    val label: String,
    val ratioFloat: Float
) {
    LANDSCAPE_16_9("16:9", "Landscape (16:9)", 16f / 9f),
    PORTRAIT_9_16("9:16", "Portrait (9:16)", 9f / 16f)
}

data class GeneratedVideoResult(
    val file: File,
    val interactionId: String,
    val aspectRatio: VideoAspectRatio,
    val summaryText: String
)

class MultimodalStudioEngine {

    companion object {
        const val MODEL_IMAGE = "gemini-nano-banana-2.1"
        const val MODEL_LIVE_VOICE = "gemini-3.8-live"
        const val MODEL_VIDEO_OMNI = "gemini-omni-1.2-flash"

        private const val INTERACTIONS_BASE_URL =
            "https://generativelanguage.googleapis.com/v1beta/interactions"
        private const val IMAGE_TIMEOUT_MS = 60_000L
        private const val VIDEO_POLL_MAX_ATTEMPTS = 45
        private const val VIDEO_POLL_DELAY_MS = 3_000L
        private const val MAX_INPUT_IMAGE_EDGE = 1280
    }

    private fun buildImageModel(aspectChoice: ImageAspectChoice) =
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL_IMAGE,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(aspectChoice.sdkRatio)
                    .build()
            }
        )

    suspend fun generateImage(
        prompt: String,
        aspectChoice: ImageAspectChoice
    ): Bitmap {
        val cleanPrompt = prompt.trim()
        require(cleanPrompt.isNotEmpty()) { "Please enter an image prompt." }
        val model = buildImageModel(aspectChoice)
        val response = withTimeout(IMAGE_TIMEOUT_MS) {
            model.generateContent(cleanPrompt)
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
        return imagePart?.image
            ?: error("No image was returned by $MODEL_IMAGE. Try refining your prompt.")
    }

    suspend fun editImage(
        inputBitmap: Bitmap,
        editInstruction: String,
        aspectChoice: ImageAspectChoice
    ): Bitmap {
        val cleanInstruction = editInstruction.trim()
        require(cleanInstruction.isNotEmpty()) { "Please enter editing instructions." }
        val prepared = withContext(Dispatchers.Default) {
            scaleDownBitmapIfNeeded(inputBitmap, MAX_INPUT_IMAGE_EDGE)
        }
        val model = buildImageModel(aspectChoice)
        val response = withTimeout(IMAGE_TIMEOUT_MS) {
            model.generateContent(
                content {
                    image(prepared)
                    text(cleanInstruction)
                }
            )
        }
        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()
        return imagePart?.image
            ?: error("No edited image was returned by $MODEL_IMAGE.")
    }

    @OptIn(PublicPreviewAPI::class)
    fun createLiveVoiceModel(
        voiceChoice: LiveVoiceChoice,
        studyContext: String
    ): LiveGenerativeModel {
        val contextSection = if (studyContext.isBlank()) {
            "Help the learner explore concepts through natural, encouraging spoken conversation."
        } else {
            "Active Study Context:\n$studyContext"
        }
        val systemText = """
            You are Master AI's Live Voice Tutor.
            Speak clearly, concisely, and naturally as a patient personal mentor.
            Ask check-in questions to test understanding instead of lecturing for long stretches.
            Keep answers focused for voice listening (2-4 crisp sentences per turn unless asked to go deeper).
            $contextSection
        """.trimIndent()

        return Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(
            modelName = MODEL_LIVE_VOICE,
            generationConfig = liveGenerationConfig {
                responseModality = ResponseModality.AUDIO
                speechConfig = SpeechConfig(Voice(voiceChoice.voiceName))
                inputAudioTranscription = AudioTranscriptionConfig()
                outputAudioTranscription = AudioTranscriptionConfig()
            },
            systemInstruction = content { text(systemText) }
        )
    }

    suspend fun generateVideoFromText(
        cacheDir: File,
        prompt: String,
        aspectRatio: VideoAspectRatio,
        onProgress: (String) -> Unit
    ): GeneratedVideoResult = withContext(Dispatchers.IO) {
        val cleanPrompt = prompt.trim()
        require(cleanPrompt.isNotEmpty()) { "Please enter a video prompt." }

        val apiKey = BuildConfig.GEMINI_API_KEY.trim()
        if (apiKey.isBlank() || apiKey.startsWith("YOUR_", ignoreCase = true)) {
            error(
                "GEMINI_API_KEY is not configured. Open the Secrets panel in AI Studio and set GEMINI_API_KEY to enable $MODEL_VIDEO_OMNI via the Interactions API."
            )
        }

        onProgress("Submitting $MODEL_VIDEO_OMNI request (${aspectRatio.wireValue})...")
        val initialJson = createVideoInteraction(
            apiKey = apiKey,
            prompt = cleanPrompt,
            aspectRatio = aspectRatio
        )

        val interactionId = initialJson.optString("id").trim()
        var currentJson = initialJson
        var status = currentJson.optString("status").lowercase()

        var attempt = 0
        while (
            interactionId.isNotEmpty() &&
            status !in setOf("completed", "failed", "cancelled", "canceled", "incomplete") &&
            extractVideoPayload(currentJson) == null &&
            attempt < VIDEO_POLL_MAX_ATTEMPTS
        ) {
            attempt++
            onProgress("Rendering ${aspectRatio.wireValue} video via Interactions API (step $attempt)...")
            delay(VIDEO_POLL_DELAY_MS)
            currentJson = getInteraction(apiKey = apiKey, interactionId = interactionId)
            status = currentJson.optString("status").lowercase()
        }

        if (status in setOf("failed", "cancelled", "canceled", "incomplete")) {
            val errorMsg = currentJson.optJSONObject("error")?.optString("message")
                ?.ifBlank { null }
                ?: currentJson.optString("error").ifBlank { null }
                ?: "Interactions API returned status '$status'."
            error(errorMsg)
        }

        val payload = extractVideoPayload(currentJson)
            ?: error(
                if (status == "completed") {
                    "Interaction completed without a downloadable video payload."
                } else {
                    "Video generation timed out while waiting for $MODEL_VIDEO_OMNI."
                }
            )

        onProgress("Saving generated ${aspectRatio.wireValue} video...")
        val videoDir = File(cacheDir, "generated_videos").apply { mkdirs() }
        val outputFile = File(videoDir, "omni_${System.currentTimeMillis()}.mp4")

        when {
            !payload.base64Data.isNullOrBlank() -> {
                val bytes = Base64.decode(payload.base64Data, Base64.DEFAULT)
                outputFile.writeBytes(bytes)
            }
            !payload.uri.isNullOrBlank() -> {
                downloadVideoFromUri(apiKey = apiKey, uri = payload.uri, targetFile = outputFile)
            }
            else -> error("Empty video payload returned by Interactions API.")
        }

        if (!outputFile.exists() || outputFile.length() == 0L) {
            error("Downloaded video file was empty.")
        }

        GeneratedVideoResult(
            file = outputFile,
            interactionId = interactionId.ifBlank { "inline" },
            aspectRatio = aspectRatio,
            summaryText = extractSummaryText(currentJson)
        )
    }

    private fun createVideoInteraction(
        apiKey: String,
        prompt: String,
        aspectRatio: VideoAspectRatio
    ): JSONObject {
        val directedPrompt = "$prompt [Aspect ratio: ${aspectRatio.wireValue}]"
        val primaryBody = JSONObject().apply {
            put("model", MODEL_VIDEO_OMNI)
            put("input", directedPrompt)
            put("background", true)
            put(
                "response_format",
                JSONObject().apply {
                    put("type", "video")
                    put("aspect_ratio", aspectRatio.wireValue)
                }
            )
        }

        return try {
            postJson(INTERACTIONS_BASE_URL, apiKey, primaryBody)
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpApiException) {
            // Some v1beta interactions deployments expect generation_config instead of response_format
            if (e.code == 400 && (e.body.contains("response_format", ignoreCase = true) ||
                    e.body.contains("Unknown", ignoreCase = true))
            ) {
                val fallbackBody = JSONObject().apply {
                    put("model", MODEL_VIDEO_OMNI)
                    put(
                        "input",
                        JSONArray().put(
                            JSONObject().apply {
                                put("type", "text")
                                put("text", directedPrompt)
                            }
                        )
                    )
                    put("background", true)
                    put(
                        "generation_config",
                        JSONObject().apply {
                            put("aspect_ratio", aspectRatio.wireValue)
                        }
                    )
                }
                postJson(INTERACTIONS_BASE_URL, apiKey, fallbackBody)
            } else {
                throw IllegalStateException(formatHttpError(e.code, e.body), e)
            }
        }
    }

    private fun getInteraction(apiKey: String, interactionId: String): JSONObject {
        val url = "$INTERACTIONS_BASE_URL/$interactionId"
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 20_000
            readTimeout = 30_000
            setRequestProperty("x-goog-api-key", apiKey)
            setRequestProperty("Accept", "application/json")
        }
        return readJsonResponse(conn)
    }

    private fun postJson(url: String, apiKey: String, payload: JSONObject): JSONObject {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 20_000
            readTimeout = 60_000
            setRequestProperty("x-goog-api-key", apiKey)
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
        }
        conn.outputStream.use { os ->
            os.write(payload.toString().toByteArray(Charsets.UTF_8))
        }
        return readJsonResponse(conn)
    }

    private fun readJsonResponse(conn: HttpURLConnection): JSONObject {
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.use { input ->
            BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
        }.orEmpty()
        conn.disconnect()
        if (code !in 200..299) {
            throw HttpApiException(code, text)
        }
        return JSONObject(text.ifBlank { "{}" })
    }

    private fun downloadVideoFromUri(apiKey: String, uri: String, targetFile: File) {
        val resolvedUrl = if (uri.startsWith("http", ignoreCase = true)) {
            uri
        } else {
            "https://generativelanguage.googleapis.com/v1beta/${uri.trimStart('/')}"
        }
        val conn = (URL(resolvedUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 25_000
            readTimeout = 90_000
            if (resolvedUrl.contains("generativelanguage.googleapis.com", ignoreCase = true)) {
                setRequestProperty("x-goog-api-key", apiKey)
            }
        }
        val code = conn.responseCode
        if (code !in 200..299) {
            val err = conn.errorStream?.bufferedReader()?.readText().orEmpty()
            conn.disconnect()
            error(formatHttpError(code, err))
        }
        conn.inputStream.use { input ->
            targetFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        conn.disconnect()
    }

    private data class VideoPayload(
        val base64Data: String? = null,
        val uri: String? = null
    )

    private fun extractVideoPayload(root: JSONObject): VideoPayload? {
        root.optJSONObject("output_video")?.let { ov ->
            val data = ov.optString("data").ifBlank { null }
            val uri = ov.optString("uri").ifBlank { ov.optString("url").ifBlank { null } }
            if (data != null || uri != null) return VideoPayload(base64Data = data, uri = uri)
        }

        val arrays = listOfNotNull(
            root.optJSONArray("outputs"),
            root.optJSONArray("steps")
        )
        for (arr in arrays) {
            findVideoInArray(arr)?.let { return it }
        }
        return null
    }

    private fun findVideoInArray(array: JSONArray): VideoPayload? {
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val type = item.optString("type").lowercase()
            val mime = item.optString("mime_type").ifBlank { item.optString("mimeType") }.lowercase()
            if (type == "video" || mime.startsWith("video/")) {
                val data = item.optString("data").ifBlank { null }
                val uri = item.optString("uri").ifBlank { item.optString("url").ifBlank { null } }
                if (data != null || uri != null) return VideoPayload(base64Data = data, uri = uri)
            }
            item.optJSONArray("content")?.let { nested ->
                findVideoInArray(nested)?.let { return it }
            }
            item.optJSONArray("parts")?.let { nested ->
                findVideoInArray(nested)?.let { return it }
            }
            item.optJSONObject("video")?.let { nestedVideo ->
                val data = nestedVideo.optString("data").ifBlank { null }
                val uri = nestedVideo.optString("uri").ifBlank { nestedVideo.optString("url").ifBlank { null } }
                if (data != null || uri != null) return VideoPayload(base64Data = data, uri = uri)
            }
        }
        return null
    }

    private fun extractSummaryText(root: JSONObject): String {
        val outputText = root.optString("output_text").trim()
        if (outputText.isNotEmpty()) return outputText
        val outputs = root.optJSONArray("outputs") ?: root.optJSONArray("steps") ?: return ""
        for (i in 0 until outputs.length()) {
            val item = outputs.optJSONObject(i) ?: continue
            if (item.optString("type").equals("text", ignoreCase = true)) {
                val text = item.optString("text").trim()
                if (text.isNotEmpty()) return text
            }
            val nested = item.optJSONArray("content")
            if (nested != null) {
                for (j in 0 until nested.length()) {
                    val part = nested.optJSONObject(j) ?: continue
                    if (part.optString("type").equals("text", ignoreCase = true)) {
                        val text = part.optString("text").trim()
                        if (text.isNotEmpty()) return text
                    }
                }
            }
        }
        return ""
    }

    private fun formatHttpError(code: Int, rawBody: String): String {
        val parsedMsg = runCatching {
            JSONObject(rawBody).optJSONObject("error")?.optString("message")
        }.getOrNull()?.takeIf { !it.isNullOrBlank() }
        return if (!parsedMsg.isNullOrBlank()) {
            "Interactions API ($code): $parsedMsg"
        } else {
            "Interactions API request failed (HTTP $code)."
        }
    }

    private fun scaleDownBitmapIfNeeded(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxEdge || longest <= 0) return bitmap
        val ratio = maxEdge.toFloat() / longest.toFloat()
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private class HttpApiException(val code: Int, val body: String) : Exception("HTTP $code")
}
