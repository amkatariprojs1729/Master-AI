package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AiStreamState
import com.example.core.UiState
import com.example.model.JourneyMode
import com.example.model.LearningJourney
import com.example.model.MasteryState
import com.example.model.RoadmapTopic
import com.example.model.TeachingMode
import com.example.model.TutorMessage

fun buildRoadmapQuickPrompts(
    journey: LearningJourney?,
    activeTopic: RoadmapTopic?,
    roadmapTopics: List<RoadmapTopic>,
    isRoadmapWide: Boolean
): List<String> {
    val subject = journey?.subjectOrExam?.ifBlank { journey.title } ?: "this subject"
    val nextStep = roadmapTopics.firstOrNull { it.masteryEnum != MasteryState.MASTERED }
    val revisionStep = roadmapTopics.firstOrNull { it.masteryEnum == MasteryState.NEEDS_REVISION }

    val prompts = mutableListOf<String>()
    if (isRoadmapWide) {
        prompts += "Give me a mixed test across covered concepts"
        if (revisionStep != null) {
            prompts += "How do I fix my gaps in ${revisionStep.title}?"
        } else if (nextStep != null) {
            prompts += "What should I focus on next in my $subject roadmap?"
        }
        prompts += "Give me a realistic study plan for my remaining steps"
        if (journey?.modeEnum == JourneyMode.EXAM) {
            prompts += "Which roadmap topics carry the highest exam risk?"
        } else {
            prompts += "Am I ready for the 25-question final assessment?"
        }
    } else if (activeTopic != null) {
        prompts += "Explain ${activeTopic.title} from first principles"
        if (activeTopic.lastMisconception.isNotBlank()) {
            prompts += "Clarify my flagged gap: ${activeTopic.lastMisconception.take(36)}"
        } else {
            prompts += "Walk me through a concrete example for ${activeTopic.title}"
        }
        prompts += "Quiz me on ${activeTopic.title}"
        prompts += "Give me a mixed test across covered concepts"
    } else {
        prompts += "What should I study next in $subject?"
        prompts += "Give me a mixed test across covered concepts"
    }
    return prompts.distinct().take(4)
}

