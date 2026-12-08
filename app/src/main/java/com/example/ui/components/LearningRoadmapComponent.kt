package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.domain.MasteryEngine
import com.example.model.LearningJourney
import com.example.model.MasteryState
import com.example.model.RoadmapTopic

enum class RoadmapFilter(val label: String) {
    ALL("All"),
    REMAINING("Remaining"),
    COMPLETED("Completed")
}

@Composable
fun LearningRoadmapTimeline(
    journey: LearningJourney?,
    topicsState: UiState<List<RoadmapTopic>>,
    activeTopicId: String?,
    updatingTopicId: String?,
    onSelectTopic: (RoadmapTopic) -> Unit,
    onToggleCompleted: (RoadmapTopic) -> Unit,
    onUpdateStatus: (RoadmapTopic, MasteryState) -> Unit,
    onAskAiRoadmap: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf(RoadmapFilter.ALL) }
    var expandedTopicId by remember(activeTopicId) { mutableStateOf(activeTopicId) }

    when (topicsState) {
        is UiState.Loading -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(modifier = modifier.padding(16.dp)) {
                ErrorBanner(message = topicsState.message)
            }
        }
        is UiState.Success -> {
            val allTopics = topicsState.data.sortedBy { it.orderIndex }
            if (allTopics.isEmpty()) {
                Box(modifier = modifier.padding(16.dp)) {
                    EmptyStateCard(
                        icon = Icons.Rounded.MenuBook,
                        title = "No roadmap steps yet",
                        subtitle = "Generate a learning path to view your step-by-step milestones."
                    )
                }
                return
            }

            val filteredTopics = remember(allTopics, filter) {
                when (filter) {
                    RoadmapFilter.ALL -> allTopics
                    RoadmapFilter.REMAINING -> allTopics.filter {
                        it.masteryEnum != MasteryState.MASTERED
                    }
                    RoadmapFilter.COMPLETED -> allTopics.filter {
                        it.masteryEnum == MasteryState.MASTERED ||
                            it.masteryEnum == MasteryState.PROVISIONAL_MASTERY
                    }
                }
            }
            val globalIndexMap = remember(allTopics) {
                allTopics.mapIndexed { index, topic -> topic.id to (index + 1) }.toMap()
            }
            val grouped = remember(filteredTopics) {
                filteredTopics.groupBy { it.chapterIndex to it.chapterTitle }
            }

            LazyColumn(
                modifier = modifier,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item(key = "roadmap_summary_header") {
                    RoadmapProgressSummaryCard(
                        subjectTitle = journey?.subjectOrExam ?: journey?.title ?: "Learning Roadmap",
                        levelLabel = journey?.currentLevel.orEmpty(),
                        allTopics = allTopics,
                        selectedFilter = filter,
                        onSelectFilter = { filter = it },
                        onAskAiRoadmap = onAskAiRoadmap,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                item(key = "course_attention_quote_highlight") {
                    AttentionQuoteHighlightCard(
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }

                if (filteredTopics.isEmpty()) {
                    item(key = "filtered_empty") {
                        PaperCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (filter == RoadmapFilter.COMPLETED) {
                                        "No completed steps yet"
                                    } else {
                                        "All roadmap steps completed!"
                                    },
                                    style = MaterialTheme.typography.titleMedium
                                )
                                TextButton(onClick = { filter = RoadmapFilter.ALL }) {
                                    Text("Show All Steps")
                                }
                            }
                        }
                    }
                } else {
                    grouped.forEach { (chapterKey, chapterTopics) ->
                        val chapterAllTopics = allTopics.filter { it.chapterIndex == chapterKey.first }
                        val chapterCompleted = chapterAllTopics.count {
                            it.masteryEnum == MasteryState.MASTERED
                        }
                        item(key = "chapter_${chapterKey.first}") {
                            ChapterMilestoneHeader(
                                chapterNumber = chapterKey.first.toInt() + 1,
                                chapterTitle = chapterKey.second,
                                completedCount = chapterCompleted,
                                totalCount = chapterAllTopics.size,
                                modifier = Modifier.padding(top = 8.dp, bottom = 6.dp)
                            )
                        }

                        items(
                            count = chapterTopics.size,
                            key = { idx -> chapterTopics[idx].id }
                        ) { idx ->
                            val topic = chapterTopics[idx]
                            val stepNum = globalIndexMap[topic.id] ?: (idx + 1)
                            val prevCompleted = idx > 0 &&
                                chapterTopics[idx - 1].masteryEnum == MasteryState.MASTERED

                            RoadmapStepTimelineNode(
                                stepNumber = stepNum,
                                topic = topic,
                                allTopics = allTopics,
                                isSelected = topic.id == activeTopicId,
                                isExpanded = expandedTopicId == topic.id,
                                isUpdating = updatingTopicId == topic.id,
                                showTopConnector = idx > 0,
                                showBottomConnector = idx < chapterTopics.lastIndex,
                                topConnectorActive = prevCompleted,
                                onToggleExpand = {
                                    expandedTopicId = if (expandedTopicId == topic.id) null else topic.id
                                },
                                onToggleCompleted = { onToggleCompleted(topic) },
                                onUpdateStatus = { newState -> onUpdateStatus(topic, newState) },
                                onStudyStep = { onSelectTopic(topic) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmbeddedSubjectRoadmapSection(
    journeys: List<LearningJourney>,
    selectedJourneyId: String?,
    topicsByJourney: Map<String, List<RoadmapTopic>>,
    updatingTopicId: String?,
    onSelectJourney: (String) -> Unit,
    onToggleStepStatus: (String, RoadmapTopic, MasteryState) -> Unit,
    onOpenWorkspace: (String, String?) -> Unit,
    onAskAiRoadmap: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (journeys.isEmpty()) return
    val chosenJourney = journeys.firstOrNull { it.id == selectedJourneyId } ?: journeys.first()
    val topics = topicsByJourney[chosenJourney.id].orEmpty().sortedBy { it.orderIndex }

    var showAllSteps by remember(chosenJourney.id) { mutableStateOf(false) }
    var expandedTopicId by remember(chosenJourney.id) { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (journeys.size > 1) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("roadmap_subject_selector")
            ) {
                items(journeys, key = { it.id }) { journey ->
                    FilterChip(
                        selected = journey.id == chosenJourney.id,
                        onClick = { onSelectJourney(journey.id) },
                        label = {
                            Text(
                                text = journey.subjectOrExam.ifBlank { journey.title },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("subject_chip_${journey.id}")
                    )
                }
            }
        }

        PaperCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("embedded_subject_roadmap_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RoadmapProgressSummaryHeader(
                    subjectTitle = chosenJourney.subjectOrExam.ifBlank { chosenJourney.title },
                    levelLabel = chosenJourney.currentLevel,
                    allTopics = topics,
                    trailingAction = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (onAskAiRoadmap != null) {
                                TextButton(
                                    onClick = { onAskAiRoadmap(chosenJourney.id) },
                                    modifier = Modifier.testTag("roadmap_ask_ai_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Ask AI")
                                }
                            }
                            TextButton(
                                onClick = { onOpenWorkspace(chosenJourney.id, chosenJourney.activeTopicId.ifBlank { null }) },
                                modifier = Modifier.testTag("roadmap_open_workspace_button")
                            ) {
                                Text("Tutor")
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                )

                if (topics.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(
                            text = "Syncing roadmap steps from Firestore...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    val visibleTopics = if (showAllSteps || topics.size <= 4) topics else topics.take(4)
                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        visibleTopics.forEachIndexed { idx, topic ->
                            val prevCompleted = idx > 0 &&
                                visibleTopics[idx - 1].masteryEnum == MasteryState.MASTERED
                            RoadmapStepTimelineNode(
                                stepNumber = idx + 1,
                                topic = topic,
                                allTopics = topics,
                                isSelected = topic.id == chosenJourney.activeTopicId,
                                isExpanded = expandedTopicId == topic.id,
                                isUpdating = updatingTopicId == topic.id,
                                showTopConnector = idx > 0,
                                showBottomConnector = idx < visibleTopics.lastIndex,
                                topConnectorActive = prevCompleted,
                                onToggleExpand = {
                                    expandedTopicId = if (expandedTopicId == topic.id) null else topic.id
                                },
                                onToggleCompleted = {
                                    val nextState = if (topic.masteryEnum == MasteryState.MASTERED) {
                                        MasteryState.NOT_STARTED
                                    } else {
                                        MasteryState.MASTERED
                                    }
                                    onToggleStepStatus(chosenJourney.id, topic, nextState)
                                },
                                onUpdateStatus = { newState ->
                                    onToggleStepStatus(chosenJourney.id, topic, newState)
                                },
                                onStudyStep = { onOpenWorkspace(chosenJourney.id, topic.id) }
                            )
                        }
                    }

                    if (topics.size > 4) {
                        OutlinedButton(
                            onClick = { showAllSteps = !showAllSteps },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("roadmap_toggle_all_steps_button")
                        ) {
                            Icon(
                                imageVector = if (showAllSteps) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (showAllSteps) {
                                    "Show Fewer Steps"
                                } else {
                                    "Show All ${topics.size} Steps"
                                }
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
private fun RoadmapProgressSummaryCard(
    subjectTitle: String,
    levelLabel: String,
    allTopics: List<RoadmapTopic>,
    selectedFilter: RoadmapFilter,
    onSelectFilter: (RoadmapFilter) -> Unit,
    onAskAiRoadmap: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val completedCount = allTopics.count { it.masteryEnum == MasteryState.MASTERED }
    val remainingCount = allTopics.size - completedCount

    PaperCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RoadmapProgressSummaryHeader(
                subjectTitle = subjectTitle,
                levelLabel = levelLabel,
                allTopics = allTopics
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RoadmapFilter.entries.forEach { option ->
                    val count = when (option) {
                        RoadmapFilter.ALL -> allTopics.size
                        RoadmapFilter.REMAINING -> remainingCount
                        RoadmapFilter.COMPLETED -> completedCount
                    }
                    FilterChip(
                        selected = selectedFilter == option,
                        onClick = { onSelectFilter(option) },
                        label = { Text("${option.label} ($count)") },
                        modifier = Modifier.testTag("roadmap_filter_${option.name.lowercase()}")
                    )
                }
            }

            if (onAskAiRoadmap != null) {
                FilledTonalButton(
                    onClick = onAskAiRoadmap,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("roadmap_ask_ai_coach_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Ask AI about this Roadmap")
                }
            }
        }
    }
}

@Composable
private fun RoadmapProgressSummaryHeader(
    subjectTitle: String,
    levelLabel: String,
    allTopics: List<RoadmapTopic>,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val totalCount = allTopics.size
    val completedCount = allTopics.count { it.masteryEnum == MasteryState.MASTERED }
    val remainingMinutes = allTopics
        .filter { it.masteryEnum != MasteryState.MASTERED }
        .sumOf { it.estimatedMinutes }
    val completionFraction = if (totalCount == 0) 0f else completedCount.toFloat() / totalCount.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = completionFraction.coerceIn(0f, 1f),
        animationSpec = spring(),
        label = "roadmapCompletionProgress"
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = subjectTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (levelLabel.isNotBlank()) {
                        Text(
                            text = levelLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = "Synced with Firestore",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Firestore Synced",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (trailingAction != null) {
                trailingAction()
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$completedCount of $totalCount steps completed",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (totalCount > 0) {
                Text(
                    text = if (remainingMinutes > 0L) "~$remainingMinutes min left" else "Complete!",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
private fun ChapterMilestoneHeader(
    chapterNumber: Int,
    chapterTitle: String,
    completedCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "CHAPTER $chapterNumber • ${chapterTitle.uppercase()}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (completedCount == totalCount && totalCount > 0) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            }
        ) {
            Text(
                text = "$completedCount/$totalCount",
                style = MaterialTheme.typography.labelSmall,
                color = if (completedCount == totalCount && totalCount > 0) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoadmapStepTimelineNode(
    stepNumber: Int,
    topic: RoadmapTopic,
    allTopics: List<RoadmapTopic>,
    isSelected: Boolean,
    isExpanded: Boolean,
    isUpdating: Boolean,
    showTopConnector: Boolean,
    showBottomConnector: Boolean,
    topConnectorActive: Boolean,
    onToggleExpand: () -> Unit,
    onToggleCompleted: () -> Unit,
    onUpdateStatus: (MasteryState) -> Unit,
    onStudyStep: () -> Unit
) {
    val state = topic.masteryEnum
    val isCompleted = state == MasteryState.MASTERED
    val isInProgress = state == MasteryState.LEARNING ||
        state == MasteryState.PRACTISING ||
        state == MasteryState.PROVISIONAL_MASTERY ||
        state == MasteryState.NEEDS_REVISION
    val prereqsMet = MasteryEngine.arePrerequisitesMet(topic, allTopics)
    val predictedRetention = MasteryEngine.predictRetentionPercent(topic)
    val isDue = MasteryEngine.isDueForRetentionCheck(topic)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        // Left timeline rail + interactive 48dp completion toggle circle
        Column(
            modifier = Modifier
                .width(48.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(14.dp)
                    .background(
                        if (!showTopConnector) {
                            MaterialTheme.colorScheme.background.copy(alpha = 0f)
                        } else if (topConnectorActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    )
            )

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(
                        enabled = !isUpdating,
                        role = Role.Checkbox,
                        onClick = onToggleCompleted
                    )
                    .semantics {
                        contentDescription = if (isCompleted) {
                            "Mark ${topic.title} as not started"
                        } else {
                            "Mark ${topic.title} as completed"
                        }
                    }
                    .testTag("step_complete_toggle_${topic.id}"),
                contentAlignment = Alignment.Center
            ) {
                val nodeFill = when {
                    isCompleted -> MaterialTheme.colorScheme.primary
                    isInProgress -> MaterialTheme.colorScheme.secondaryContainer
                    else -> MaterialTheme.colorScheme.surface
                }
                val nodeBorderColor = when {
                    isCompleted -> MaterialTheme.colorScheme.primary
                    isInProgress -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.outline
                }
                Surface(
                    shape = CircleShape,
                    color = nodeFill,
                    border = BorderStroke(1.5.dp, nodeBorderColor),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        when {
                            isUpdating -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = if (isCompleted) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                            }
                            isCompleted -> {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            else -> {
                                Text(
                                    text = stepNumber.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isInProgress) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .weight(1f)
                    .background(
                        if (!showBottomConnector) {
                            MaterialTheme.colorScheme.background.copy(alpha = 0f)
                        } else if (isCompleted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    )
            )
        }

        Spacer(Modifier.width(6.dp))

        // Right step details card
        PaperCard(
            onClick = onToggleExpand,
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 10.dp)
                .testTag("topic_card_${topic.id}"),
            containerColor = when {
                isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                isCompleted -> MaterialTheme.colorScheme.surfaceContainerLow
                else -> MaterialTheme.colorScheme.surface
            },
            borderColor = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "STEP ${stepNumber.toString().padStart(2, '0')}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        MasteryBadge(state = state)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${topic.estimatedMinutes}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = topic.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (isCompleted) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )

                if (topic.summary.isNotBlank()) {
                    Text(
                        text = topic.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (isExpanded) 6 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (topic.prerequisiteTitles.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (prereqsMet) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = if (prereqsMet) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = if (prereqsMet) {
                                "Ready • Prereqs met"
                            } else {
                                "Prereqs: ${topic.prerequisiteTitles.joinToString(", ")}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (prereqsMet) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (state != MasteryState.NOT_STARTED) {
                    val scheduleSuffix = if (topic.nextReviewAtMs > 0L) {
                        " • Next: ${MasteryEngine.formatNextReviewLabel(topic.nextReviewAtMs)}"
                    } else ""
                    RetentionMeter(
                        retentionPercent = predictedRetention,
                        label = if (isDue) {
                            "Review Due Today$scheduleSuffix"
                        } else {
                            "Retention$scheduleSuffix"
                        }
                    )
                }

                AnimatedVisibility(visible = isExpanded) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        if (topic.objectives.isNotEmpty()) {
                            HorizontalDivider()
                            Text(
                                text = "Learning Objectives",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            topic.objectives.forEach { objective ->
                                Text(
                                    text = "• $objective",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider()
                        Text(
                            text = "Track Completion Status",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                MasteryState.NOT_STARTED to "Not Started",
                                MasteryState.LEARNING to "In Progress",
                                MasteryState.NEEDS_REVISION to "Revise",
                                MasteryState.MASTERED to "Completed"
                            ).forEach { (statusOption, shortLabel) ->
                                val chipSelected = when (statusOption) {
                                    MasteryState.LEARNING -> state == MasteryState.LEARNING || state == MasteryState.PRACTISING
                                    MasteryState.MASTERED -> state == MasteryState.MASTERED || state == MasteryState.PROVISIONAL_MASTERY
                                    else -> state == statusOption
                                }
                                FilterChip(
                                    selected = chipSelected,
                                    enabled = !isUpdating,
                                    onClick = { onUpdateStatus(statusOption) },
                                    label = { Text(shortLabel) },
                                    modifier = Modifier.testTag("step_status_${topic.id}_${statusOption.name.lowercase()}")
                                )
                            }
                        }

                        Button(
                            onClick = onStudyStep,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("study_step_button_${topic.id}")
                        ) {
                            Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Open Lesson & AI Tutor")
                        }
                    }
                }
            }
        }
    }
}
