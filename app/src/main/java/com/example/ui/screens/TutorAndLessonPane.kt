package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.AiStreamState
import com.example.core.UiState
import com.example.data.ResolvedYouTubeVideo
import com.example.data.YouTubeVideoResolver
import com.example.model.CharacterCast
import com.example.model.CuratedVideoResource
import com.example.model.LearningJourney
import com.example.model.LessonContent
import com.example.model.ProgressiveQuizPlan
import com.example.model.QuizModeKind
import com.example.model.RoadmapTopic
import com.example.model.TeachingMode
import com.example.model.TutorMessage
import com.example.ui.components.CharacterReactionBanner
import com.example.ui.components.CourseConfidenceQuoteCard
import com.example.ui.components.CuratedVideosSection
import com.example.ui.components.ErrorBanner
import com.example.ui.components.InAppYouTubePlayerCard
import com.example.ui.components.MasteryBadge
import com.example.ui.components.PaperCard
import com.example.ui.components.RoadmapChatComposer
import com.example.ui.components.RoadmapChatContextBanner
import com.example.ui.components.RoadmapMessageBubble
import com.example.ui.components.buildRoadmapQuickPrompts
import com.example.viewmodel.ChatScope
import com.example.viewmodel.CoachTestSuggestion
import com.example.viewmodel.LessonUiState
import com.example.viewmodel.RemedialVideosUiState
import kotlinx.coroutines.launch