@Composable
fun RoadmapChatContextBanner(
    journey: LearningJourney?,
    activeTopic: RoadmapTopic?,
    roadmapTopics: List<RoadmapTopic>,
    isRoadmapWide: Boolean,
    onSelectRoadmapScope: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val totalCount = roadmapTopics.size.coerceAtLeast(journey?.totalTopics?.toInt() ?: 0)
    val completedCount = roadmapTopics.count { it.masteryEnum == MasteryState.MASTERED }
    val subjectTitle = journey?.subjectOrExam?.ifBlank { journey.title } ?: "Subject Roadmap"

    PaperCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Route,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = subjectTitle,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "$completedCount/$totalCount done • ${journey?.masteryPercent ?: 0}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (onSelectRoadmapScope != null && activeTopic != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isRoadmapWide,
                        onClick = { onSelectRoadmapScope(true) },
                        label = { Text("Roadmap Guide") },
                        modifier = Modifier.testTag("chat_scope_roadmap_chip")
                    )
                    FilterChip(
                        selected = !isRoadmapWide,
                        onClick = { onSelectRoadmapScope(false) },
                        label = {
                            Text(
                                text = "Step: ${activeTopic.title}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("chat_scope_topic_chip")
                    )
                }
            } else if (activeTopic != null) {
                Text(
                    text = "Next focus: ${activeTopic.title} (${activeTopic.masteryEnum.label})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun RoadmapMessageBubble(
    isUser: Boolean,
    text: String,
    modeLabel: String,
    topicBadge: String? = null,
    isStreaming: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            color = if (isUser) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
            border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(0.9f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (!isUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isStreaming) {
                                "Master AI • $modeLabel (streaming...)"
                            } else {
                                "Master AI • $modeLabel"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (!topicBadge.isNullOrBlank()) {
                            Text(
                                text = topicBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
                SelectionContainer {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isUser) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun RoadmapChatComposer(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isBusy: Boolean,
    onSend: () -> Unit,
    inputTag: String = "tutor_message_input",
    buttonTag: String = "tutor_send_button",
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        tonalElevation = 2.dp,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = { Text(placeholder) },
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (value.isNotBlank() && !isBusy) onSend()
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag(inputTag)
            )
            val canSend = value.isNotBlank() && !isBusy
            IconButton(
                onClick = onSend,
                enabled = canSend,
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        color = if (canSend) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        shape = CircleShape
                    )
                    .testTag(buttonTag)
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send question",
                        tint = if (canSend) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoadmapCoachBottomSheet(
    journey: LearningJourney,
    roadmapTopics: List<RoadmapTopic>,
    teachingMode: TeachingMode,
    messagesState: UiState<List<TutorMessage>>,
    streamState: AiStreamState,
    onSelectMode: (TeachingMode) -> Unit,
    onSendMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val activeTopic = remember(roadmapTopics, journey.activeTopicId) {
        roadmapTopics.firstOrNull { it.id == journey.activeTopicId }
            ?: roadmapTopics.firstOrNull { it.masteryEnum != MasteryState.MASTERED }
    }
    val quickPrompts = remember(journey, activeTopic, roadmapTopics) {
        buildRoadmapQuickPrompts(
            journey = journey,
            activeTopic = activeTopic,
            roadmapTopics = roadmapTopics,
            isRoadmapWide = true
        )
    }
    val roadmapMessages = remember(messagesState) {
        ((messagesState as? UiState.Success)?.data.orEmpty()).filter { it.topicId.isEmpty() }
    }

    LaunchedEffect(roadmapMessages.size, streamState) {
        val total = listState.layoutInfo.totalItemsCount
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Roadmap AI Coach",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Personalized guidance for ${journey.subjectOrExam.ifBlank { journey.title }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_roadmap_chat_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Roadmap AI Coach")
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(TeachingMode.entries) { mode ->
                    FilterChip(
                        selected = teachingMode == mode,
                        onClick = { onSelectMode(mode) },
                        label = { Text(mode.shortLabel) }
                    )
                }
            }

            HorizontalDivider()

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "sheet_context_banner") {
                    RoadmapChatContextBanner(
                        journey = journey,
                        activeTopic = activeTopic,
                        roadmapTopics = roadmapTopics,
                        isRoadmapWide = true
                    )
                }

                item(key = "sheet_quick_prompts") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickPrompts) { prompt ->
                            SuggestionChip(
                                onClick = { onSendMessage(prompt) },
                                label = { Text(prompt, style = MaterialTheme.typography.bodySmall) }
                            )
                        }
                    }
                }

                when (messagesState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            }
                        }
                    }
                    is UiState.Error -> {
                        item { ErrorBanner(message = messagesState.message) }
                    }
                    is UiState.Success -> {
                        if (roadmapMessages.isEmpty() && streamState is AiStreamState.Idle) {
                            item(key = "sheet_welcome") {
                                PaperCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Your AI Coach sees all ${roadmapTopics.size} steps in this roadmap",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Ask what to tackle next, request a clearer explanation of any step, or ask how prerequisites connect.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        items(roadmapMessages, key = { it.id }) { msg ->
                            RoadmapMessageBubble(
                                isUser = msg.isFromUser,
                                text = msg.content,
                                modeLabel = msg.teachingModeEnum.shortLabel
                            )
                        }
                    }
                }

                when (streamState) {
                    is AiStreamState.Loading -> {
                        item(key = "sheet_stream_loading") {
                            RoadmapMessageBubble(
                                isUser = false,
                                text = "Reviewing your roadmap progress in ${teachingMode.shortLabel} mode...",
                                modeLabel = teachingMode.shortLabel,
                                isStreaming = true
                            )
                        }
                    }
                    is AiStreamState.Streaming -> {
                        item(key = "sheet_stream_active") {
                            RoadmapMessageBubble(
                                isUser = false,
                                text = streamState.text,
                                modeLabel = teachingMode.shortLabel,
                                isStreaming = true
                            )
                        }
                    }
                    is AiStreamState.Error -> {
                        item(key = "sheet_stream_error") {
                            ErrorBanner(message = streamState.message)
                        }
                    }
                    AiStreamState.Idle -> Unit
                }
            }

            val isBusy = streamState is AiStreamState.Loading || streamState is AiStreamState.Streaming
            RoadmapChatComposer(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = "Ask about your ${journey.subjectOrExam.ifBlank { "subject" }} roadmap...",
                isBusy = isBusy,
                onSend = {
                    val toSend = inputText
                    inputText = ""
                    onSendMessage(toSend)
                },
                inputTag = "roadmap_sheet_input",
                buttonTag = "roadmap_sheet_send_button"
            )
        }
    }
}
