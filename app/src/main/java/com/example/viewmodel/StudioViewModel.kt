package com.example.viewmodel

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ImageAspectChoice
import com.example.data.LiveVoiceChoice
import com.example.data.MultimodalStudioEngine
import com.example.data.VideoAspectRatio
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.liveAudioConversationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File

enum class StudioMode(val label: String) {
    IMAGE("Images"),
    VOICE("Live Voice"),
    VIDEO("Video")
}

enum class ImageActionMode(val label: String) {
    GENERATE("Create New"),
    EDIT("Edit Image")
}

sealed interface ImageStudioUiState {
    data object Idle : ImageStudioUiState
    data class Loading(val statusLabel: String) : ImageStudioUiState
    data class Success(
        val bitmap: Bitmap,
        val promptUsed: String,
        val wasEdited: Boolean
    ) : ImageStudioUiState
    data class Error(val message: String) : ImageStudioUiState
}

sealed interface LiveVoiceUiState {
    data object Idle : LiveVoiceUiState
    data object Connecting : LiveVoiceUiState
    data class Active(
        val voiceName: String,
        val contextLabel: String
    ) : LiveVoiceUiState
    data class Error(val message: String) : LiveVoiceUiState
}

data class VoiceTranscriptLine(
    val id: String,
    val fromUser: Boolean,
    val text: String
)

sealed interface VideoStudioUiState {
    data object Idle : VideoStudioUiState
    data class Generating(
        val statusMessage: String,
        val elapsedSeconds: Int
    ) : VideoStudioUiState
    data class Success(
        val videoFile: File,
        val promptUsed: String,
        val aspectRatio: VideoAspectRatio,
        val interactionId: String,
        val summaryText: String
    ) : VideoStudioUiState
    data class Error(val message: String) : VideoStudioUiState
}

