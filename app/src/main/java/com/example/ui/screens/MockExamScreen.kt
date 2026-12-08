package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.OutlinedFlag
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.rememberFocusModeController
import com.example.model.AssessmentAttempt
import com.example.model.CharacterCast
import com.example.model.QuestionFormat
import com.example.ui.components.AiDisclaimerBadge
import com.example.ui.components.ErrorBanner
import com.example.ui.components.FocusLockStatusBar
import com.example.ui.components.FocusWardenAlertDialog
import com.example.ui.components.PaperCard
import com.example.ui.components.RetentionMeter
import com.example.viewmodel.ExamArenaViewModel
import com.example.viewmodel.MockDurationPreset
import com.example.viewmodel.MockExamUiState
import com.example.viewmodel.MockQuestionMix
import com.example.viewmodel.MockQuestionReview
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MockExamScreen(
    viewModel: ExamArenaViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val journey by viewModel.journey.collectAsStateWithLifecycle()
    val pastMockAttempts by viewModel.pastMockAttempts.collectAsStateWithLifecycle()

    var selectedPreset by remember { mutableStateOf(MockDurationPreset.STANDARD) }
    var focusWeakOnly by remember { mutableStateOf(false) }
    var questionMix by remember { mutableStateOf(MockQuestionMix.OBJECTIVE_ONLY) }
    var confirmSubmit by remember { mutableStateOf(false) }
    var confirmExit by remember { mutableStateOf(false) }
    var reviewFilterIncorrectOnly by remember { mutableStateOf(false) }
    val focusController = rememberFocusModeController()

    val isRunning = uiState is MockExamUiState.Running
    LaunchedEffect(isRunning) {
        if (isRunning) {
            focusController.enableFocusLock()
        } else {
            focusController.disableFocusLock()
        }
    }
    BackHandler(enabled = isRunning) {
        confirmExit = true
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (isRunning) confirmExit = true else onBack()
                        },
                        modifier = Modifier.testTag("mock_exam_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Text(
                        text = journey?.subjectOrExam?.let { "$it Mock Arena" } ?: "Mock Exam Arena",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    val running = uiState as? MockExamUiState.Running
                    if (running != null) {
                        val mins = running.remainingSeconds / 60
                        val secs = running.remainingSeconds % 60
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (running.remainingSeconds < 60) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .testTag("mock_exam_timer")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Timer,
                                    contentDescription = "Remaining time",
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = String.format(Locale.US, "%02d:%02d", mins, secs),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 780.dp)
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                when (val state = uiState) {
                    is MockExamUiState.Idle -> {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            item {
                                PaperCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        AiDisclaimerBadge("AI-generated timed practice mock")
                                        Text(
                                            text = "Timed Mock Practice & Readiness",
                                            style = MaterialTheme.typography.headlineSmall
                                        )
                                        Text(
                                            text = "Take a syllabus-mapped timed test with live countdown, flag-for-review navigation, automated grading, and ${
                                                if ((journey?.negativeMarkingRatio ?: 0.0) > 0.0) {
                                                    "negative marking (-${journey?.negativeMarkingRatio} per wrong answer)."
                                                } else {
                                                    "standard positive scoring."
                                                }
                                            }",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        Text(
                                            text = "Test Length & Duration",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            MockDurationPreset.entries.forEach { preset ->
                                                FilterChip(
                                                    selected = selectedPreset == preset,
                                                    onClick = { selectedPreset = preset },
                                                    label = { Text(preset.label) },
                                                    modifier = Modifier.testTag("mock_preset_${preset.name.lowercase()}")
                                                )
                                            }
                                        }

                                        Text(
                                            text = "Question Focus",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            FilterChip(
                                                selected = !focusWeakOnly,
                                                onClick = { focusWeakOnly = false },
                                                label = { Text("Full Subject Syllabus") },
                                                modifier = Modifier.testTag("mock_focus_full")
                                            )
                                            FilterChip(
                                                selected = focusWeakOnly,
                                                onClick = { focusWeakOnly = true },
                                                label = { Text("Weak & Pending Topics") },
                                                modifier = Modifier.testTag("mock_focus_weak")
                                            )
                                        }

                                        Text(
                                            text = "Question Formats",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            MockQuestionMix.entries.forEach { mix ->
                                                FilterChip(
                                                    selected = questionMix == mix,
                                                    onClick = { questionMix = mix },
                                                    label = { Text(mix.label) },
                                                    modifier = Modifier.testTag("mock_mix_${mix.name.lowercase()}")
                                                )
                                            }
                                        }

                                        Button(
                                            onClick = {
                                                viewModel.generateAndStartMockExam(
                                                    preset = selectedPreset,
                                                    focusWeakOnly = focusWeakOnly,
                                                    questionMix = questionMix
                                                )
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(52.dp)
                                                .testTag("start_mock_exam_button")
                                        ) {
                                            Icon(Icons.Rounded.Bolt, contentDescription = null)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Start Timed Mock")
                                        }
                                    }
                                }
                            }

                            if (pastMockAttempts.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Recent Mock Attempts (Synced with Firestore)",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                items(pastMockAttempts, key = { it.id }) { attempt ->
                                    PastMockAttemptCard(attempt = attempt)
                                }
                            }
                        }
                    }

                    is MockExamUiState.Generating -> {
                        PaperCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(24.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator()
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Assembling syllabus-mapped timed mock paper...",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Preparing ${selectedPreset.questionCount} questions for ${selectedPreset.durationMinutes} min",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    is MockExamUiState.Grading -> {
                        PaperCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(24.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator()
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Grading answers & generating performance insights...",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Saving score breakdown and topic readiness to Firestore",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    is MockExamUiState.Error -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ErrorBanner(message = state.message)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        viewModel.generateAndStartMockExam(
                                            preset = selectedPreset,
                                            focusWeakOnly = focusWeakOnly,
                                            questionMix = questionMix
                                        )
                                    },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Retry")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.resetToSetup() },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Back to Setup")
                                }
                            }
                        }
                    }

                    is MockExamUiState.Running -> {
                        val questions = state.paper.questions
                        val currentQ = questions.getOrNull(state.currentIndex) ?: return@Column

                        FocusLockStatusBar(
                            isFocusLocked = focusController.isFocusLockEnabled,
                            isScreenPinned = focusController.isScreenPinned,
                            distractionCount = focusController.distractionCount,
                            onToggleFocusLock = { wantLock ->
                                if (!wantLock) confirmExit = true
                            },
                            onRequestScreenPin = { focusController.requestScreenPinning() },
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AiDisclaimerBadge("AI-generated timed mock")
                            Text(
                                text = "${state.answers.size}/${questions.size} answered",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (state.paper.instructions.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = state.paper.instructions,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(10.dp))

                        // Question palette strip
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            questions.forEach { q ->
                                val answered = state.answers.containsKey(q.index)
                                val flagged = q.index in state.flagged
                                FilterChip(
                                    selected = state.currentIndex == q.index,
                                    onClick = { viewModel.selectQuestion(q.index) },
                                    label = {
                                        val suffix = when {
                                            flagged -> "*"
                                            answered -> "✓"
                                            else -> ""
                                        }
                                        Text("${q.index + 1}$suffix", style = MaterialTheme.typography.labelSmall)
                                    },
                                    modifier = Modifier.testTag("mock_palette_${q.index}")
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PaperCard(modifier = Modifier.fillMaxWidth()) {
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
                                            text = "Question ${currentQ.index + 1} of ${questions.size} • ${currentQ.topicTag}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { viewModel.toggleFlag(currentQ.index) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (currentQ.index in state.flagged) {
                                                    Icons.Rounded.Flag
                                                } else {
                                                    Icons.Rounded.OutlinedFlag
                                                },
                                                contentDescription = "Mark for review",
                                                tint = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                    Text(
                                        text = currentQ.prompt,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    if (currentQ.format == QuestionFormat.SHORT_ANSWER || currentQ.options.isEmpty()) {
                                        Surface(
                                            shape = MaterialTheme.shapes.extraSmall,
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = "Numerical / Descriptive Response • AI-Graded",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        OutlinedTextField(
                                            value = state.answers[currentQ.index].orEmpty(),
                                            onValueChange = { raw ->
                                                if (raw.isBlank()) {
                                                    viewModel.clearAnswer(currentQ.index)
                                                } else {
                                                    viewModel.selectAnswer(currentQ.index, raw.take(1200))
                                                }
                                            },
                                            label = { Text("Your solution / reasoning") },
                                            placeholder = { Text("Show calculation steps, final numerical value, or concise descriptive explanation...") },
                                            minLines = 4,
                                            maxLines = 8,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("mock_short_answer_${currentQ.index}")
                                        )
                                    } else {
                                        currentQ.options.forEachIndexed { optIdx, opt ->
                                            val selected = state.answers[currentQ.index] == opt
                                            Surface(
                                                onClick = { viewModel.selectAnswer(currentQ.index, opt) },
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
                                                    .heightIn(min = 52.dp)
                                                    .testTag("mock_option_${currentQ.index}_$optIdx")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    RadioButton(
                                                        selected = selected,
                                                        onClick = { viewModel.selectAnswer(currentQ.index, opt) }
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

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.clearAnswer(currentQ.index) },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Clear")
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (state.currentIndex > 0) {
                                    OutlinedButton(
                                        onClick = { viewModel.selectQuestion(state.currentIndex - 1) },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Prev")
                                    }
                                }
                                if (state.currentIndex < questions.lastIndex) {
                                    Button(
                                        onClick = { viewModel.selectQuestion(state.currentIndex + 1) },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Next")
                                    }
                                } else {
                                    Button(
                                        onClick = { confirmSubmit = true },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("submit_mock_exam_button")
                                    ) {
                                        Text("Finish Exam")
                                    }
                                }
                            }
                        }
                    }

                    is MockExamUiState.Completed -> {
                        val incorrectOrSkipped = remember(state.questionReviews) {
                            state.questionReviews.filter { !it.isCorrect }
                        }
                        val visibleReviews = if (reviewFilterIncorrectOnly) {
                            incorrectOrSkipped
                        } else {
                            state.questionReviews
                        }

                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                PaperCard(
                                    modifier = Modifier.fillMaxWidth(),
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
                                            AiDisclaimerBadge("Mock Readiness Report")
                                            Surface(
                                                shape = MaterialTheme.shapes.extraSmall,
                                                color = if (state.savedToFirestore) {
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
                                                        imageVector = if (state.savedToFirestore) {
                                                            Icons.Rounded.CloudDone
                                                        } else {
                                                            Icons.Rounded.CloudOff
                                                        },
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = if (state.savedToFirestore) "Saved to Firestore" else "Sync Pending",
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = "Score: ${String.format(Locale.US, "%.2f", state.rawScore)} / ${state.maxScore.toInt()}",
                                            style = MaterialTheme.typography.headlineMedium
                                        )
                                        Text(
                                            text = "${state.correctCount} correct • ${state.incorrectCount} wrong (-${String.format(Locale.US, "%.2f", state.negativePenaltyApplied)}) • ${state.unansweredCount} skipped • ${formatDuration(state.timeSpentSeconds)}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        RetentionMeter(
                                            retentionPercent = state.accuracyPercent,
                                            label = "Mock Accuracy (${state.accuracyPercent}%)"
                                        )
                                        val deltaPrev = state.accuracyDeltaFromPrevious
                                        if (deltaPrev != null && state.previousAccuracyPercent != null) {
                                            val deltaText = when {
                                                deltaPrev > 0 -> "+$deltaPrev% vs previous mock (${state.previousAccuracyPercent}%)"
                                                deltaPrev < 0 -> "$deltaPrev% vs previous mock (${state.previousAccuracyPercent}%)"
                                                else -> "Matched previous mock (${state.previousAccuracyPercent}%)"
                                            }
                                            Surface(
                                                shape = MaterialTheme.shapes.extraSmall,
                                                color = if (deltaPrev >= 0) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.errorContainer
                                                }
                                            ) {
                                                Text(
                                                    text = deltaText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        if (state.updatedStreakDays != null && state.updatedStreakDays > 0L) {
                                            Surface(
                                                shape = MaterialTheme.shapes.small,
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                modifier = Modifier.testTag("mock_completed_streak_badge")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = "Learning Streak: ${state.updatedStreakDays} ${if (state.updatedStreakDays == 1L) "day" else "days"} synced",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }
                                        if (!state.savedToFirestore && !state.saveErrorMessage.isNullOrBlank()) {
                                            Text(
                                                text = "Could not sync to cloud: ${state.saveErrorMessage}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }

                            // Performance Insights Card
                            item {
                                PaperCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Insights,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Performance Insights",
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        }
                                        Text(
                                            text = state.insights.headline,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Schedule,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = state.insights.pacingNote,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (state.insights.strengths.isNotEmpty()) {
                                            Text("Strengths", style = MaterialTheme.typography.labelMedium)
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                state.insights.strengths.forEach { tag ->
                                                    Surface(
                                                        shape = MaterialTheme.shapes.extraSmall,
                                                        color = MaterialTheme.colorScheme.primaryContainer
                                                    ) {
                                                        Text(
                                                            text = tag,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (state.insights.improvements.isNotEmpty()) {
                                            Text("Needs Revision", style = MaterialTheme.typography.labelMedium)
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                state.insights.improvements.forEach { tag ->
                                                    Surface(
                                                        shape = MaterialTheme.shapes.extraSmall,
                                                        color = MaterialTheme.colorScheme.secondaryContainer
                                                    ) {
                                                        Text(
                                                            text = tag,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        HorizontalDivider()
                                        Text(
                                            text = "Next step: ${state.insights.nextAction}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }

                            item {
                                Text("Syllabus Topic Breakdown", style = MaterialTheme.typography.titleMedium)
                            }
                            items(state.topicBreakdown) { item ->
                                PaperCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.topicTitle, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = if (item.needsRevision) {
                                                    "Flagged for revision in roadmap"
                                                } else {
                                                    "On track"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (item.needsRevision) {
                                                    MaterialTheme.colorScheme.tertiary
                                                } else {
                                                    MaterialTheme.colorScheme.primary
                                                }
                                            )
                                        }
                                        Text(
                                            text = "${item.correct}/${item.total}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            item {
                                Spacer(Modifier.height(4.dp))
                                Text("Question-by-Question Review", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(6.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = !reviewFilterIncorrectOnly,
                                        onClick = { reviewFilterIncorrectOnly = false },
                                        label = { Text("All (${state.questionReviews.size})") }
                                    )
                                    FilterChip(
                                        selected = reviewFilterIncorrectOnly,
                                        onClick = { reviewFilterIncorrectOnly = true },
                                        label = { Text("Incorrect / Skipped (${incorrectOrSkipped.size})") }
                                    )
                                }
                            }

                            if (visibleReviews.isEmpty()) {
                                item {
                                    PaperCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Perfect score! No incorrect or skipped questions.",
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(visibleReviews, key = { it.index }) { review ->
                                    MockQuestionReviewCard(review = review)
                                }
                            }

                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            reviewFilterIncorrectOnly = false
                                            viewModel.resetToSetup()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("retake_mock_exam_button")
                                    ) {
                                        Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("New Mock")
                                    }
                                    OutlinedButton(
                                        onClick = onBack,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("return_to_roadmap_button")
                                    ) {
                                        Text("Back to Roadmap")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmSubmit) {
        AlertDialog(
            onDismissRequest = { confirmSubmit = false },
            title = { Text("Submit Timed Mock?") },
            text = {
                Text("Your answers will be scored automatically, performance insights will be stored in Firestore, and weak syllabus topics will be queued for revision.")
            },
            confirmButton = {
                Button(onClick = {
                    confirmSubmit = false
                    viewModel.submitMockExam()
                }) {
                    Text("Submit Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmSubmit = false }) { Text("Review") }
            }
        )
    }

    if (focusController.showDistractionWarning) {
        FocusWardenAlertDialog(
            title = "Distraction Flagged!",
            message = CharacterCast.wardenDistractionLine(0L, focusController.distractionCount),
            isDistractionFlag = true,
            onStayLockedIn = { focusController.dismissDistractionWarning(rePinScreen = false) },
            onPinScreen = { focusController.dismissDistractionWarning(rePinScreen = true) }
        )
    } else if (confirmExit) {
        FocusWardenAlertDialog(
            title = "Exit Timed Mock?",
            message = CharacterCast.wardenEarlyExitLine(0L) + " Leaving now discards this in-progress test.",
            isDistractionFlag = false,
            onStayLockedIn = { confirmExit = false },
            onPinScreen = {
                confirmExit = false
                focusController.requestScreenPinning()
            },
            onAllowExit = {
                confirmExit = false
                focusController.disableFocusLock()
                onBack()
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PastMockAttemptCard(attempt: AssessmentAttempt) {
    val dateLabel = remember(attempt.createdAt) {
        attempt.createdAt?.toDate()?.let {
            SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(it)
        } ?: "Saved"
    }
    PaperCard(modifier = Modifier.fillMaxWidth()) {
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
                    text = attempt.topicTitle.ifBlank { "Timed Mock" },
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "Score ${String.format(Locale.US, "%.2f", attempt.score)}/${attempt.maxScore.toInt()} • ${attempt.accuracyPercent}% accuracy • ${formatDuration(attempt.timeSpentSeconds.toInt())}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            if (attempt.feedbackSummary.isNotBlank()) {
                Text(
                    text = attempt.feedbackSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (attempt.misconceptions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    attempt.misconceptions.take(4).forEach { tag ->
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MockQuestionReviewCard(review: MockQuestionReview) {
    val badgeColor = when {
        review.isCorrect -> MaterialTheme.colorScheme.primaryContainer
        review.isSkipped -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.errorContainer
    }
    val badgeTextColor = when {
        review.isCorrect -> MaterialTheme.colorScheme.onPrimaryContainer
        review.isSkipped -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onErrorContainer
    }
    val statusLabel = when {
        review.isCorrect -> "Correct"
        review.isSkipped -> "Skipped"
        else -> "Incorrect"
    }

    PaperCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Q${review.index + 1} • ${review.topicTag}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = badgeColor
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeTextColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(text = review.prompt, style = MaterialTheme.typography.titleSmall)
            Text(
                text = "Your answer: ${review.userAnswer}",
                style = MaterialTheme.typography.bodySmall,
                color = if (review.isCorrect) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!review.isCorrect) {
                Text(
                    text = "Expected: ${review.correctAnswer}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (review.explanation.isNotBlank()) {
                Text(
                    text = review.explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun formatDuration(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return if (mins > 0) "${mins}m ${secs}s" else "${secs}s"
}
