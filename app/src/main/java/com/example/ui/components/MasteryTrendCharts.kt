package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.UiState
import com.example.domain.MasteryEngine
import com.example.model.AssessmentAttempt
import com.example.model.JourneyMode
import com.example.model.LearningJourney
import com.example.model.MasteryState
import com.example.model.RoadmapTopic
import com.example.ui.theme.MasteryLearningColor
import com.example.ui.theme.MasteryMasteredColor
import com.example.ui.theme.MasteryNotStartedColor
import com.example.ui.theme.MasteryPractisingColor
import com.example.ui.theme.MasteryProvisionalColor
import com.example.ui.theme.MasteryRevisionColor
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.roundToInt

private enum class LearningTrendMode(val label: String) {
    ACCURACY_TREND("Assessment Trend"),
    RETENTION_FORECAST("7-Day Retention")
}

private data class TrendPoint(
    val label: String,
    val valuePercent: Int,
    val title: String,
    val badgeText: String,
    val detail: String
)

private data class MasteryDonutSlice(
    val state: MasteryState,
    val count: Int,
    val color: Color
)

private fun masteryStateColor(state: MasteryState): Color = when (state) {
    MasteryState.MASTERED -> MasteryMasteredColor
    MasteryState.PROVISIONAL_MASTERY -> MasteryProvisionalColor
    MasteryState.PRACTISING -> MasteryPractisingColor
    MasteryState.LEARNING -> MasteryLearningColor
    MasteryState.NEEDS_REVISION -> MasteryRevisionColor
    MasteryState.NOT_STARTED -> MasteryNotStartedColor
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MasteryAnalyticsSection(
    journeys: List<LearningJourney>,
    topicsByJourney: Map<String, List<RoadmapTopic>>,
    attemptsState: UiState<List<AssessmentAttempt>>,
    onOpenWorkspace: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedJourneyId by remember(journeys.map { it.id }) { mutableStateOf<String?>(null) }
    var trendMode by remember { mutableStateOf(LearningTrendMode.ACCURACY_TREND) }
    var highlightedState by remember { mutableStateOf<MasteryState?>(null) }

    val attempts = (attemptsState as? UiState.Success)?.data.orEmpty()

    val filteredJourneys = remember(journeys, selectedJourneyId) {
        if (selectedJourneyId == null) journeys else journeys.filter { it.id == selectedJourneyId }
    }
    val filteredTopics = remember(filteredJourneys, topicsByJourney) {
        filteredJourneys.flatMap { topicsByJourney[it.id].orEmpty() }
    }
    val filteredAttempts = remember(attempts, selectedJourneyId) {
        attempts
            .filter { selectedJourneyId == null || it.journeyId == selectedJourneyId }
            .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
    }

    val overallMasteryPct = remember(filteredJourneys, filteredTopics) {
        if (filteredTopics.isNotEmpty()) {
            MasteryEngine.computeJourneyMasteryPercent(filteredTopics)
        } else if (filteredJourneys.isNotEmpty()) {
            filteredJourneys.map { it.masteryPercent.toInt() }.average().roundToInt()
        } else {
            0
        }
    }

    val avgRetentionPct = remember(filteredTopics) {
        val active = filteredTopics.filter { it.masteryEnum != MasteryState.NOT_STARTED }
        if (active.isEmpty()) 0
        else active.map { MasteryEngine.predictRetentionPercent(it) }.average().roundToInt()
    }

    val avgAccuracyPct = remember(filteredAttempts) {
        if (filteredAttempts.isEmpty()) null
        else filteredAttempts.map { it.accuracyPercent.toInt() }.average().roundToInt()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("mastery_analytics_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Subject filter chips when user has multiple subjects/exams
        if (journeys.size > 1) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedJourneyId == null,
                    onClick = { selectedJourneyId = null },
                    label = { Text("All Subjects (${journeys.size})") },
                    modifier = Modifier.testTag("subject_filter_all")
                )
                journeys.forEach { journey ->
                    FilterChip(
                        selected = selectedJourneyId == journey.id,
                        onClick = {
                            selectedJourneyId = if (selectedJourneyId == journey.id) null else journey.id
                        },
                        label = {
                            Text(
                                text = journey.subjectOrExam.ifBlank { journey.title },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("subject_filter_${journey.id}")
                    )
                }
            }
        }

        // 3-column Scholarly KPI Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnalyticsKpiPill(
                label = "Mastery",
                value = "$overallMasteryPct%",
                caption = "${filteredTopics.count { it.masteryEnum == MasteryState.MASTERED }}/${filteredTopics.size} mastered",
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            AnalyticsKpiPill(
                label = "Retention",
                value = if (avgRetentionPct > 0) "$avgRetentionPct%" else "—",
                caption = "${filteredTopics.count { it.masteryEnum != MasteryState.NOT_STARTED }} active",
                accentColor = MasteryProvisionalColor,
                modifier = Modifier.weight(1f)
            )
            AnalyticsKpiPill(
                label = "Avg Accuracy",
                value = avgAccuracyPct?.let { "$it%" } ?: "—",
                caption = "${filteredAttempts.size} check(s)",
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f)
            )
        }

        // Card 1: Subject Mastery Progress (D3 Stacked Horizontal Bars + Segmented Donut)
        PaperCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DonutLarge,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Subject Mastery Composition",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Tap a subject bar or ring slice to inspect mastery depth",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                val slices = remember(filteredTopics) {
                    listOf(
                        MasteryState.MASTERED,
                        MasteryState.PROVISIONAL_MASTERY,
                        MasteryState.PRACTISING,
                        MasteryState.LEARNING,
                        MasteryState.NEEDS_REVISION,
                        MasteryState.NOT_STARTED
                    ).map { state ->
                        MasteryDonutSlice(
                            state = state,
                            count = filteredTopics.count { it.masteryEnum == state },
                            color = masteryStateColor(state)
                        )
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isWide = maxWidth >= 660.dp
                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            SubjectStackedBarsList(
                                journeys = journeys,
                                topicsByJourney = topicsByJourney,
                                selectedJourneyId = selectedJourneyId,
                                onSelectJourney = { id ->
                                    selectedJourneyId = if (selectedJourneyId == id) null else id
                                },
                                onOpenWorkspace = onOpenWorkspace,
                                modifier = Modifier.weight(1.25f)
                            )
                            MasteryStateDonutBlock(
                                slices = slices,
                                overallMasteryPct = overallMasteryPct,
                                highlightedState = highlightedState,
                                onSelectState = { state ->
                                    highlightedState = if (highlightedState == state) null else state
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            SubjectStackedBarsList(
                                journeys = journeys,
                                topicsByJourney = topicsByJourney,
                                selectedJourneyId = selectedJourneyId,
                                onSelectJourney = { id ->
                                    selectedJourneyId = if (selectedJourneyId == id) null else id
                                },
                                onOpenWorkspace = onOpenWorkspace,
                                modifier = Modifier.fillMaxWidth()
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            MasteryStateDonutBlock(
                                slices = slices,
                                overallMasteryPct = overallMasteryPct,
                                highlightedState = highlightedState,
                                onSelectState = { state ->
                                    highlightedState = if (highlightedState == state) null else state
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // Card 2: D3-Inspired Smooth Area Learning Trends Chart
        val dateFormat = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
        val trendPoints = remember(trendMode, filteredAttempts, filteredTopics) {
            when (trendMode) {
                LearningTrendMode.ACCURACY_TREND -> {
                    filteredAttempts.takeLast(14).mapIndexed { index, attempt ->
                        val dateLabel = attempt.createdAt?.toDate()?.let { dateFormat.format(it) }
                            ?: "#${index + 1}"
                        TrendPoint(
                            label = dateLabel,
                            valuePercent = attempt.accuracyPercent.toInt().coerceIn(0, 100),
                            title = attempt.topicTitle.ifBlank { attempt.journeyTitle },
                            badgeText = "${attempt.accuracyPercent}% • ${attempt.assessmentTypeEnum.label}",
                            detail = "${attempt.journeyTitle} • Score ${String.format(Locale.US, "%.1f", attempt.score)}/${attempt.maxScore.toInt()} • ${attempt.timeSpentSeconds}s"
                        )
                    }
                }
                LearningTrendMode.RETENTION_FORECAST -> {
                    val activeTopics = filteredTopics.filter { it.masteryEnum != MasteryState.NOT_STARTED }
                    if (activeTopics.isEmpty()) {
                        emptyList()
                    } else {
                        val nowMs = System.currentTimeMillis()
                        (0..6).map { dayOffset ->
                            val targetMs = nowMs + dayOffset * 86_400_000L
                            val avgRet = activeTopics
                                .map { MasteryEngine.predictRetentionPercent(it, targetMs) }
                                .average()
                                .roundToInt()
                                .coerceIn(0, 100)
                            val dueCount = activeTopics.count {
                                MasteryEngine.isDueForRetentionCheck(it, targetMs)
                            }
                            TrendPoint(
                                label = if (dayOffset == 0) "Today" else "+${dayOffset}d",
                                valuePercent = avgRet,
                                title = if (dayOffset == 0) "Current Portfolio Retention" else "Day +$dayOffset Memory Forecast",
                                badgeText = "$avgRet% Retention",
                                detail = if (dueCount > 0) {
                                    "$dueCount topic(s) due for spaced review across ${activeTopics.size} active"
                                } else {
                                    "All ${activeTopics.size} active topics inside optimal retention window"
                                }
                            )
                        }
                    }
                }
            }
        }

        PaperCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (trendMode == LearningTrendMode.ACCURACY_TREND) {
                                Icons.Rounded.ShowChart
                            } else {
                                Icons.Rounded.AutoGraph
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Learning Trends & Memory Curve",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (trendMode == LearningTrendMode.ACCURACY_TREND) {
                                    "Chronological accuracy across checks & timed mocks"
                                } else {
                                    "Exponential memory decay forecast over next 7 days"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LearningTrendMode.entries.forEach { mode ->
                        FilterChip(
                            selected = trendMode == mode,
                            onClick = { trendMode = mode },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag(
                                if (mode == LearningTrendMode.ACCURACY_TREND) {
                                    "trend_mode_accuracy"
                                } else {
                                    "trend_mode_retention"
                                }
                            )
                        )
                    }
                }

                if (attemptsState is UiState.Loading && trendMode == LearningTrendMode.ACCURACY_TREND) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Loading assessment trend...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (trendPoints.isEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (trendMode == LearningTrendMode.ACCURACY_TREND) {
                                    "No assessment points plotted yet"
                                } else {
                                    "No active topics for retention forecast yet"
                                },
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (trendMode == LearningTrendMode.ACCURACY_TREND) {
                                    "Complete a Mastery Check, Retention Drill, or Timed Mock to plot your learning curve here."
                                } else {
                                    "Mark or practice a roadmap topic to visualize your 7-day memory retention trajectory."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    D3SmoothAreaTrendChart(
                        points = trendPoints,
                        lineColor = if (trendMode == LearningTrendMode.ACCURACY_TREND) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MasteryProvisionalColor
                        },
                        targetThresholdPercent = 80
                    )
                }
            }
        }
    }
}

@Composable
private fun AnalyticsKpiPill(
    label: String,
    value: String,
    caption: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    PaperCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SubjectStackedBarsList(
    journeys: List<LearningJourney>,
    topicsByJourney: Map<String, List<RoadmapTopic>>,
    selectedJourneyId: String?,
    onSelectJourney: (String) -> Unit,
    onOpenWorkspace: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val barProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "subjectStackedBars"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val readinessMarkerColor = MaterialTheme.colorScheme.onSurface

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        journeys.forEach { journey ->
            val topics = topicsByJourney[journey.id].orEmpty()
            val isSelected = selectedJourneyId == journey.id
            val totalCount = topics.size.takeIf { it > 0 } ?: journey.totalTopics.toInt().coerceAtLeast(1)
            val segments = if (topics.isNotEmpty()) {
                listOf(
                    MasteryState.MASTERED,
                    MasteryState.PROVISIONAL_MASTERY,
                    MasteryState.PRACTISING,
                    MasteryState.LEARNING,
                    MasteryState.NEEDS_REVISION,
                    MasteryState.NOT_STARTED
                ).map { st ->
                    topics.count { it.masteryEnum == st } to masteryStateColor(st)
                }.filter { it.first > 0 }
            } else {
                val mastered = journey.masteredTopics.toInt().coerceIn(0, totalCount)
                val remaining = (totalCount - mastered).coerceAtLeast(0)
                listOf(
                    mastered to MasteryMasteredColor,
                    remaining to MasteryNotStartedColor
                ).filter { it.first > 0 }
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                } else {
                    Color.Transparent
                },
                border = if (isSelected) {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable { onSelectJourney(journey.id) }
                    .testTag("subject_bar_${journey.id}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = journey.subjectOrExam.ifBlank { journey.title },
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (journey.modeEnum == JourneyMode.EXAM) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                            ) {
                                Text(
                                    text = if (journey.modeEnum == JourneyMode.EXAM) "Exam" else "Subject",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (journey.modeEnum == JourneyMode.EXAM) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${journey.masteryPercent}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(
                                onClick = { onOpenWorkspace(journey.id) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = "Open ${journey.title}",
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .semantics {
                                contentDescription = "${journey.subjectOrExam} mastery ${journey.masteryPercent} percent"
                            }
                    ) {
                        val barRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        drawRoundRect(
                            color = trackColor,
                            size = size,
                            cornerRadius = barRadius
                        )
                        clipRect(right = size.width * barProgress) {
                            var cursorX = 0f
                            val gapPx = 2.dp.toPx()
                            val activeCount = segments.size
                            val totalGap = (activeCount - 1).coerceAtLeast(0) * gapPx
                            val usableWidth = (size.width - totalGap).coerceAtLeast(0f)

                            segments.forEachIndexed { idx, (count, color) ->
                                val segWidth = usableWidth * (count.toFloat() / totalCount.toFloat())
                                if (segWidth > 0f) {
                                    drawRoundRect(
                                        color = color,
                                        topLeft = Offset(cursorX, 0f),
                                        size = Size(segWidth, size.height),
                                        cornerRadius = if (activeCount == 1) barRadius else CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                    )
                                    cursorX += segWidth + if (idx < activeCount - 1) gapPx else 0f
                                }
                            }
                        }

                        // D3-style vertical readiness indicator tick
                        val readinessFraction = (journey.readinessScore.coerceIn(0L, 100L) / 100f)
                        if (readinessFraction > 0f) {
                            val markerX = (size.width * readinessFraction).coerceIn(2.dp.toPx(), size.width - 2.dp.toPx())
                            drawLine(
                                color = readinessMarkerColor.copy(alpha = 0.75f),
                                start = Offset(markerX, -2.dp.toPx()),
                                end = Offset(markerX, size.height + 2.dp.toPx()),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val masteredCount = if (topics.isNotEmpty()) {
                            topics.count { it.masteryEnum == MasteryState.MASTERED }
                        } else {
                            journey.masteredTopics.toInt()
                        }
                        Text(
                            text = "$masteredCount/$totalCount topics mastered",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Readiness ${journey.readinessScore}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MasteryStateDonutBlock(
    slices: List<MasteryDonutSlice>,
    overallMasteryPct: Int,
    highlightedState: MasteryState?,
    onSelectState: (MasteryState) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalTopics = slices.sumOf { it.count }
    val sweepAnim = remember(slices) { Animatable(0f) }
    LaunchedEffect(slices) {
        sweepAnim.snapTo(0f)
        sweepAnim.animateTo(1f, animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing))
    }

    val nonZeroSlices = remember(slices) { slices.filter { it.count > 0 } }
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val activeSlice = highlightedState?.let { sel -> slices.firstOrNull { it.state == sel } }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(164.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .size(156.dp)
                    .testTag("mastery_donut_canvas")
                    .pointerInput(nonZeroSlices, totalTopics) {
                        detectTapGestures { offset ->
                            if (totalTopics <= 0 || nonZeroSlices.isEmpty()) return@detectTapGestures
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val dx = offset.x - center.x
                            val dy = offset.y - center.y
                            var angle = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat()
                            angle = (angle + 90f + 360f) % 360f
                            var start = 0f
                            nonZeroSlices.forEach { slice ->
                                val sweep = (slice.count.toFloat() / totalTopics.toFloat()) * 360f
                                if (angle >= start && angle <= start + sweep) {
                                    onSelectState(slice.state)
                                    return@detectTapGestures
                                }
                                start += sweep
                            }
                        }
                    }
            ) {
                val baseStroke = 20.dp.toPx()
                val pad = 16.dp.toPx()
                val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                val topLeft = Offset(pad, pad)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = baseStroke)
                )

                if (totalTopics > 0 && nonZeroSlices.isNotEmpty()) {
                    val padAngle = if (nonZeroSlices.size > 1) 4f else 0f
                    var currentStart = -90f
                    val maxSweep = 360f * sweepAnim.value

                    nonZeroSlices.forEach { slice ->
                        val fullSweep = (slice.count.toFloat() / totalTopics.toFloat()) * 360f
                        val drawnSweep = (fullSweep - padAngle).coerceAtLeast(1f) * sweepAnim.value
                        val isFocused = highlightedState == slice.state
                        val strokeWidth = if (isFocused) baseStroke + 6.dp.toPx() else baseStroke
                        drawArc(
                            color = if (highlightedState == null || isFocused) slice.color else slice.color.copy(alpha = 0.35f),
                            startAngle = currentStart + padAngle / 2f,
                            sweepAngle = drawnSweep.coerceAtMost(maxSweep),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                        currentStart += fullSweep
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (activeSlice != null && totalTopics > 0) {
                    val sharePct = ((activeSlice.count.toFloat() / totalTopics) * 100f).roundToInt()
                    Text(
                        text = "$sharePct%",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = activeSlice.color
                    )
                    Text(
                        text = "${activeSlice.state.label} (${activeSlice.count})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = "$overallMasteryPct%",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "$totalTopics topics",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Compact Interactive Legend
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            slices.filter { it.count > 0 || it.state == MasteryState.MASTERED || it.state == MasteryState.NEEDS_REVISION }
                .forEach { slice ->
                    val selected = highlightedState == slice.state
                    Surface(
                        onClick = { onSelectState(slice.state) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) {
                            slice.color.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) slice.color else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.heightIn(min = 32.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(slice.color)
                            )
                            Text(
                                text = "${slice.state.label} ${slice.count}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
        }
    }
}

@Composable
private fun D3SmoothAreaTrendChart(
    points: List<TrendPoint>,
    lineColor: Color,
    targetThresholdPercent: Int = 80
) {
    var selectedIndex by remember(points) { mutableIntStateOf(points.lastIndex.coerceAtLeast(0)) }
    val drawProgress = remember(points) { Animatable(0f) }
    LaunchedEffect(points) {
        drawProgress.snapTo(0f)
        drawProgress.animateTo(1f, animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing))
    }

    val textMeasurer = rememberTextMeasurer()
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val axisLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val surfaceColor = MaterialTheme.colorScheme.surface
    val targetLineColor = MaterialTheme.colorScheme.secondary

    val activePoint = points.getOrNull(selectedIndex.coerceIn(0, points.lastIndex))

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // D3-style Floating Inspection Banner for selected point
        if (activePoint != null) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activePoint.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${activePoint.label} • ${activePoint.detail}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = lineColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, lineColor.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = activePoint.badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = lineColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        val axisStyle = TextStyle(
            fontSize = 10.sp,
            color = axisLabelColor,
            fontWeight = FontWeight.Medium
        )

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .testTag("learning_trend_canvas")
                .semantics {
                    contentDescription = "Learning trends chart with ${points.size} points"
                }
                .pointerInput(points) {
                    if (points.isEmpty()) return@pointerInput
                    fun updateSelection(tapX: Float) {
                        val leftPad = 36.dp.toPx()
                        val rightPad = 14.dp.toPx()
                        val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                        if (points.size == 1) {
                            selectedIndex = 0
                            return
                        }
                        val stepX = plotW / (points.size - 1)
                        val nearest = ((tapX - leftPad) / stepX).roundToInt().coerceIn(0, points.lastIndex)
                        selectedIndex = nearest
                    }
                    detectTapGestures { offset -> updateSelection(offset.x) }
                }
                .pointerInput(points) {
                    if (points.size <= 1) return@pointerInput
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val leftPad = 36.dp.toPx()
                        val rightPad = 14.dp.toPx()
                        val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                        val stepX = plotW / (points.size - 1)
                        val nearest = ((change.position.x - leftPad) / stepX).roundToInt().coerceIn(0, points.lastIndex)
                        selectedIndex = nearest
                    }
                }
        ) {
            val leftPad = 36.dp.toPx()
            val rightPad = 14.dp.toPx()
            val topPad = 14.dp.toPx()
            val bottomPad = 28.dp.toPx()

            val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
            val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()), 0f)

            // Y-axis reference gridlines (0%, 25%, 50%, 75%, 100%)
            listOf(0, 25, 50, 75, 100).forEach { pct ->
                val y = topPad + plotH * (1f - pct / 100f)
                drawLine(
                    color = gridColor.copy(alpha = 0.65f),
                    start = Offset(leftPad, y),
                    end = Offset(leftPad + plotW, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = if (pct == 0) null else dashEffect
                )
                val measured = textMeasurer.measure("$pct%", axisStyle)
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(
                        x = (leftPad - measured.size.width - 6.dp.toPx()).coerceAtLeast(0f),
                        y = y - measured.size.height / 2f
                    )
                )
            }

            // Target Mastery Threshold Line (80%)
            val targetY = topPad + plotH * (1f - targetThresholdPercent / 100f)
            drawLine(
                color = targetLineColor.copy(alpha = 0.7f),
                start = Offset(leftPad, targetY),
                end = Offset(leftPad + plotW, targetY),
                strokeWidth = 1.4.dp.toPx(),
                pathEffect = dashEffect
            )

            // Compute coordinates
            val coords = points.mapIndexed { idx, pt ->
                val x = if (points.size == 1) {
                    leftPad + plotW / 2f
                } else {
                    leftPad + (idx.toFloat() / (points.size - 1)) * plotW
                }
                val y = topPad + plotH * (1f - pt.valuePercent.coerceIn(0, 100) / 100f)
                Offset(x, y)
            }

            // Smooth cubic Bezier path (Catmull-Rom / midpoint control points)
            if (coords.size >= 2) {
                val strokePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 0 until coords.lastIndex) {
                        val p0 = coords[i]
                        val p1 = coords[i + 1]
                        val midX = (p0.x + p1.x) / 2f
                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                }

                val areaPath = Path().apply {
                    addPath(strokePath)
                    lineTo(coords.last().x, topPad + plotH)
                    lineTo(coords.first().x, topPad + plotH)
                    close()
                }

                clipRect(right = leftPad + plotW * drawProgress.value) {
                    drawPath(
                        path = areaPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                lineColor.copy(alpha = 0.28f),
                                lineColor.copy(alpha = 0.04f),
                                Color.Transparent
                            ),
                            startY = topPad,
                            endY = topPad + plotH
                        )
                    )
                    drawPath(
                        path = strokePath,
                        color = lineColor,
                        style = Stroke(
                            width = 2.8.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }

            // Vertical crosshair & focused point halo
            val focusIdx = selectedIndex.coerceIn(0, coords.lastIndex)
            val focusCoord = coords[focusIdx]
            drawLine(
                color = lineColor.copy(alpha = 0.45f),
                start = Offset(focusCoord.x, topPad),
                end = Offset(focusCoord.x, topPad + plotH),
                strokeWidth = 1.2.dp.toPx(),
                pathEffect = dashEffect
            )

            // Data point markers
            coords.forEachIndexed { idx, pt ->
                val isSelected = idx == focusIdx
                if (isSelected) {
                    drawCircle(
                        color = lineColor.copy(alpha = 0.2f),
                        radius = 10.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = surfaceColor,
                        radius = 6.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = lineColor,
                        radius = 4.2.dp.toPx(),
                        center = pt
                    )
                } else {
                    drawCircle(
                        color = surfaceColor,
                        radius = 4.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = lineColor,
                        radius = 2.6.dp.toPx(),
                        center = pt
                    )
                }
            }

            // X-axis tick labels (evenly sampled so labels never overlap)
            val labelIndices = when {
                points.size <= 5 -> points.indices.toList()
                else -> listOf(0, points.size / 3, (points.size * 2) / 3, points.lastIndex).distinct()
            }
            labelIndices.forEach { idx ->
                val labelText = points[idx].label
                val measured = textMeasurer.measure(labelText, axisStyle)
                val rawX = coords[idx].x - measured.size.width / 2f
                val clampedX = rawX.coerceIn(leftPad, (leftPad + plotW - measured.size.width).coerceAtLeast(leftPad))
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(
                        x = clampedX,
                        y = topPad + plotH + 8.dp.toPx()
                    )
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 14.dp, height = 3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(lineColor)
                )
                Text(
                    text = "Tap or drag chart to inspect points",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 12.dp, height = 2.dp)
                        .background(targetLineColor)
                )
                Text(
                    text = "80% Mastery Target",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
