package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AssessmentAttempt
import com.example.model.LearningJourney
import com.example.model.MasteryState
import com.example.model.PracticeRoutineTemplate
import com.example.model.RoadmapTopic
import com.example.model.SkillCatalog
import com.example.ui.components.AiDisclaimerBadge
import com.example.ui.components.ErrorBanner
import com.example.ui.components.MasteryBadge
import com.example.ui.components.PaperCard
import com.example.viewmodel.PracticeRoutineUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PracticeRoutinePane(
    journey: LearningJourney?,
    topics: List<RoadmapTopic>,
    activeTopic: RoadmapTopic?,
    practiceAttempts: List<AssessmentAttempt>,
    aiRoutineState: PracticeRoutineUiState,
    updatingTopicId: String?,
    onUpdateTopicStatus: (RoadmapTopic, MasteryState) -> Unit,
    onSelectTopic: (RoadmapTopic) -> Unit,
    onGenerateAiRoutine: (stageLabel: String) -> Unit,
    onLogPracticeSession: (routine: PracticeRoutineTemplate, completedDrillCount: Int, notes: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val matchedSkill = remember(journey?.id, journey?.subjectOrExam, journey?.title) {
        SkillCatalog.findSkillForJourney(journey)
    }

    var selectedStageFilter by remember { mutableStateOf("All") }
    var aiStageTarget by remember { mutableStateOf("Beginner") }

    val stageGroups = remember(topics) {
        topics.groupBy { it.chapterIndex }
            .toSortedMap()
            .entries
            .map { (chapterIdx, chapterTopics) ->
                val rawTitle = chapterTopics.firstOrNull()?.chapterTitle.orEmpty()
                val label = when {
                    rawTitle.contains("Beginner", ignoreCase = true) -> "Beginner"
                    rawTitle.contains("Intermediate", ignoreCase = true) -> "Intermediate"
                    rawTitle.contains("Advanced", ignoreCase = true) -> "Advanced"
                    chapterIdx == 0L -> "Stage 1 • Foundation"
                    chapterIdx == 1L -> "Stage 2 • Intermediate"
                    else -> "Stage ${chapterIdx + 1} • Advanced"
                }
                val mastered = chapterTopics.count {
                    it.masteryEnum == MasteryState.MASTERED ||
                        it.masteryEnum == MasteryState.PROVISIONAL_MASTERY
                }
                Triple(label, mastered, chapterTopics.size)
            }
    }

    val loggedPracticeSessions = remember(practiceAttempts) {
        practiceAttempts.filter { it.aiGeneratedLabel.startsWith("Skill Practice") }
    }
    val totalPracticeMinutes = remember(loggedPracticeSessions) {
        loggedPracticeSessions.sumOf { (it.timeSpentSeconds / 60L).coerceAtLeast(1L) }
    }

    val fallbackRoutine = remember(journey?.id, activeTopic?.id) {
        val subject = journey?.subjectOrExam?.ifBlank { journey.title } ?: "This Skill"
        val focusTitle = activeTopic?.title ?: "Core Fundamentals"
        PracticeRoutineTemplate(
            id = "custom_focus_routine_${activeTopic?.id ?: "base"}",
            title = "Focused Deliberate Practice: $focusTitle",
            cadence = "Daily • 20 min",
            focusStage = when (activeTopic?.chapterIndex ?: 0L) {
                0L -> "Beginner"
                1L -> "Intermediate"
                else -> "Advanced"
            },
            durationMinutes = 20,
            drillSteps = listOf(
                "5 min warmup: review core mechanics for $focusTitle in $subject",
                "10 min targeted rep: isolate the hardest transition slowly without rushing",
                "5 min self-check: perform cleanly once at full speed and note one tweak"
            ),
            targetOutcome = "Measurable improvement on $focusTitle"
        )
    }

    val curatedRoutines = remember(matchedSkill?.id, fallbackRoutine) {
        matchedSkill?.practiceRoutines ?: listOf(fallbackRoutine)
    }

    val aiRoutine = (aiRoutineState as? PracticeRoutineUiState.Ready)?.routine
    val combinedRoutines = remember(curatedRoutines, aiRoutine, selectedStageFilter) {
        val all = buildList {
            if (aiRoutine != null) add(aiRoutine)
            addAll(curatedRoutines)
        }
        if (selectedStageFilter == "All") {
            all
        } else {
            all.filter { it.focusStage.equals(selectedStageFilter, ignoreCase = true) }
        }
    }

    val pendingMilestones = remember(topics, activeTopic?.id) {
        val ordered = topics.sortedBy { it.orderIndex }
        val activeFirst = listOfNotNull(activeTopic) + ordered.filter {
            it.id != activeTopic?.id && it.masteryEnum != MasteryState.MASTERED
        }
        activeFirst.distinctBy { it.id }.take(2)
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "skill_progress_overview") {
            PaperCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("practice_progress_summary_card"),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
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
                                imageVector = Icons.Rounded.FitnessCenter,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = matchedSkill?.name ?: (journey?.subjectOrExam ?: "Practice Tracker"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = matchedSkill?.category?.label ?: "Milestones & Deliberate Practice",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${loggedPracticeSessions.size} sessions • ${totalPracticeMinutes}m",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (stageGroups.isNotEmpty()) {
                        HorizontalDivider()
                        stageGroups.forEach { (stageLabel, completedCount, totalCount) ->
                            val fraction = if (totalCount > 0) {
                                (completedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stageLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "$completedCount/$totalCount milestones",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { fraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    strokeCap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
            }
        }

        if (pendingMilestones.isNotEmpty()) {
            item(key = "milestone_quick_tracker") {
                PaperCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Milestone Progress Tracking",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        pendingMilestones.forEach { milestone ->
                            val isUpdating = updatingTopicId == milestone.id
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectTopic(milestone) }
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = milestone.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        MasteryBadge(state = milestone.masteryEnum)
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(
                                            MasteryState.LEARNING to "Learning",
                                            MasteryState.PRACTISING to "Practising",
                                            MasteryState.MASTERED to "Mastered"
                                        ).forEach { (targetState, label) ->
                                            FilterChip(
                                                selected = milestone.masteryEnum == targetState,
                                                enabled = !isUpdating,
                                                onClick = { onUpdateTopicStatus(milestone, targetState) },
                                                label = { Text(label) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "routines_filter_header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Structured Practice Routines",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "Beginner", "Intermediate", "Advanced").forEach { stage ->
                        FilterChip(
                            selected = selectedStageFilter == stage,
                            onClick = { selectedStageFilter = stage },
                            label = { Text(stage) },
                            modifier = Modifier.testTag("practice_stage_filter_${stage.lowercase()}")
                        )
                    }
                }
            }
        }

        items(combinedRoutines, key = { it.id }) { routine ->
            PracticeRoutineCard(
                routine = routine,
                isAiGenerated = routine.id.startsWith("ai_"),
                onLogSession = { completedCount, notes ->
                    onLogPracticeSession(routine, completedCount, notes)
                }
            )
        }

        item(key = "ai_practice_generator_card") {
            PaperCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Generate Custom AI Practice Routine",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "Get a targeted Gemini drill tailored to \"${activeTopic?.title ?: (journey?.subjectOrExam ?: "your active milestone")}\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Beginner", "Intermediate", "Advanced").forEach { stage ->
                            FilterChip(
                                selected = aiStageTarget == stage,
                                onClick = { aiStageTarget = stage },
                                label = { Text(stage) }
                            )
                        }
                    }
                    if (aiRoutineState is PracticeRoutineUiState.Error) {
                        ErrorBanner(message = aiRoutineState.message)
                    }
                    Button(
                        enabled = aiRoutineState !is PracticeRoutineUiState.Generating,
                        onClick = { onGenerateAiRoutine(aiStageTarget) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("generate_ai_practice_button")
                    ) {
                        if (aiRoutineState is PracticeRoutineUiState.Generating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Crafting Deliberate Drills...")
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Generate AI Drill Routine")
                        }
                    }
                }
            }
        }

        if (practiceAttempts.isNotEmpty()) {
            item(key = "practice_history_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Recent Logged Practice & Checks",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            items(practiceAttempts.take(8), key = { "attempt_${it.id}" }) { attempt ->
                PaperCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = attempt.topicTitle,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudDone,
                                    contentDescription = "Synced to Firestore",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "${attempt.accuracyPercent}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(
                            text = "${attempt.aiGeneratedLabel} • ${attempt.feedbackSummary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PracticeRoutineCard(
    routine: PracticeRoutineTemplate,
    isAiGenerated: Boolean,
    onLogSession: (completedDrillCount: Int, notes: String) -> Unit
) {
    val checkedSteps = remember(routine.id) { mutableStateMapOf<Int, Boolean>() }
    var showNoteField by remember(routine.id) { mutableStateOf(false) }
    var noteText by remember(routine.id) { mutableStateOf("") }

    val checkedCount = checkedSteps.values.count { it }
    val totalDrills = routine.drillSteps.size.coerceAtLeast(1)

    PaperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("practice_routine_card_${routine.id}")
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
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = routine.focusStage,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isAiGenerated) {
                        AiDisclaimerBadge("AI Drill")
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = routine.cadence,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = routine.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Outcome: ${routine.targetOutcome}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider()

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                routine.drillSteps.forEachIndexed { idx, step ->
                    val isChecked = checkedSteps[idx] == true
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable(role = Role.Checkbox) {
                                checkedSteps[idx] = !isChecked
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checkedSteps[idx] = it }
                        )
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodyMedium,
                            textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (isChecked) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (showNoteField) {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it.take(180) },
                    label = { Text("Session note (optional)") },
                    placeholder = { Text("What felt smoother or needs another rep?") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { showNoteField = !showNoteField },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(if (showNoteField) "Hide Note" else "Add Note")
                }
                Button(
                    onClick = {
                        val loggedDrills = if (checkedCount > 0) checkedCount else totalDrills
                        onLogSession(loggedDrills, noteText)
                        checkedSteps.clear()
                        noteText = ""
                        showNoteField = false
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("log_practice_button_${routine.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (checkedCount > 0) {
                            "Log $checkedCount/$totalDrills Drills"
                        } else {
                            "Log Full Session"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
