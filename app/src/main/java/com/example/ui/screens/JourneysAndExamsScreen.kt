package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.domain.MasteryEngine
import com.example.model.DiagnosticQuestion
import com.example.model.GeneratedRoadmap
import com.example.model.JourneyMode
import com.example.model.LearningJourney
import com.example.model.SkillCatalog
import com.example.model.SkillCategory
import com.example.ui.components.AiDisclaimerBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.PaperCard
import com.example.ui.components.RetentionMeter
import com.example.ui.components.SectionHeader
import com.example.ui.components.SubjectRoadmapGenerator
import com.example.viewmodel.JourneyCreationState

@Composable
fun JourneysAndExamsScreen(
    modeFilter: JourneyMode,
    journeysState: UiState<List<LearningJourney>>,
    creationState: JourneyCreationState,
    showCreateDialog: Boolean,
    onSetShowCreateDialog: (Boolean) -> Unit,
    onOpenWorkspace: (String) -> Unit,
    onOpenMockExam: (String) -> Unit,
    onDeleteJourney: (String) -> Unit,
    onRunDiagnostic: (String, JourneyMode, String) -> Unit,
    onCreateJourney: (
        mode: JourneyMode,
        subjectOrExam: String,
        level: String,
        goal: String,
        examDate: String,
        targetScore: String,
        dailyHours: Double,
        negativeRatio: Double,
        diagQuestions: List<DiagnosticQuestion>,
        diagAnswers: Map<Int, Int>,
        syllabusText: String
    ) -> Unit,
    onSaveGeneratedRoadmap: ((subjectName: String, level: String, roadmap: GeneratedRoadmap) -> Unit)? = null,
    onOpenSkillCatalog: (SkillCategory?) -> Unit = {},
    onResetCreation: () -> Unit
) {
    var quickSubjectDraft by rememberSaveable { mutableStateOf("") }
    var activeGeneratedSubject by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(creationState) {
        if (creationState is JourneyCreationState.Created) {
            val id = creationState.journeyId
            activeGeneratedSubject = ""
            quickSubjectDraft = ""
            onSetShowCreateDialog(false)
            onResetCreation()
            onOpenWorkspace(id)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    onResetCreation()
                    onSetShowCreateDialog(true)
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("create_journey_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Create new path")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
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
                    SectionHeader(
                        title = if (modeFilter == JourneyMode.EXAM) "Examination Prep Tracks" else "Subjects & Skill Mastery",
                        subtitle = if (modeFilter == JourneyMode.EXAM) {
                            "Syllabus-mapped preparation, timed mocks & readiness analytics"
                        } else {
                            "Beginner-to-advanced milestones, practice routines, and evidence-based tracking"
                        }
                    )
                }

                if (modeFilter == JourneyMode.MASTERY) {
                    item(key = "skill_library_quick_card") {
                        SkillLibraryQuickCard(
                            onOpenCategory = onOpenSkillCatalog,
                            onSelectFeaturedSkill = { skillName ->
                                quickSubjectDraft = skillName
                                activeGeneratedSubject = skillName
                            }
                        )
                    }
                    item(key = "instant_subject_roadmap_launcher") {
                        InstantSubjectRoadmapCard(
                            subjectDraft = quickSubjectDraft,
                            onSubjectDraftChange = { quickSubjectDraft = it },
                            onGenerate = { chosen ->
                                quickSubjectDraft = chosen
                                activeGeneratedSubject = chosen.trim()
                            },
                            onClear = {
                                quickSubjectDraft = ""
                                activeGeneratedSubject = ""
                            }
                        )
                    }
                    if (activeGeneratedSubject.isNotBlank()) {
                        item(key = "generated_subject_roadmap_view") {
                            SubjectRoadmapGenerator(
                                subjectName = activeGeneratedSubject,
                                isSaving = creationState is JourneyCreationState.GeneratingRoadmap,
                                onSaveRoadmap = onSaveGeneratedRoadmap
                            )
                        }
                    }
                }

                when (journeysState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                    is UiState.Error -> {
                        item { ErrorBanner(message = journeysState.message) }
                    }
                    is UiState.Success -> {
                        val filtered = journeysState.data.filter { it.modeEnum == modeFilter }
                        if (filtered.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = if (modeFilter == JourneyMode.EXAM) Icons.Rounded.School else Icons.Rounded.MenuBook,
                                    title = if (modeFilter == JourneyMode.EXAM) "No Exam Tracks Yet" else "No Mastery Roadmaps Yet",
                                    subtitle = if (modeFilter == JourneyMode.EXAM) {
                                        "Pick a competitive exam or define a custom syllabus with target date and negative marking rules."
                                    } else {
                                        "Enter any subject or skill, take an optional AI diagnostic, and get a dependency-ordered roadmap."
                                    },
                                    action = {
                                        Button(
                                            onClick = {
                                                onResetCreation()
                                                onSetShowCreateDialog(true)
                                            },
                                            modifier = Modifier.testTag("empty_create_mode_button")
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null)
                                            Spacer(Modifier.width(8.dp))
                                            Text(if (modeFilter == JourneyMode.EXAM) "Create Exam Track" else "Create Roadmap")
                                        }
                                    }
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { journey ->
                                DetailedJourneyCard(
                                    journey = journey,
                                    onOpen = { onOpenWorkspace(journey.id) },
                                    onStartMock = { onOpenMockExam(journey.id) },
                                    onDelete = { onDeleteJourney(journey.id) }
                                )
                            }
                        }

                        if (modeFilter == JourneyMode.EXAM) {
                            val masterySubjects = journeysState.data.filter { it.modeEnum == JourneyMode.MASTERY }
                            if (masterySubjects.isNotEmpty()) {
                                item {
                                    Spacer(Modifier.height(6.dp))
                                    SectionHeader(
                                        title = "Timed Mocks for Your Subjects",
                                        subtitle = "Run practice tests across your Mastery Roadmaps"
                                    )
                                }
                                items(masterySubjects, key = { "mock_${it.id}" }) { subjectJourney ->
                                    PaperCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = subjectJourney.subjectOrExam,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${subjectJourney.masteredTopics}/${subjectJourney.totalTopics} mastered",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = { onOpenMockExam(subjectJourney.id) },
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("subject_mock_launch_${subjectJourney.id}")
                                            ) {
                                                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Timed Mock")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateJourneyDialog(
            initialMode = modeFilter,
            creationState = creationState,
            onDismiss = {
                onSetShowCreateDialog(false)
                onResetCreation()
            },
            onRunDiagnostic = onRunDiagnostic,
            onCreateJourney = onCreateJourney
        )
    }
}

@Composable
private fun DetailedJourneyCard(
    journey: LearningJourney,
    onOpen: () -> Unit,
    onStartMock: () -> Unit,
    onDelete: () -> Unit
) {
    var confirmDelete by remember { mutableStateOf(false) }

    PaperCard(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth()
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = journey.title,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "${journey.subjectOrExam} • Level: ${journey.currentLevel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete journey",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (journey.modeEnum == JourneyMode.EXAM) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (journey.examDateLabel.isNotBlank()) {
                        Text(
                            text = "Date: ${journey.examDateLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (journey.targetScoreLabel.isNotBlank()) {
                        Text(
                            text = "Target: ${journey.targetScoreLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (journey.negativeMarkingRatio > 0.0) {
                        Text(
                            text = "-${journey.negativeMarkingRatio} neg",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            RetentionMeter(
                retentionPercent = journey.masteryPercent.toInt(),
                label = "${journey.masteredTopics}/${journey.totalTopics} topics mastered"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpen,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Study & Tutor")
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                OutlinedButton(
                    onClick = onStartMock,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("journey_timed_mock_button_${journey.id}")
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Timed Mock")
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete Learning Journey?") },
            text = { Text("This removes '${journey.title}', its topics, and tutor chat history from your account.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateJourneyDialog(
    initialMode: JourneyMode,
    creationState: JourneyCreationState,
    onDismiss: () -> Unit,
    onRunDiagnostic: (String, JourneyMode, String) -> Unit,
    onCreateJourney: (
        mode: JourneyMode,
        subjectOrExam: String,
        level: String,
        goal: String,
        examDate: String,
        targetScore: String,
        dailyHours: Double,
        negativeRatio: Double,
        diagQuestions: List<DiagnosticQuestion>,
        diagAnswers: Map<Int, Int>,
        syllabusText: String
    ) -> Unit
) {
    var mode by remember { mutableStateOf(initialMode) }
    var subjectOrExam by remember { mutableStateOf("") }
    var level by remember { mutableStateOf("Beginner") }
    var goal by remember { mutableStateOf("") }
    var syllabusText by remember { mutableStateOf("") }
    var showSyllabusAnalyzer by remember { mutableStateOf(initialMode == JourneyMode.EXAM) }
    var examDate by remember { mutableStateOf("") }
    var targetScore by remember { mutableStateOf("") }
    var dailyHours by remember { mutableDoubleStateOf(1.5) }
    var negativeRatio by remember { mutableDoubleStateOf(if (initialMode == JourneyMode.EXAM) 0.25 else 0.0) }
    val diagnosticAnswers = remember { mutableStateMapOf<Int, Int>() }

    val isBusy = creationState is JourneyCreationState.GeneratingDiagnostic ||
        creationState is JourneyCreationState.GeneratingRoadmap

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = {
            Text(
                text = if (creationState is JourneyCreationState.DiagnosticReady) {
                    "Quick AI Diagnostic"
                } else {
                    "Design Learning Path"
                },
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (creationState) {
                    is JourneyCreationState.GeneratingDiagnostic -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Text("Crafting diagnostic questions to detect prerequisites & gaps...")
                        }
                    }
                    is JourneyCreationState.GeneratingRoadmap -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Text("Analyzing syllabus & building your dependency-ordered roadmap...")
                        }
                    }
                    is JourneyCreationState.DiagnosticReady -> {
                        AiDisclaimerBadge("AI Diagnostic Calibration")
                        Text(
                            text = "Answer these 4 questions so Master AI maps prerequisites accurately:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        creationState.questions.forEach { q ->
                            PaperCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${q.id + 1}. ${q.question}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    q.options.forEachIndexed { idx, opt ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            RadioButton(
                                                selected = diagnosticAnswers[q.id] == idx,
                                                onClick = { diagnosticAnswers[q.id] = idx }
                                            )
                                            Text(
                                                text = opt,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        if (creationState is JourneyCreationState.Error) {
                            ErrorBanner(message = creationState.message)
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            JourneyMode.entries.forEach { m ->
                                FilterChip(
                                    selected = mode == m,
                                    onClick = {
                                        mode = m
                                        if (m == JourneyMode.MASTERY) negativeRatio = 0.0
                                    },
                                    label = { Text(m.label) }
                                )
                            }
                        }

                        if (mode == JourneyMode.EXAM) {
                            Text(
                                text = "Exam Catalogue Presets (or type custom below)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MasteryEngine.examPresets.forEach { preset ->
                                    FilterChip(
                                        selected = subjectOrExam == preset.name,
                                        onClick = {
                                            subjectOrExam = preset.name
                                            negativeRatio = preset.defaultNegativeRatio
                                            targetScore = preset.defaultTargetLabel
                                            goal = preset.sampleSyllabusFocus
                                        },
                                        label = { Text(preset.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Popular Skill Presets (or type any subject/skill below)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "Chess",
                                    "Public Speaking",
                                    "Drawing",
                                    "Python Coding",
                                    "Cooking",
                                    "Yoga",
                                    "Rubik's Cube"
                                ).forEach { skillPreset ->
                                    FilterChip(
                                        selected = subjectOrExam == skillPreset,
                                        onClick = { subjectOrExam = skillPreset },
                                        label = { Text(skillPreset, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = subjectOrExam,
                            onValueChange = { subjectOrExam = it.take(120) },
                            label = {
                                Text(if (mode == JourneyMode.EXAM) "Exam Name" else "Subject or Skill")
                            },
                            placeholder = {
                                Text(
                                    if (mode == JourneyMode.EXAM) {
                                        "e.g., GATE CS, SAT, AWS SAA"
                                    } else {
                                        "e.g., Chess, Guitar, Rust Coding, Linear Algebra"
                                    }
                                )
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("journey_subject_input")
                        )

                        Text("Current Level", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Absolute Zero", "Beginner", "Intermediate", "Advanced").forEach { lvl ->
                                FilterChip(
                                    selected = level == lvl,
                                    onClick = { level = lvl },
                                    label = { Text(lvl) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = goal,
                            onValueChange = { goal = it.take(280) },
                            label = { Text("Goal / Focus Summary") },
                            placeholder = { Text("What do you want to master or crack?") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )

                        FilterChip(
                            selected = showSyllabusAnalyzer || syllabusText.isNotBlank(),
                            onClick = { showSyllabusAnalyzer = !showSyllabusAnalyzer },
                            leadingIcon = {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = {
                                Text(
                                    if (syllabusText.isNotBlank()) "Syllabus Analyzer (${syllabusText.length} chars)"
                                    else "Exam Syllabus Analyzer (Optional)"
                                )
                            },
                            modifier = Modifier.testTag("toggle_syllabus_analyzer")
                        )

                        if (showSyllabusAnalyzer || mode == JourneyMode.EXAM) {
                            OutlinedTextField(
                                value = syllabusText,
                                onValueChange = { syllabusText = it.take(2400) },
                                label = { Text("Paste Full Syllabus or Module Blueprint") },
                                placeholder = { Text("Paste exam units, weighted chapters, or subtopics. Master AI will extract prerequisites & weightage.") },
                                minLines = 3,
                                maxLines = 5,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("journey_syllabus_input")
                            )
                        }

                        if (mode == JourneyMode.EXAM) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = examDate,
                                    onValueChange = { examDate = it.take(40) },
                                    label = { Text("Exam Date") },
                                    placeholder = { Text("e.g., May 2027") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = targetScore,
                                    onValueChange = { targetScore = it.take(60) },
                                    label = { Text("Target Score") },
                                    placeholder = { Text("e.g., 95%+") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0.0 to "No negative", 0.25 to "-1/4 neg", 0.33 to "-1/3 neg").forEach { (ratio, label) ->
                                    FilterChip(
                                        selected = negativeRatio == ratio,
                                        onClick = { negativeRatio = ratio },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (creationState) {
                is JourneyCreationState.DiagnosticReady -> {
                    Button(
                        onClick = {
                            onCreateJourney(
                                mode,
                                subjectOrExam,
                                level,
                                goal,
                                examDate,
                                targetScore,
                                dailyHours,
                                negativeRatio,
                                creationState.questions,
                                diagnosticAnswers.toMap(),
                                syllabusText
                            )
                        },
                        modifier = Modifier.testTag("build_calibrated_roadmap_button")
                    ) {
                        Text("Build Roadmap")
                    }
                }
                else -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            enabled = !isBusy && subjectOrExam.isNotBlank(),
                            onClick = { onRunDiagnostic(subjectOrExam, mode, level) },
                            modifier = Modifier.testTag("run_diagnostic_button")
                        ) {
                            Icon(Icons.Rounded.Psychology, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Diagnostic")
                        }
                        Button(
                            enabled = !isBusy && subjectOrExam.isNotBlank(),
                            onClick = {
                                onCreateJourney(
                                    mode,
                                    subjectOrExam,
                                    level,
                                    goal,
                                    examDate,
                                    targetScore,
                                    dailyHours,
                                    negativeRatio,
                                    emptyList(),
                                    emptyMap(),
                                    syllabusText
                                )
                            },
                            modifier = Modifier.testTag("generate_roadmap_button")
                        ) {
                            Text("Generate")
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (!isBusy) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InstantSubjectRoadmapCard(
    subjectDraft: String,
    onSubjectDraftChange: (String) -> Unit,
    onGenerate: (String) -> Unit,
    onClear: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val suggestedSubjects = listOf("System Design", "Linear Algebra", "Rust", "Organic Chemistry")

    PaperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("instant_subject_roadmap_card"),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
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
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Instant Gemini Roadmap Preview",
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Text(
                text = "Enter any subject to generate a structured step-by-step mastery plan before saving it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = subjectDraft,
                onValueChange = { onSubjectDraftChange(it.take(120)) },
                label = { Text("Subject Name") },
                placeholder = { Text("e.g., Distributed Systems, Calculus, Python") },
                singleLine = true,
                trailingIcon = {
                    if (subjectDraft.isNotEmpty()) {
                        IconButton(
                            onClick = onClear,
                            modifier = Modifier.testTag("instant_subject_clear_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear subject")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        if (subjectDraft.isNotBlank()) onGenerate(subjectDraft)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("instant_subject_input")
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                suggestedSubjects.forEach { preset ->
                    FilterChip(
                        selected = subjectDraft.equals(preset, ignoreCase = true),
                        onClick = {
                            focusManager.clearFocus()
                            onGenerate(preset)
                        },
                        label = { Text(preset) },
                        modifier = Modifier.testTag("instant_subject_chip_${preset.lowercase().replace(" ", "_")}")
                    )
                }
            }
            Button(
                enabled = subjectDraft.isNotBlank(),
                onClick = {
                    focusManager.clearFocus()
                    onGenerate(subjectDraft)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("instant_subject_generate_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Generate Step-by-Step Roadmap")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkillLibraryQuickCard(
    onOpenCategory: (SkillCategory?) -> Unit,
    onSelectFeaturedSkill: (String) -> Unit
) {
    PaperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mastery_skill_library_card"),
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Non-Academic Skill Mastery Library",
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = "Launch curated Beginner -> Intermediate -> Advanced paths with deliberate practice routines across ${SkillCatalog.allSkills.size} real-world skills.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SkillCategory.entries.forEach { category ->
                    FilterChip(
                        selected = false,
                        onClick = { onOpenCategory(category) },
                        leadingIcon = {
                            Icon(
                                imageVector = categoryIcon(category),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(category.label) },
                        modifier = Modifier.testTag("mastery_skill_cat_${category.id}")
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Chess", "Coding", "Drawing", "Public Speaking", "Yoga", "Cooking", "Rubik's Cube", "Gardening").forEach { quick ->
                    FilterChip(
                        selected = false,
                        onClick = { onSelectFeaturedSkill(quick) },
                        label = { Text(quick) }
                    )
                }
            }
            Button(
                onClick = { onOpenCategory(null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("mastery_open_skills_catalog_button")
            ) {
                Text("Explore All ${SkillCatalog.allSkills.size} Curated Skills")
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