@Composable
fun TutorAndLessonPane(
    journey: LearningJourney?,
    roadmapTopics: List<RoadmapTopic>,
    topic: RoadmapTopic?,
    progressivePlan: ProgressiveQuizPlan,
    chatScope: ChatScope,
    teachingMode: TeachingMode,
    lessonState: LessonUiState,
    remedialVideosState: RemedialVideosUiState = RemedialVideosUiState.Idle,
    messagesState: UiState<List<TutorMessage>>,
    tutorStreamState: AiStreamState,
    suggestedTest: CoachTestSuggestion?,
    onSelectChatScope: (ChatScope) -> Unit,
    onSelectTeachingMode: (TeachingMode) -> Unit,
    onGenerateLesson: (Boolean) -> Unit,
    onFetchRemedialVideos: () -> Unit = {},
    onCompleteConceptAndQuiz: () -> Unit,
    onLaunchSuggestedTest: (CoachTestSuggestion) -> Unit,
    onDismissSuggestedTest: () -> Unit,
    onSendMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    var lessonExpanded by remember(chatScope) {
        mutableStateOf(chatScope == ChatScope.TOPIC)
    }
    var activeInAppVideo by remember(journey?.id) {
        mutableStateOf<ResolvedYouTubeVideo?>(null)
    }
    var isResolvingVideo by remember(journey?.id) {
        mutableStateOf(false)
    }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val isRoadmapWide = chatScope == ChatScope.ROADMAP || topic == null

    val watchRecommendedInApp: (CuratedVideoResource) -> Unit = { video ->
        coroutineScope.launch {
            isResolvingVideo = true
            listState.animateScrollToItem(2)
            val resolved = YouTubeVideoResolver.resolveCuratedVideo(video)
            activeInAppVideo = resolved
            isResolvingVideo = false
        }
    }

    val quickPrompts = remember(journey, topic, roadmapTopics, isRoadmapWide) {
        buildRoadmapQuickPrompts(
            journey = journey,
            activeTopic = topic,
            roadmapTopics = roadmapTopics,
            isRoadmapWide = isRoadmapWide
        )
    }

    val displayedMessages = remember(messagesState, topic?.id, isRoadmapWide) {
        val all = (messagesState as? UiState.Success)?.data.orEmpty()
        if (isRoadmapWide || topic == null) {
            all.filter { it.topicId.isEmpty() }
        } else {
            all.filter { it.topicId == topic.id || it.topicId.isEmpty() }
        }
    }

    LaunchedEffect(displayedMessages.size, tutorStreamState) {
        val total = listState.layoutInfo.totalItemsCount
        if (total > 0 && (displayedMessages.isNotEmpty() || tutorStreamState !is AiStreamState.Idle)) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Teaching mode ribbon
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(TeachingMode.entries) { mode ->
                FilterChip(
                    selected = teachingMode == mode,
                    onClick = { onSelectTeachingMode(mode) },
                    label = { Text(mode.shortLabel) }
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "roadmap_chat_context_banner") {
                RoadmapChatContextBanner(
                    journey = journey,
                    activeTopic = topic,
                    roadmapTopics = roadmapTopics,
                    isRoadmapWide = isRoadmapWide,
                    onSelectRoadmapScope = { wantRoadmap ->
                        onSelectChatScope(if (wantRoadmap) ChatScope.ROADMAP else ChatScope.TOPIC)
                    }
                )
            }

            item(key = "course_confidence_quote") {
                CourseConfidenceQuoteCard(
                    journey = journey,
                    activeTopic = topic
                )
            }

            item(key = "in_app_youtube_player") {
                InAppYouTubePlayerCard(
                    activeVideo = activeInAppVideo,
                    isResolving = isResolvingVideo,
                    onLoadVideo = { resolved ->
                        isResolvingVideo = false
                        activeInAppVideo = resolved
                    },
                    onClearVideo = {
                        isResolvingVideo = false
                        activeInAppVideo = null
                    }
                )
            }

            if (topic != null && !isRoadmapWide) {
                item(key = "lesson_card_${topic.id}") {
                    AdaptiveLessonCard(
                        topic = topic,
                        teachingMode = teachingMode,
                        lessonState = lessonState,
                        remedialVideosState = remedialVideosState,
                        progressivePlan = progressivePlan,
                        expanded = lessonExpanded,
                        activeVideoTitle = activeInAppVideo?.title,
                        onToggleExpand = { lessonExpanded = !lessonExpanded },
                        onGenerateLesson = onGenerateLesson,
                        onFetchRemedialVideos = onFetchRemedialVideos,
                        onWatchVideoInApp = watchRecommendedInApp,
                        onCompleteConceptAndQuiz = onCompleteConceptAndQuiz
                    )
                }
            }

            item(key = "tutor_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isRoadmapWide) {
                            "Adaptive Learning Coach (${teachingMode.shortLabel})"
                        } else {
                            "Concept Coach (${teachingMode.shortLabel})"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            item(key = "quick_prompts") {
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
                    if (displayedMessages.isEmpty() && tutorStreamState is AiStreamState.Idle) {
                        item {
                            PaperCard(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (isRoadmapWide || topic == null) {
                                            "Ask your Adaptive Coach about ${journey?.subjectOrExam ?: "this path"}"
                                        } else {
                                            "Master ${topic.title} then take a ${progressivePlan.questionCount}Q quiz"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Request explanations, ask for a mixed test across covered concepts anytime, or unlock the 25-question Final Assessment.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    items(displayedMessages, key = { it.id }) { msg ->
                        RoadmapMessageBubble(
                            isUser = msg.isFromUser,
                            text = msg.content,
                            modeLabel = msg.teachingModeEnum.shortLabel,
                            topicBadge = msg.topicTitle.takeIf { !isRoadmapWide && it.isNotBlank() }
                        )
                    }
                }
            }

            when (tutorStreamState) {
                is AiStreamState.Loading -> {
                    item(key = "stream_loading") {
                        RoadmapMessageBubble(
                            isUser = false,
                            text = "Thinking in ${teachingMode.shortLabel} mode...",
                            modeLabel = teachingMode.shortLabel,
                            isStreaming = true
                        )
                    }
                }
                is AiStreamState.Streaming -> {
                    item(key = "stream_active") {
                        RoadmapMessageBubble(
                            isUser = false,
                            text = tutorStreamState.text,
                            modeLabel = teachingMode.shortLabel,
                            isStreaming = true
                        )
                    }
                }
                is AiStreamState.Error -> {
                    item(key = "stream_error") {
                        ErrorBanner(message = tutorStreamState.message)
                    }
                }
                AiStreamState.Idle -> Unit
            }
        }

        if (suggestedTest != null) {
            CoachTestSuggestionBanner(
                suggestion = suggestedTest,
                onLaunch = { onLaunchSuggestedTest(suggestedTest) },
                onDismiss = onDismissSuggestedTest
            )
        }

        val isBusy = tutorStreamState is AiStreamState.Loading || tutorStreamState is AiStreamState.Streaming
        RoadmapChatComposer(
            value = inputText,
            onValueChange = { inputText = it },
            placeholder = if (isRoadmapWide || topic == null) {
                "Ask coach or request a mixed test..."
            } else {
                "Ask about ${topic.title} or request a quiz..."
            },
            isBusy = isBusy,
            onSend = {
                val toSend = inputText
                inputText = ""
                onSendMessage(toSend)
            }
        )
    }
}

@Composable
private fun CoachTestSuggestionBanner(
    suggestion: CoachTestSuggestion,
    onLaunch: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Quiz,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = suggestion.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = suggestion.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Button(
                onClick = onLaunch,
                modifier = Modifier
                    .height(40.dp)
                    .testTag("launch_suggested_test_button")
            ) {
                Text(
                    text = when (suggestion.quizKind) {
                        QuizModeKind.FINAL_ASSESSMENT -> "Start 25Q"
                        QuizModeKind.MIXED_TEST -> "Mixed Test"
                        else -> "Quiz"
                    }
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss test suggestion",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AdaptiveLessonCard(
    topic: RoadmapTopic,
    teachingMode: TeachingMode,
    lessonState: LessonUiState,
    remedialVideosState: RemedialVideosUiState,
    progressivePlan: ProgressiveQuizPlan,
    expanded: Boolean,
    activeVideoTitle: String?,
    onToggleExpand: () -> Unit,
    onGenerateLesson: (Boolean) -> Unit,
    onFetchRemedialVideos: () -> Unit,
    onWatchVideoInApp: (CuratedVideoResource) -> Unit,
    onCompleteConceptAndQuiz: () -> Unit
) {
    PaperCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    MasteryBadge(state = topic.masteryEnum)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = topic.title,
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
                IconButton(onClick = onToggleExpand) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse lesson" else "Expand lesson"
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CharacterReactionBanner(
                        character = CharacterCast.mentorSol,
                        message = CharacterCast.mentorLessonLine(topic.title)
                    )

                    when (lessonState) {
                        is LessonUiState.Idle -> {
                            Text(
                                text = topic.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { onGenerateLesson(false) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("generate_lesson_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Explain Concept + Curated Videos")
                            }
                        }
                        is LessonUiState.Loading -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp))
                                Text(
                                    text = "Sage Sol is preparing your explanation & curated videos...",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                        is LessonUiState.Error -> {
                            ErrorBanner(message = lessonState.message)
                            OutlinedButton(onClick = { onGenerateLesson(true) }) {
                                Text("Retry Explanation")
                            }
                        }
                        is LessonUiState.Ready -> {
                            LessonSections(
                                lesson = lessonState.lesson,
                                activeVideoTitle = activeVideoTitle,
                                onWatchVideoInApp = onWatchVideoInApp
                            )

                            when (remedialVideosState) {
                                is RemedialVideosUiState.Idle -> {
                                    OutlinedButton(
                                        onClick = onFetchRemedialVideos,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("fetch_remedial_videos_button")
                                    ) {
                                        Text("Struggling? Get Remedial Videos (Fresh Angle)")
                                    }
                                }
                                is RemedialVideosUiState.Loading -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp))
                                        Text(
                                            text = "Finding targeted remedial videos...",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                                is RemedialVideosUiState.Ready -> {
                                    CuratedVideosSection(
                                        heading = "Targeted Remedial Videos (Fresh Angle)",
                                        videos = remedialVideosState.videos,
                                        activeVideoTitle = activeVideoTitle,
                                        onWatchInApp = onWatchVideoInApp
                                    )
                                }
                                is RemedialVideosUiState.Error -> {
                                    ErrorBanner(message = remedialVideosState.message)
                                }
                            }

                            Button(
                                onClick = onCompleteConceptAndQuiz,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("complete_concept_take_quiz_button")
                            ) {
                                Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Complete Concept & Take ${progressivePlan.questionCount}-Q Quiz")
                            }
                            OutlinedButton(
                                onClick = { onGenerateLesson(true) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Adapt Explanation to ${teachingMode.shortLabel}")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonSections(
    lesson: LessonContent,
    activeVideoTitle: String?,
    onWatchVideoInApp: (CuratedVideoResource) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (lesson.objectives.isNotEmpty()) {
            LessonBlock(
                heading = "Learning Objectives",
                body = lesson.objectives.joinToString("\n") { "• $it" }
            )
        }
        LessonBlock("Introduction", lesson.introduction)
        LessonBlock("First-Principles Explanation", lesson.firstPrinciples)
        LessonBlock("Worked Step-by-Step Example", lesson.stepByStepExample)
        LessonBlock("Real-World Application", lesson.realWorldApplication)
        if (lesson.commonMistakes.isNotEmpty()) {
            LessonBlock(
                heading = "Common Mistakes to Avoid",
                body = lesson.commonMistakes.joinToString("\n") { "• $it" }
            )
        }
        LessonBlock("Summary", lesson.summary)
        if (lesson.curatedVideos.isNotEmpty()) {
            CuratedVideosSection(
                heading = "Curated Educational Videos",
                videos = lesson.curatedVideos,
                activeVideoTitle = activeVideoTitle,
                onWatchInApp = onWatchVideoInApp
            )
        }
    }
}

@Composable
private fun LessonBlock(heading: String, body: String) {
    if (body.isBlank()) return
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = heading,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
