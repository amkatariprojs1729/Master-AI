package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.UiState
import com.example.data.ImageAspectChoice
import com.example.data.LiveVoiceChoice
import com.example.data.VideoAspectRatio
import com.example.model.LearningJourney
import com.example.model.RoadmapTopic
import com.example.ui.components.AiDisclaimerBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.LiveVoiceOrbVisualizer
import com.example.ui.components.PaperCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioBitmapPreview
import com.example.ui.components.StudioImageShimmerCard
import com.example.ui.components.StudioVideoPlayerCard
import com.example.viewmodel.ImageActionMode
import com.example.viewmodel.ImageStudioUiState
import com.example.viewmodel.LiveVoiceUiState
import com.example.viewmodel.StudioMode
import com.example.viewmodel.StudioViewModel
import com.example.viewmodel.VideoStudioUiState

@Composable
fun StudioScreen(
    studioViewModel: StudioViewModel,
    journeysState: UiState<List<LearningJourney>>,
    topicsByJourney: Map<String, List<RoadmapTopic>>
) {
    val activeMode by studioViewModel.activeMode.collectAsStateWithLifecycle()
    val selectedJourneyId by studioViewModel.selectedJourneyId.collectAsStateWithLifecycle()
    val journeys = (journeysState as? UiState.Success)?.data.orEmpty()
    val activeJourney = journeys.firstOrNull { it.id == selectedJourneyId } ?: journeys.firstOrNull()
    val activeTopics = activeJourney?.let { topicsByJourney[it.id].orEmpty() }.orEmpty()
    val nextTopic = activeTopics.firstOrNull { it.masteryEnum.name != "MASTERED" } ?: activeTopics.firstOrNull()

    val studyContextString = remember(activeJourney, nextTopic, activeTopics) {
        if (activeJourney == null) {
            ""
        } else {
            buildString {
                append("Subject/Track: ${activeJourney.title} (${activeJourney.subjectOrExam}, ${activeJourney.currentLevel}). ")
                if (nextTopic != null) {
                    append("Current focus topic: ${nextTopic.title} (${nextTopic.summary}). ")
                }
                if (activeTopics.isNotEmpty()) {
                    append("Roadmap highlights: ${activeTopics.take(5).joinToString(", ") { it.title }}.")
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Multimodal AI Studio",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Visual study aids, live voice tutoring & motion explainers",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AiDisclaimerBadge(text = "Gemini Multimodal")
                    }

                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_mode_switcher")
                    ) {
                        StudioMode.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = activeMode == mode,
                                onClick = { studioViewModel.selectMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = idx,
                                    count = StudioMode.entries.size
                                ),
                                icon = {
                                    val icon = when (mode) {
                                        StudioMode.IMAGE -> Icons.Rounded.Image
                                        StudioMode.VOICE -> Icons.Rounded.Mic
                                        StudioMode.VIDEO -> Icons.Rounded.Movie
                                    }
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                modifier = Modifier.testTag("studio_mode_${mode.name.lowercase()}")
                            ) {
                                Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            if (journeys.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Ground in Active Roadmap",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(journeys, key = { "ctx_${it.id}" }) { journey ->
                                val selected = activeJourney?.id == journey.id
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        studioViewModel.selectStudyContext(journey.id, null)
                                    },
                                    label = {
                                        Text(
                                            text = journey.subjectOrExam.ifBlank { journey.title },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            when (activeMode) {
                StudioMode.IMAGE -> item(key = "image_pane") {
                    ImageStudioPane(
                        viewModel = studioViewModel,
                        activeSubject = activeJourney?.subjectOrExam.orEmpty(),
                        activeTopicTitle = nextTopic?.title.orEmpty()
                    )
                }
                StudioMode.VOICE -> item(key = "voice_pane") {
                    LiveVoicePane(
                        viewModel = studioViewModel,
                        studyContext = studyContextString,
                        contextLabel = activeJourney?.subjectOrExam?.ifBlank { activeJourney.title }
                            ?: "General Study"
                    )
                }
                StudioMode.VIDEO -> item(key = "video_pane") {
                    VideoStudioPane(
                        viewModel = studioViewModel,
                        activeSubject = activeJourney?.subjectOrExam.orEmpty(),
                        activeTopicTitle = nextTopic?.title.orEmpty()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImageStudioPane(
    viewModel: StudioViewModel,
    activeSubject: String,
    activeTopicTitle: String
) {
    val context = LocalContext.current
    val actionMode by viewModel.imageActionMode.collectAsStateWithLifecycle()
    val aspectChoice by viewModel.imageAspectChoice.collectAsStateWithLifecycle()
    val editSourceBitmap by viewModel.editSourceBitmap.collectAsStateWithLifecycle()
    val imageState by viewModel.imageState.collectAsStateWithLifecycle()

    var createPrompt by rememberSaveable { mutableStateOf("") }
    var editPrompt by rememberSaveable { mutableStateOf("") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.loadPickedImage(uri, context.contentResolver)
            }
        }
    )

    val starterPrompts = remember(activeSubject, activeTopicTitle) {
        val topic = activeTopicTitle.ifBlank { "cellular respiration" }
        val subject = activeSubject.ifBlank { "science & engineering" }
        listOf(
            "Clean labeled educational diagram explaining $topic in $subject, minimalist warm parchment style",
            "Minimalist isometric infographic illustrating key principles of $topic with clear visual metaphors",
            "Study flashcard artwork depicting a memorable real-world analogy for $topic"
        )
    }

    val editStarters = listOf(
        "Highlight the core focal element with crisp warm amber callout arrows and clean labels",
        "Convert into a crisp minimalist textbook diagram on a warm cream paper background",
        "Simplify visual clutter and increase contrast for mobile study cards"
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionHeader(
            title = "Visual Concept Studio",
            subtitle = "Create & edit study diagrams with Gemini Nano Banana 2.1"
        )

        PaperCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ImageActionMode.entries.forEach { mode ->
                        FilterChip(
                            selected = actionMode == mode,
                            onClick = { viewModel.setImageActionMode(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("image_mode_${mode.name.lowercase()}")
                        )
                    }
                }

                if (actionMode == ImageActionMode.EDIT) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pick_image_to_edit_button")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (editSourceBitmap == null) "Pick Photo" else "Replace Photo")
                        }
                        if (editSourceBitmap != null) {
                            IconButton(
                                onClick = { viewModel.clearPickedEditImage() },
                                modifier = Modifier.testTag("clear_edit_source_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove source image")
                            }
                        }
                    }

                    editSourceBitmap?.let { srcBmp ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                bitmap = srcBmp.asImageBitmap(),
                                contentDescription = "Selected image to edit",
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Source image ready",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${srcBmp.width} x ${srcBmp.height} px",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Aspect Ratio",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ImageAspectChoice.entries.forEach { choice ->
                        FilterChip(
                            selected = aspectChoice == choice,
                            onClick = { viewModel.setImageAspectChoice(choice) },
                            label = { Text(choice.label) }
                        )
                    }
                }

                val isLoading = imageState is ImageStudioUiState.Loading
                val activeText = if (actionMode == ImageActionMode.GENERATE) createPrompt else editPrompt

                OutlinedTextField(
                    value = activeText,
                    onValueChange = {
                        if (actionMode == ImageActionMode.GENERATE) createPrompt = it else editPrompt = it
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_image_prompt_input"),
                    label = {
                        Text(
                            if (actionMode == ImageActionMode.GENERATE) {
                                "Describe a diagram, illustration, or flashcard visual"
                            } else {
                                "Describe how to edit the selected image"
                            }
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    enabled = !isLoading
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val chips = if (actionMode == ImageActionMode.GENERATE) starterPrompts else editStarters
                    chips.forEach { suggestion ->
                        SuggestionChip(
                            onClick = {
                                if (actionMode == ImageActionMode.GENERATE) {
                                    createPrompt = suggestion
                                } else {
                                    editPrompt = suggestion
                                }
                            },
                            label = {
                                Text(
                                    text = suggestion,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }

                Button(
                    onClick = {
                        if (actionMode == ImageActionMode.GENERATE) {
                            viewModel.generateImage(createPrompt)
                        } else {
                            viewModel.editImage(editPrompt)
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("studio_image_submit_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = if (actionMode == ImageActionMode.GENERATE) {
                                Icons.Rounded.Image
                            } else {
                                Icons.Rounded.AutoFixHigh
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (actionMode == ImageActionMode.GENERATE) "Generate Image" else "Apply Image Edit"
                    )
                }
            }
        }

        when (val state = imageState) {
            is ImageStudioUiState.Idle -> EmptyStateCard(
                icon = Icons.Rounded.Image,
                title = "No visual generated yet",
                subtitle = "Create custom diagrams from text or pick a photo to annotate and remix with Gemini Nano Banana 2.1."
            )
            is ImageStudioUiState.Loading -> StudioImageShimmerCard(statusLabel = state.statusLabel)
            is ImageStudioUiState.Error -> ErrorBanner(message = state.message)
            is ImageStudioUiState.Success -> {
                StudioBitmapPreview(
                    bitmap = state.bitmap,
                    contentDescription = state.promptUsed,
                    badgeLabel = if (state.wasEdited) "Edited • Nano Banana 2.1" else "Generated • Nano Banana 2.1"
                )
                OutlinedButton(
                    onClick = { viewModel.useGeneratedImageForEditing() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("edit_generated_image_button")
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Edit This Generated Image")
                }
            }
        }
    }
}

@Composable
private fun LiveVoicePane(
    viewModel: StudioViewModel,
    studyContext: String,
    contextLabel: String
) {
    val context = LocalContext.current
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val selectedVoice by viewModel.selectedVoice.collectAsStateWithLifecycle()
    val transcripts by viewModel.voiceTranscripts.collectAsStateWithLifecycle()
    val elapsedSeconds by viewModel.voiceElapsedSeconds.collectAsStateWithLifecycle()

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedExplicitly by remember { mutableStateOf(false) }
    var textNudge by remember { mutableStateOf("") }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            hasAudioPermission = granted
            permissionDeniedExplicitly = !granted
            if (granted) {
                viewModel.startVoiceSession(studyContext, contextLabel)
            }
        }
    )

    val isActive = voiceState is LiveVoiceUiState.Active
    val isConnecting = voiceState is LiveVoiceUiState.Connecting

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionHeader(
            title = "Live Voice Tutor",
            subtitle = "Real-time bidirectional voice coaching via Gemini 3.8 Live"
        )

        LiveVoiceOrbVisualizer(
            isActive = isActive,
            isConnecting = isConnecting,
            voiceName = selectedVoice.voiceName,
            elapsedSeconds = elapsedSeconds
        )

        if (!hasAudioPermission) {
            PaperCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (permissionDeniedExplicitly) {
                            "Microphone Access Denied"
                        } else {
                            "Microphone Permission Needed"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Master AI uses your microphone only while a Live Voice session is active so you can talk hands-free with Gemini 3.8 Live.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("grant_mic_permission_button")
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Allow Microphone & Connect")
                    }
                }
            }
        }

        PaperCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tutor Voice",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "Context: $contextLabel",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LiveVoiceChoice.entries) { choice ->
                        FilterChip(
                            selected = selectedVoice == choice,
                            enabled = !isActive && !isConnecting,
                            onClick = { viewModel.selectVoice(choice) },
                            label = { Text("${choice.voiceName} (${choice.subtitle})") }
                        )
                    }
                }

                if (isActive || isConnecting) {
                    Button(
                        onClick = { viewModel.stopVoiceSession() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("stop_live_voice_button")
                    ) {
                        Icon(Icons.Rounded.CallEnd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("End Voice Conversation")
                    }
                } else {
                    Button(
                        onClick = {
                            if (hasAudioPermission) {
                                viewModel.startVoiceSession(studyContext, contextLabel)
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("start_live_voice_button")
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Start Voice Conversation")
                    }
                }

                if (isActive) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = textNudge,
                            onValueChange = { textNudge = it },
                            placeholder = { Text("Send a quick text prompt mid-call...") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("live_voice_text_nudge_input")
                        )
                        IconButton(
                            onClick = {
                                val msg = textNudge.trim()
                                if (msg.isNotEmpty()) {
                                    viewModel.sendVoiceTextNudge(msg)
                                    textNudge = ""
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("live_voice_text_nudge_send")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send text to live tutor")
                        }
                    }
                }
            }
        }

        if (voiceState is LiveVoiceUiState.Error) {
            ErrorBanner(message = (voiceState as LiveVoiceUiState.Error).message)
        }

        if (transcripts.isNotEmpty()) {
            SectionHeader(
                title = "Live Transcript",
                subtitle = "Spoken turns transcribed in real time"
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                transcripts.takeLast(12).forEach { line ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (line.fromUser) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = if (line.fromUser) null else BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (line.fromUser) "You" else "Master AI (${selectedVoice.voiceName})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (line.fromUser) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                            Text(
                                text = line.text,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VideoStudioPane(
    viewModel: StudioViewModel,
    activeSubject: String,
    activeTopicTitle: String
) {
    val context = LocalContext.current
    val aspectRatio by viewModel.videoAspectRatio.collectAsStateWithLifecycle()
    val videoState by viewModel.videoState.collectAsStateWithLifecycle()
    var videoPrompt by rememberSaveable { mutableStateOf("") }

    val starterPrompts = remember(activeSubject, activeTopicTitle) {
        val topic = activeTopicTitle.ifBlank { "a chain-reaction marble track demonstrating conservation of momentum" }
        val subject = activeSubject.ifBlank { "physics" }
        listOf(
            "Clean educational 3D animation illustrating $topic in $subject with crisp visual clarity",
            "Smooth camera fly-through showing step-by-step how $topic works in practice",
            "Dynamic chalkboard motion graphics breaking down the intuition behind $topic"
        )
    }

    val isGenerating = videoState is VideoStudioUiState.Generating

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionHeader(
            title = "Text-to-Video Explainer",
            subtitle = "Powered by gemini-omni-1.2-flash via the Interactions API"
        )

        PaperCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AspectRatio,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Output Aspect Ratio",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VideoAspectRatio.entries.forEach { ratio ->
                        FilterChip(
                            selected = aspectRatio == ratio,
                            enabled = !isGenerating,
                            onClick = { viewModel.setVideoAspectRatio(ratio) },
                            label = { Text(ratio.label) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("video_aspect_${ratio.wireValue.replace(":", "_")}")
                        )
                    }
                }

                OutlinedTextField(
                    value = videoPrompt,
                    onValueChange = { videoPrompt = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_video_prompt_input"),
                    label = { Text("Describe the motion scene or explainer clip to generate") },
                    minLines = 3,
                    maxLines = 5,
                    enabled = !isGenerating
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    starterPrompts.forEach { sample ->
                        SuggestionChip(
                            onClick = { videoPrompt = sample },
                            label = {
                                Text(
                                    text = sample,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }

                if (isGenerating) {
                    OutlinedButton(
                        onClick = { viewModel.cancelVideoGeneration() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("studio_video_cancel_button")
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Cancel Video Generation")
                    }
                } else {
                    Button(
                        onClick = { viewModel.generateVideo(context.cacheDir, videoPrompt) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("studio_video_generate_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Generate ${aspectRatio.wireValue} Video")
                    }
                }
            }
        }

        when (val state = videoState) {
            is VideoStudioUiState.Idle -> EmptyStateCard(
                icon = Icons.Rounded.Movie,
                title = "No video rendered yet",
                subtitle = "Choose 16:9 landscape or 9:16 portrait and describe a concept visualization to generate with gemini-omni-1.2-flash."
            )
            is VideoStudioUiState.Generating -> PaperCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.statusMessage,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${state.elapsedSeconds}s",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(
                        text = "Interactions API renders synchronized video and audio in the background.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            is VideoStudioUiState.Error -> ErrorBanner(message = state.message)
            is VideoStudioUiState.Success -> StudioVideoPlayerCard(
                videoFile = state.videoFile,
                aspectRatio = state.aspectRatio,
                interactionId = state.interactionId,
                summaryText = state.summaryText
            )
        }
    }
}
