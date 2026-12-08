package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ResolvedYouTubeVideo
import com.example.data.YouTubeVideoResolver
import com.example.domain.MasteryEngine
import com.example.model.AssessmentType
import com.example.model.CharacterCast
import com.example.model.PostQuizComparisonReport
import com.example.model.ProgressiveQuizPlan
import com.example.model.QuestionFormat
import com.example.model.QuizModeKind
import com.example.model.RoadmapTopic
import com.example.model.WeakSpotTrend
import com.example.ui.components.AiDisclaimerBadge
import com.example.ui.components.CharacterReactionBanner
import com.example.ui.components.CuratedVideosSection
import com.example.ui.components.ErrorBanner
import com.example.ui.components.InAppYouTubePlayerCard
import com.example.ui.components.MasteryBadge
import com.example.ui.components.PaperCard
import com.example.ui.components.RetentionMeter
import com.example.ui.components.StreakMilestoneUnlockCard
import com.example.viewmodel.TopicQuizState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdaptiveQuizPane(
    topic: RoadmapTopic?,
    allTopics: List<RoadmapTopic>,
    progressivePlan: ProgressiveQuizPlan,
    quizState: TopicQuizState,
    onStartCheck: (AssessmentType) -> Unit,
    onStartMixedTest: (List<RoadmapTopic>, Int) -> Unit,
    onStartFinalAssessment25: () -> Unit,
    onGoToQuestion: (Int) -> Unit,
    onSelectAnswer: (Int, String) -> Unit,
    onRevealHint: (Int) -> Unit,
    onSubmit: () -> Unit,
    onReset: () -> Unit,
    onOpenMilestoneReward: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (topic == null && allTopics.isEmpty()) {
        Box(modifier = modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Text("Select a concept from your Roadmap to start an adaptive quiz.")
        }
        return
    }

    var activeRemedialVideo by remember(quizState) { mutableStateOf<ResolvedYouTubeVideo?>(null) }
    var isResolvingRemedialVideo by remember(quizState) { mutableStateOf(false) }
    val quizVideoScope = rememberCoroutineScope()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (topic != null) {
            item(key = "quiz_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = topic.title,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        MasteryBadge(state = topic.masteryEnum)
                    }
                    AiDisclaimerBadge()
                }
            }
        }

        when (quizState) {
            is TopicQuizState.Idle -> {
                item(key = "progressive_concept_quiz_card") {
                    ProgressiveConceptQuizCard(
                        topic = topic,
                        plan = progressivePlan,
                        onStartCheck = onStartCheck
                    )
                }

                item(key = "mixed_concepts_test_card") {
                    MixedConceptsTestCard(
                        allTopics = allTopics,
                        coveredTopics = progressivePlan.coveredConcepts,
                        onStartMixedTest = onStartMixedTest
                    )
                }

                item(key = "final_assessment_25_card") {
                    FinalAssessment25Card(
                        plan = progressivePlan,
                        onStartFinalAssessment25 = onStartFinalAssessment25
                    )
                }
            }

            is TopicQuizState.Generating -> {
                item(key = "quiz_generating") {
                    PaperCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Text(quizState.message, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            is TopicQuizState.Evaluating -> {
                item(key = "quiz_evaluating") {
                    PaperCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Grading attempts & analyzing weak patterns...",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Comparing against your past quizzes and building actionable steps",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            is TopicQuizState.Error -> {
                item(key = "quiz_error") {
                    ErrorBanner(message = quizState.message)
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onReset,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Back to Quiz Options")
                    }
                }
            }

            is TopicQuizState.Active -> {
                val questions = quizState.questions
                val currentQ = questions.getOrNull(quizState.currentQuestionIndex) ?: questions.firstOrNull()
                if (currentQ != null) {
                    item(key = "quiz_pip_banner") {
                        CharacterReactionBanner(
                            character = CharacterCast.quizMasterPip,
                            message = CharacterCast.quizStartLine(
                                quizKind = quizState.quizKind,
                                questionCount = questions.size,
                                conceptOrdinal = quizState.conceptOrdinal
                            ),
                            badgeText = "No Spoilers"
                        )
                    }

                    item(key = "quiz_active_progress") {
                        PaperCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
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
                                    Text(
                                        text = "${quizState.quizKind.label} • ${quizState.answers.size}/${questions.size} answered",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    TextButton(onClick = onReset) {
                                        Text("Cancel")
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = {
                                        (quizState.answers.size.toFloat() / questions.size.coerceAtLeast(1).toFloat())
                                            .coerceIn(0f, 1f)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(questions, key = { it.index }) { q ->
                                        val isAnswered = !quizState.answers[q.index].isNullOrBlank()
                                        FilterChip(
                                            selected = quizState.currentQuestionIndex == q.index,
                                            onClick = { onGoToQuestion(q.index) },
                                            label = {
                                                Text(
                                                    text = if (isAnswered) "${q.index + 1} ✓" else "${q.index + 1}",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            modifier = Modifier.testTag("quiz_palette_${q.index}")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "quiz_active_question_${currentQ.index}") {
                        val hintVisible = currentQ.index in quizState.revealedHints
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
                                    Text(
                                        text = "Question ${currentQ.index + 1} of ${questions.size} • ${currentQ.topicTag}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { onRevealHint(currentQ.index) }) {
                                        Icon(
                                            Icons.Rounded.Lightbulb,
                                            contentDescription = "Reveal hint",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (hintVisible) "Hint Shown" else "Hint")
                                    }
                                }
                                Text(
                                    text = currentQ.prompt,
                                    style = MaterialTheme.typography.titleMedium
                                )

                                if (hintVisible) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Text(
                                            text = CharacterCast.quizHintInCharacter(currentQ.hint),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }

                                if (currentQ.format == QuestionFormat.SHORT_ANSWER) {
                                    OutlinedTextField(
                                        value = quizState.answers[currentQ.index].orEmpty(),
                                        onValueChange = { onSelectAnswer(currentQ.index, it) },
                                        label = { Text("Your explanation / answer") },
                                        placeholder = { Text("Write your attempt here — grading happens after submission") },
                                        minLines = 3,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("quiz_short_answer_${currentQ.index}")
                                    )
                                } else {
                                    currentQ.options.forEachIndexed { optIdx, opt ->
                                        val selected = quizState.answers[currentQ.index] == opt
                                        Surface(
                                            onClick = { onSelectAnswer(currentQ.index, opt) },
                                            shape = MaterialTheme.shapes.small,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerLow
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 50.dp)
                                                .testTag("quiz_option_${currentQ.index}_$optIdx")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                RadioButton(
                                                    selected = selected,
                                                    onClick = { onSelectAnswer(currentQ.index, opt) }
                                                )
                                                Text(
                                                    text = opt,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "quiz_active_controls") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (quizState.currentQuestionIndex > 0) {
                                OutlinedButton(
                                    onClick = { onGoToQuestion(quizState.currentQuestionIndex - 1) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Text("Previous")
                                }
                            }
                            if (quizState.currentQuestionIndex < questions.lastIndex) {
                                Button(
                                    onClick = { onGoToQuestion(quizState.currentQuestionIndex + 1) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("quiz_next_button")
                                ) {
                                    Text("Next Question")
                                }
                            } else {
                                Button(
                                    onClick = onSubmit,
                                    enabled = quizState.answers.isNotEmpty(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("submit_topic_check_button")
                                ) {
                                    Text("Submit All (${quizState.answers.size}/${questions.size})")
                                }
                            }
                        }
                        if (quizState.currentQuestionIndex < questions.lastIndex && quizState.answers.size == questions.size) {
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = onSubmit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("All Answered • Submit for Grading")
                            }
                        }
                    }
                }
            }

            is TopicQuizState.Completed -> {
                item(key = "quiz_nova_banner") {
                    CharacterReactionBanner(
                        character = CharacterCast.analystNova,
                        message = CharacterCast.analystReportLine(
                            accuracyPercent = quizState.report.accuracyPercent,
                            deltaFromPrev = quizState.report.deltaFromPrevious
                        ),
                        badgeText = "Performance Report"
                    )
                }

                item(key = "quiz_report_hero") {
                    PostQuizComparisonSummaryCard(
                        state = quizState,
                        onOpenMilestoneReward = onOpenMilestoneReward
                    )
                }

                if (quizState.report.improvedSpots.isNotEmpty() ||
                    quizState.report.slippedSpots.isNotEmpty() ||
                    quizState.report.recurringPatterns.isNotEmpty()
                ) {
                    item(key = "quiz_trajectory_card") {
                        TrendAndPatternsCard(report = quizState.report)
                    }
                }

                if (quizState.report.weakAreas.isNotEmpty()) {
                    item(key = "weak_areas_heading") {
                        Text(
                            text = "Flagged Weak Areas & Action Steps",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    items(quizState.report.weakAreas, key = { it.areaName }) { weak ->
                        PaperCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("weak_area_card_${weak.areaName.lowercase().replace(' ', '_')}")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = weak.areaName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = MaterialTheme.shapes.extraSmall,
                                        color = if (weak.trend == WeakSpotTrend.SLIPPED || weak.trend == WeakSpotTrend.PERSISTENT) {
                                            MaterialTheme.colorScheme.errorContainer
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        }
                                    ) {
                                        Text(
                                            text = weak.trendLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (weak.trend == WeakSpotTrend.SLIPPED || weak.trend == WeakSpotTrend.PERSISTENT) {
                                                MaterialTheme.colorScheme.onErrorContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Error pattern: ${weak.errorPattern}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                HorizontalDivider()
                                Text(
                                    text = "How to improve:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                weak.actionSteps.forEachIndexed { idx, step ->
                                    Text(
                                        text = "${idx + 1}. $step",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }

                if (quizState.report.remedialVideos.isNotEmpty()) {
                    if (activeRemedialVideo != null || isResolvingRemedialVideo) {
                        item(key = "quiz_remedial_in_app_player") {
                            InAppYouTubePlayerCard(
                                activeVideo = activeRemedialVideo,
                                isResolving = isResolvingRemedialVideo,
                                onLoadVideo = { resolved ->
                                    isResolvingRemedialVideo = false
                                    activeRemedialVideo = resolved
                                },
                                onClearVideo = {
                                    isResolvingRemedialVideo = false
                                    activeRemedialVideo = null
                                },
                                headerTitle = "Remedial Video Player"
                            )
                        }
                    }
                    item(key = "quiz_remedial_videos_section") {
                        PaperCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                CuratedVideosSection(
                                    heading = "Targeted Remedial Videos (Fresh Angle)",
                                    videos = quizState.report.remedialVideos,
                                    activeVideoTitle = activeRemedialVideo?.title,
                                    onWatchInApp = { video ->
                                        quizVideoScope.launch {
                                            isResolvingRemedialVideo = true
                                            val resolved = YouTubeVideoResolver.resolveCuratedVideo(video)
                                            activeRemedialVideo = resolved
                                            isResolvingRemedialVideo = false
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                item(key = "question_review_heading") {
                    Text(
                        text = "Graded Questions & Explanations",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                items(quizState.result.evaluations, key = { it.questionIndex }) { eval ->
                    PaperCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Q${eval.questionIndex + 1} • ${if (eval.correct) "Correct" else "Needs Review"}",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (eval.correct) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                            )
                            Text("Your answer: ${eval.userAnswer}", style = MaterialTheme.typography.bodySmall)
                            if (!eval.correct) {
                                Text(
                                    text = "Expected: ${eval.expectedAnswer}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = eval.feedback,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item(key = "quiz_done_action") {
                    OutlinedButton(
                        onClick = onReset,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("quiz_done_button")
                    ) {
                        Text("Back to Adaptive Coach Options")
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressiveConceptQuizCard(
    topic: RoadmapTopic?,
    plan: ProgressiveQuizPlan,
    onStartCheck: (AssessmentType) -> Unit
) {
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
                Text(
                    text = "Per-Concept Progressive Quiz",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "Concept #${plan.conceptOrdinal} • ${plan.questionCount} Qs",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = "Starts at 5 questions for Concept #1 and increases with each completed concept. Questions wait for your attempt before grading with explanations.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (topic != null && topic.lastMisconception.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = "Prior flagged gap: ${topic.lastMisconception}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onStartCheck(AssessmentType.TOPIC_CHECK) },
                    enabled = topic != null,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("start_topic_check_button")
                ) {
                    Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${plan.questionCount}-Q Quiz", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onStartCheck(AssessmentType.RETENTION_CHECK) },
                    enabled = topic != null,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("start_retention_check_button")
                ) {
                    Text("Retention (4 Qs)", maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MixedConceptsTestCard(
    allTopics: List<RoadmapTopic>,
    coveredTopics: List<RoadmapTopic>,
    onStartMixedTest: (List<RoadmapTopic>, Int) -> Unit
) {
    val candidates = remember(coveredTopics, allTopics) {
        coveredTopics.ifEmpty { allTopics }.take(8)
    }
    var selectedIds by remember(candidates) {
        mutableStateOf(candidates.map { it.id }.toSet())
    }
    var selectedCount by remember { mutableIntStateOf(10) }

    PaperCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "On-Demand Mixed Concepts Test",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Text(
                text = "Generate a combined test pulling questions across multiple covered concepts or activities.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (candidates.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    candidates.forEach { t ->
                        val chosen = t.id in selectedIds
                        FilterChip(
                            selected = chosen,
                            onClick = {
                                selectedIds = if (chosen && selectedIds.size > 1) {
                                    selectedIds - t.id
                                } else {
                                    selectedIds + t.id
                                }
                            },
                            label = {
                                Text(
                                    text = t.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Length:", style = MaterialTheme.typography.labelMedium)
                listOf(6, 10, 12).forEach { count ->
                    FilterChip(
                        selected = selectedCount == count,
                        onClick = { selectedCount = count },
                        label = { Text("$count Qs") }
                    )
                }
            }
            Button(
                onClick = {
                    val chosen = candidates.filter { it.id in selectedIds }.ifEmpty { candidates }
                    onStartMixedTest(chosen, selectedCount)
                },
                enabled = candidates.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("start_mixed_test_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Start Mixed Test ($selectedCount Qs)")
            }
        }
    }
}

@Composable
private fun FinalAssessment25Card(
    plan: ProgressiveQuizPlan,
    onStartFinalAssessment25: () -> Unit
) {
    PaperCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = if (plan.allConceptsCompleted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "25-Question Final Assessment",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = "${plan.completedCount}/${plan.totalCount} done",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            LinearProgressIndicator(
                progress = {
                    if (plan.totalCount > 0) {
                        (plan.completedCount.toFloat() / plan.totalCount.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                },
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = if (plan.allConceptsCompleted) {
                    "All concepts completed! Take your comprehensive 25-question assessment across the full path."
                } else {
                    "Complete all ${plan.totalCount} concepts for peak readiness, or start the comprehensive 25-question assessment anytime."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onStartFinalAssessment25,
                enabled = plan.totalCount > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("start_final_25_button")
            ) {
                Text("Start 25-Question Final Assessment")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PostQuizComparisonSummaryCard(
    state: TopicQuizState.Completed,
    onOpenMilestoneReward: () -> Unit
) {
    val report = state.report
    val dateStr = remember(state.nextReviewAtMs) {
        SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(Date(state.nextReviewAtMs))
    }
    PaperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("post_quiz_report_card"),
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "${report.accuracyPercent}% (${report.score.toInt()}/${report.maxScore.toInt()})",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    imageVector = if (state.savedToFirestore) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                    contentDescription = if (state.savedToFirestore) "Saved to Firestore" else "Sync pending",
                    tint = if (state.savedToFirestore) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Comparison deltas vs previous quiz & historical average
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val deltaPrev = report.deltaFromPrevious
                if (deltaPrev != null && report.previousQuizAccuracy != null) {
                    val deltaText = when {
                        deltaPrev > 0 -> "+$deltaPrev% vs last quiz (${report.previousQuizAccuracy}%)"
                        deltaPrev < 0 -> "$deltaPrev% vs last quiz (${report.previousQuizAccuracy}%)"
                        else -> "Matched last quiz (${report.previousQuizAccuracy}%)"
                    }
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = if (deltaPrev >= 0) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (deltaPrev >= 0) {
                                    Icons.AutoMirrored.Rounded.TrendingUp
                                } else {
                                    Icons.AutoMirrored.Rounded.TrendingDown
                                },
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(deltaText, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "First Baseline Recorded",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (report.historicalAverageAccuracy != null && report.deltaFromAverage != null) {
                    val sign = if (report.deltaFromAverage > 0) "+" else ""
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Text(
                            text = "$sign${report.deltaFromAverage}% vs ${report.historicalAverageAccuracy}% avg",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (report.recentAccuracyTrend.size > 1) {
                Text(
                    text = "Recent score trend: ${report.recentAccuracyTrend.joinToString(" → ") { "$it%" }}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            RetentionMeter(
                retentionPercent = state.newRetentionPercent,
                label = "Next retention check: $dateStr (${state.intervalLabel})"
            )

            if (state.updatedStreakDays != null && state.updatedStreakDays > 0L) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${state.updatedStreakDays}-day streak synced",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            if (state.milestoneStatus?.isMilestoneDay == true) {
                StreakMilestoneUnlockCard(
                    streakDays = state.milestoneStatus.streakDays,
                    onOpenRewardChooser = onOpenMilestoneReward
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.EventRepeat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${MasteryEngine.formatNextReviewLabel(state.nextReviewAtMs)} — ${state.scheduleRationale}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = state.result.feedbackSummary,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrendAndPatternsCard(report: PostQuizComparisonReport) {
    PaperCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Weak-Spot Changes & Recurring Patterns",
                style = MaterialTheme.typography.titleMedium
            )
            if (report.improvedSpots.isNotEmpty()) {
                Text("Improved since prior quizzes", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    report.improvedSpots.forEach { spot ->
                        Surface(shape = MaterialTheme.shapes.extraSmall, color = MaterialTheme.colorScheme.primaryContainer) {
                            Text(spot, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }
            }
            if (report.slippedSpots.isNotEmpty()) {
                Text("Slipped vs prior quizzes", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    report.slippedSpots.forEach { spot ->
                        Surface(shape = MaterialTheme.shapes.extraSmall, color = MaterialTheme.colorScheme.errorContainer) {
                            Text(spot, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }
            }
            if (report.recurringPatterns.isNotEmpty()) {
                report.recurringPatterns.forEach { pattern ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(pattern, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