class StudioViewModel(
    private val engine: MultimodalStudioEngine = MultimodalStudioEngine()
) : ViewModel() {

    companion object {
        private const val TAG = "StudioViewModel"
    }

    private val _activeMode = MutableStateFlow(StudioMode.IMAGE)
    val activeMode: StateFlow<StudioMode> = _activeMode.asStateFlow()

    private val _selectedJourneyId = MutableStateFlow<String?>(null)
    val selectedJourneyId: StateFlow<String?> = _selectedJourneyId.asStateFlow()

    private val _selectedTopicId = MutableStateFlow<String?>(null)
    val selectedTopicId: StateFlow<String?> = _selectedTopicId.asStateFlow()

    // Image Studio State
    private val _imageActionMode = MutableStateFlow(ImageActionMode.GENERATE)
    val imageActionMode: StateFlow<ImageActionMode> = _imageActionMode.asStateFlow()

    private val _imageAspectChoice = MutableStateFlow(ImageAspectChoice.SQUARE_1_1)
    val imageAspectChoice: StateFlow<ImageAspectChoice> = _imageAspectChoice.asStateFlow()

    private val _editSourceBitmap = MutableStateFlow<Bitmap?>(null)
    val editSourceBitmap: StateFlow<Bitmap?> = _editSourceBitmap.asStateFlow()

    private val _imageState = MutableStateFlow<ImageStudioUiState>(ImageStudioUiState.Idle)
    val imageState: StateFlow<ImageStudioUiState> = _imageState.asStateFlow()

    // Live Voice State
    private val _selectedVoice = MutableStateFlow(LiveVoiceChoice.AOEDE)
    val selectedVoice: StateFlow<LiveVoiceChoice> = _selectedVoice.asStateFlow()

    private val _voiceState = MutableStateFlow<LiveVoiceUiState>(LiveVoiceUiState.Idle)
    val voiceState: StateFlow<LiveVoiceUiState> = _voiceState.asStateFlow()

    private val _voiceTranscripts = MutableStateFlow<List<VoiceTranscriptLine>>(emptyList())
    val voiceTranscripts: StateFlow<List<VoiceTranscriptLine>> = _voiceTranscripts.asStateFlow()

    private val _voiceElapsedSeconds = MutableStateFlow(0)
    val voiceElapsedSeconds: StateFlow<Int> = _voiceElapsedSeconds.asStateFlow()

    @OptIn(PublicPreviewAPI::class)
    private var liveSession: LiveSession? = null
    private var voiceTimerJob: Job? = null

    // Video Studio State
    private val _videoAspectRatio = MutableStateFlow(VideoAspectRatio.LANDSCAPE_16_9)
    val videoAspectRatio: StateFlow<VideoAspectRatio> = _videoAspectRatio.asStateFlow()

    private val _videoState = MutableStateFlow<VideoStudioUiState>(VideoStudioUiState.Idle)
    val videoState: StateFlow<VideoStudioUiState> = _videoState.asStateFlow()

    private var videoGenerationJob: Job? = null
    private var videoTimerJob: Job? = null

    fun selectMode(mode: StudioMode) {
        _activeMode.value = mode
    }

    fun selectStudyContext(journeyId: String?, topicId: String?) {
        _selectedJourneyId.value = journeyId
        _selectedTopicId.value = topicId
    }

    fun setImageActionMode(mode: ImageActionMode) {
        _imageActionMode.value = mode
    }

    fun setImageAspectChoice(choice: ImageAspectChoice) {
        _imageAspectChoice.value = choice
    }

    fun clearPickedEditImage() {
        _editSourceBitmap.value = null
    }

    fun useGeneratedImageForEditing() {
        val current = (_imageState.value as? ImageStudioUiState.Success)?.bitmap ?: return
        _editSourceBitmap.value = current
        _imageActionMode.value = ImageActionMode.EDIT
    }

    fun loadPickedImage(uri: Uri, contentResolver: ContentResolver) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val source = ImageDecoder.createSource(contentResolver, uri)
                        ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                            decoder.isMutableRequired = false
                        }
                    } else {
                        @Suppress("DEPRECATION")
                        MediaStore.Images.Media.getBitmap(contentResolver, uri)
                    }
                }
            }.onSuccess { bmp ->
                _editSourceBitmap.value = bmp
                _imageActionMode.value = ImageActionMode.EDIT
            }.onFailure { err ->
                Log.e(TAG, "Failed to decode picked image", err)
                _imageState.value = ImageStudioUiState.Error(
                    err.localizedMessage ?: "Could not load selected image."
                )
            }
        }
    }

    fun generateImage(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) {
            _imageState.value = ImageStudioUiState.Error("Enter a description of the image you want to create.")
            return
        }
        viewModelScope.launch {
            _imageState.value = ImageStudioUiState.Loading("Creating image with Gemini Nano Banana...")
            try {
                val bitmap = engine.generateImage(
                    prompt = clean,
                    aspectChoice = _imageAspectChoice.value
                )
                _imageState.value = ImageStudioUiState.Success(
                    bitmap = bitmap,
                    promptUsed = clean,
                    wasEdited = false
                )
            } catch (e: TimeoutCancellationException) {
                _imageState.value = ImageStudioUiState.Error("Image generation timed out after 60 seconds.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                _imageState.value = ImageStudioUiState.Error(
                    e.localizedMessage ?: "Image generation failed."
                )
            }
        }
    }

    fun editImage(editInstruction: String) {
        val source = _editSourceBitmap.value
        if (source == null) {
            _imageState.value = ImageStudioUiState.Error("Pick a photo or generate an image first to edit it.")
            return
        }
        val clean = editInstruction.trim()
        if (clean.isEmpty()) {
            _imageState.value = ImageStudioUiState.Error("Describe what changes you want to make to the image.")
            return
        }
        viewModelScope.launch {
            _imageState.value = ImageStudioUiState.Loading("Editing image with Gemini Nano Banana...")
            try {
                val bitmap = engine.editImage(
                    inputBitmap = source,
                    editInstruction = clean,
                    aspectChoice = _imageAspectChoice.value
                )
                _imageState.value = ImageStudioUiState.Success(
                    bitmap = bitmap,
                    promptUsed = clean,
                    wasEdited = true
                )
            } catch (e: TimeoutCancellationException) {
                _imageState.value = ImageStudioUiState.Error("Image editing timed out after 60 seconds.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image editing failed", e)
                _imageState.value = ImageStudioUiState.Error(
                    e.localizedMessage ?: "Image editing failed."
                )
            }
        }
    }

    fun selectVoice(choice: LiveVoiceChoice) {
        _selectedVoice.value = choice
    }

    @OptIn(PublicPreviewAPI::class)
    fun startVoiceSession(studyContext: String, contextLabel: String) {
        if (_voiceState.value is LiveVoiceUiState.Connecting || _voiceState.value is LiveVoiceUiState.Active) {
            return
        }
        viewModelScope.launch {
            closeSessionInternal()
            _voiceTranscripts.value = emptyList()
            _voiceElapsedSeconds.value = 0
            _voiceState.value = LiveVoiceUiState.Connecting

            try {
                val voice = _selectedVoice.value
                val liveModel = engine.createLiveVoiceModel(
                    voiceChoice = voice,
                    studyContext = studyContext
                )
                val session = withTimeout(25_000L) {
                    liveModel.connect()
                }
                liveSession = session
                val config = liveAudioConversationConfig {
                    enableInterruptions = true
                    transcriptHandler = { inputTranscript, outputTranscript ->
                        val userText = inputTranscript?.text.orEmpty().trim()
                        if (userText.isNotEmpty()) {
                            appendTranscriptLine(fromUser = true, chunk = userText)
                        }
                        val modelText = outputTranscript?.text.orEmpty().trim()
                        if (modelText.isNotEmpty()) {
                            appendTranscriptLine(fromUser = false, chunk = modelText)
                        }
                    }
                    goAwayHandler = {
                        _voiceState.value = LiveVoiceUiState.Error(
                            "Live session ended by server (time limit reached). Tap Start to reconnect."
                        )
                        voiceTimerJob?.cancel()
                    }
                }
                session.startAudioConversation(config)
                _voiceState.value = LiveVoiceUiState.Active(
                    voiceName = voice.voiceName,
                    contextLabel = contextLabel
                )
                startVoiceTimer()
            } catch (e: TimeoutCancellationException) {
                closeSessionInternal()
                _voiceState.value = LiveVoiceUiState.Error("Timed out connecting to Gemini 3.8 Live.")
            } catch (e: SecurityException) {
                closeSessionInternal()
                _voiceState.value = LiveVoiceUiState.Error("Microphone permission is required for voice conversations.")
            } catch (e: CancellationException) {
                closeSessionInternal()
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Live voice connection failed", e)
                closeSessionInternal()
                _voiceState.value = LiveVoiceUiState.Error(
                    e.localizedMessage ?: "Unable to start live voice conversation."
                )
            }
        }
    }

    @OptIn(PublicPreviewAPI::class)
    fun sendVoiceTextNudge(text: String) {
        val clean = text.trim()
        val session = liveSession ?: return
        if (clean.isEmpty() || session.isClosed()) return
        viewModelScope.launch {
            runCatching {
                session.send(clean, turnComplete = true)
                _voiceTranscripts.update { list ->
                    list + VoiceTranscriptLine(
                        id = "u_${System.currentTimeMillis()}",
                        fromUser = true,
                        text = clean
                    )
                }
            }.onFailure { err ->
                Log.e(TAG, "Failed sending live text nudge", err)
            }
        }
    }

    fun stopVoiceSession() {
        viewModelScope.launch {
            closeSessionInternal()
            _voiceState.value = LiveVoiceUiState.Idle
        }
    }

    private fun startVoiceTimer() {
        voiceTimerJob?.cancel()
        voiceTimerJob = viewModelScope.launch {
            while (isActive && _voiceState.value is LiveVoiceUiState.Active) {
                delay(1_000L)
                _voiceElapsedSeconds.update { it + 1 }
            }
        }
    }

    private fun appendTranscriptLine(fromUser: Boolean, chunk: String) {
        _voiceTranscripts.update { existing ->
            val last = existing.lastOrNull()
            if (last != null && last.fromUser == fromUser) {
                val separator = if (last.text.endsWith(" ") || chunk.startsWith(" ")) "" else " "
                existing.dropLast(1) + last.copy(text = "${last.text}$separator$chunk")
            } else {
                existing + VoiceTranscriptLine(
                    id = "${if (fromUser) "u" else "ai"}_${System.currentTimeMillis()}_${existing.size}",
                    fromUser = fromUser,
                    text = chunk
                )
            }
        }
    }

    @OptIn(PublicPreviewAPI::class)
    private suspend fun closeSessionInternal() {
        voiceTimerJob?.cancel()
        voiceTimerJob = null
        val session = liveSession
        liveSession = null
        if (session != null) {
            runCatching { session.stopAudioConversation() }
            runCatching { session.close() }
        }
    }

    fun setVideoAspectRatio(ratio: VideoAspectRatio) {
        _videoAspectRatio.value = ratio
    }

    fun generateVideo(cacheDir: File, prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) {
            _videoState.value = VideoStudioUiState.Error("Enter a prompt describing the video to generate.")
            return
        }
        val targetAspect = _videoAspectRatio.value
        videoGenerationJob?.cancel()
        videoTimerJob?.cancel()

        videoGenerationJob = viewModelScope.launch {
            val statusMsg = MutableStateFlow("Preparing ${targetAspect.label} video request...")
            _videoState.value = VideoStudioUiState.Generating(statusMsg.value, 0)

            var elapsed = 0
            videoTimerJob = launch {
                while (isActive) {
                    delay(1_000L)
                    elapsed++
                    val current = _videoState.value
                    if (current is VideoStudioUiState.Generating) {
                        _videoState.value = current.copy(
                            statusMessage = statusMsg.value,
                            elapsedSeconds = elapsed
                        )
                    }
                }
            }

            try {
                val result = engine.generateVideoFromText(
                    cacheDir = cacheDir,
                    prompt = clean,
                    aspectRatio = targetAspect,
                    onProgress = { msg ->
                        statusMsg.value = msg
                        val current = _videoState.value
                        if (current is VideoStudioUiState.Generating) {
                            _videoState.value = current.copy(statusMessage = msg)
                        }
                    }
                )
                videoTimerJob?.cancel()
                _videoState.value = VideoStudioUiState.Success(
                    videoFile = result.file,
                    promptUsed = clean,
                    aspectRatio = result.aspectRatio,
                    interactionId = result.interactionId,
                    summaryText = result.summaryText
                )
            } catch (e: CancellationException) {
                videoTimerJob?.cancel()
                throw e
            } catch (e: Exception) {
                videoTimerJob?.cancel()
                Log.e(TAG, "Video generation failed", e)
                _videoState.value = VideoStudioUiState.Error(
                    e.localizedMessage ?: "Video generation failed."
                )
            }
        }
    }

    fun cancelVideoGeneration() {
        videoGenerationJob?.cancel()
        videoTimerJob?.cancel()
        _videoState.value = VideoStudioUiState.Idle
    }

    @OptIn(PublicPreviewAPI::class)
    override fun onCleared() {
        super.onCleared()
        voiceTimerJob?.cancel()
        videoTimerJob?.cancel()
        videoGenerationJob?.cancel()
        val session = liveSession
        liveSession = null
        if (session != null) {
            runCatching { session.stopAudioConversation() }
        }
    }
}
