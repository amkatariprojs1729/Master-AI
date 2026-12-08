package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.UiState
import com.example.core.rememberFocusModeController
import com.example.export.RoadmapExportEngine
import com.example.model.AssessmentType
import com.example.model.CharacterCast
import com.example.model.QuizModeKind
import com.example.ui.components.FocusLockStatusBar
import com.example.ui.components.FocusWardenAlertDialog
import com.example.ui.components.LearningRoadmapTimeline
import com.example.ui.components.RoadmapExportSheet
import com.example.viewmodel.ChatScope
import com.example.viewmodel.CoachTestSuggestion
import com.example.viewmodel.TopicQuizState
import com.example.viewmodel.WorkspaceViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceScreen(
    viewModel: WorkspaceViewModel,
    onBack: () -> Unit,
    onOpenMockExam: (String) -> Unit,
    onOpenMilestoneReward: () -> Unit = {}
) {
    val journeyState by viewModel.journeyState.collectAsStateWithLifecycle()
    val topicsState by viewModel.topicsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val activeTopic by viewModel.activeTopic.collectAsStateWithLifecycle()
    val progressivePlan by viewModel.progressiveQuizPlan.collectAsStateWithLifecycle()
    val teachingMode by viewModel.teachingMode.collectAsStateWithLifecycle()
    val lessonState by viewModel.lessonState.collectAsStateWithLifecycle()
    val remedialVideosState by viewModel.remedialVideosState.collectAsStateWithLifecycle()
    val tutorStreamState by viewModel.tutorStreamState.collectAsStateWithLifecycle()
    val quizState by viewModel.quizState.collectAsStateWithLifecycle()
    val updatingTopicId by viewModel.updatingTopicId.collectAsStateWithLifecycle()
    val roadmapStatusMessage by viewModel.roadmapStatusMessage.collectAsStateWithLifecycle()
    val chatScope by viewModel.chatScope.collectAsStateWithLifecycle()
    val chatSuggestedTest by viewModel.chatSuggestedTest.collectAsStateWithLifecycle()
    val practiceAttempts by viewModel.practiceAttempts.collectAsStateWithLifecycle()
    val aiRoutineState by viewModel.aiRoutineState.collectAsStateWithLifecycle()
    val streakDays by viewModel.streakDays.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // Compact: 0=Path, 1=Practice, 2=Coach, 3=Check; Wide right: 1=Practice, 2=Coach, 3=Check
    var showExportSheet by remember { mutableStateOf(false) }
    var userManualLock by remember { mutableStateOf(false) }
    val focusController = rememberFocusModeController()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val isQuizRunning = quizState is TopicQuizState.Active
    LaunchedEffect(isQuizRunning, userManualLock) {
        if (isQuizRunning || userManualLock) {
            if (!focusController.isFocusLockEnabled) {
                focusController.enableFocusLock()
            }
        } else if (focusController.isFocusLockEnabled) {
            focusController.disableFocusLock()
        }
    }

    BackHandler(enabled = focusController.isFocusLockEnabled) {
        focusController.flagEarlyExitAttempt()
    }

    LaunchedEffect(roadmapStatusMessage) {
        if (!roadmapStatusMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(roadmapStatusMessage!!)
            viewModel.clearRoadmapStatusMessage()
        }
    }

    val journey = (journeyState as? UiState.Success)?.data
    val topics = (topicsState as? UiState.Success)?.data.orEmpty()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()

    val launchSuggestedTest: (CoachTestSuggestion) -> Unit = { suggestion ->
        viewModel.dismissSuggestedTest()
        selectedTab = 3
        when (suggestion.quizKind) {
            QuizModeKind.FINAL_ASSESSMENT -> viewModel.startFinalAssessment25()
            QuizModeKind.MIXED_TEST -> viewModel.startMixedTest(
                selectedTopics = progressivePlan.coveredConcepts,
                questionCount = suggestion.questionCount
            )
            QuizModeKind.RETENTION_DRILL -> viewModel.startAssessment(AssessmentType.RETENTION_CHECK)
            QuizModeKind.CONCEPT_QUIZ -> viewModel.startAssessment(AssessmentType.TOPIC_CHECK)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (focusController.isFocusLockEnabled) {
                                focusController.flagEarlyExitAttempt()
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier.testTag("workspace_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = journey?.title ?: "Learning Workspace",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (journey != null) {
                            Text(
                                text = "${journey.masteryPercent}% Mastery • ${journey.masteredTopics}/${journey.totalTopics} topics",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                actions = {
                    if (journey != null) {
                        IconButton(
                            onClick = { showExportSheet = true },
                            modifier = Modifier.testTag("workspace_export_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileDownload,
                                contentDescription = "Export roadmap and AI guidance"
                            )
                        }
                        TextButton(
                            onClick = { onOpenMockExam(journey.id) },
                            modifier = Modifier.testTag("workspace_mock_exam_button")
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Mock")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            FocusLockStatusBar(
                isFocusLocked = focusController.isFocusLockEnabled,
                isScreenPinned = focusController.isScreenPinned,
                distractionCount = focusController.distractionCount,
                onToggleFocusLock = { wantLock ->
                    userManualLock = wantLock
                    if (wantLock) {
                        focusController.enableFocusLock()
                    } else if (!isQuizRunning) {
                        focusController.disableFocusLock()
                    } else {
                        focusController.flagEarlyExitAttempt()
                    }
                },
                onRequestScreenPin = { focusController.requestScreenPinning() },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val isWide = maxWidth >= 780.dp
            if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    LearningRoadmapTimeline(
                        journey = journey,
                        topicsState = topicsState,
                        activeTopicId = activeTopic?.id,
                        updatingTopicId = updatingTopicId,
                        onSelectTopic = { topic ->
                            viewModel.selectTopic(topic)
                            viewModel.setChatScope(ChatScope.TOPIC)
                        },
                        onToggleCompleted = { topic -> viewModel.toggleStepCompleted(topic) },
                        onUpdateStatus = { topic, newState -> viewModel.updateStepStatus(topic, newState) },
                        onAskAiRoadmap = {
                            viewModel.setChatScope(ChatScope.ROADMAP)
                            selectedTab = 2
                        },
                        modifier = Modifier
                            .width(360.dp)
                            .fillMaxHeight()
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        val wideRightTab = if (selectedTab in 1..3) selectedTab else 2
                        Column(modifier = Modifier.fillMaxSize()) {
                            SingleChoiceSegmentedButtonRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                listOf("Practice", "Lesson & Coach", "Quiz & Report").forEachIndexed { idx, label ->
                                    val tabIndex = idx + 1
                                    SegmentedButton(
                                        selected = wideRightTab == tabIndex,
                                        onClick = { selectedTab = tabIndex },
                                        shape = SegmentedButtonDefaults.itemShape(idx, 3),
                                        modifier = Modifier.testTag("workspace_wide_tab_$tabIndex")
                                    ) {
                                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            when (wideRightTab) {
                                1 -> PracticeRoutinePane(
                                    journey = journey,
                                    topics = topics,
                                    activeTopic = activeTopic,
                                    practiceAttempts = practiceAttempts,
                                    aiRoutineState = aiRoutineState,
                                    updatingTopicId = updatingTopicId,
                                    onUpdateTopicStatus = { topic, newState ->
                                        viewModel.updateStepStatus(topic, newState)
                                    },
                                    onSelectTopic = { topic -> viewModel.selectTopic(topic) },
                                    onGenerateAiRoutine = { stage -> viewModel.generateAiPracticeRoutine(stage) },
                                    onLogPracticeSession = { routine, completedCount, notes ->
                                        viewModel.logPracticeRoutineSession(routine, completedCount, notes)
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                                3 -> AdaptiveQuizPane(
                                    topic = activeTopic,
                                    allTopics = topics,
                                    progressivePlan = progressivePlan,
                                    quizState = quizState,
                                    onStartCheck = { viewModel.startAssessment(it) },
                                    onStartMixedTest = { chosen, count -> viewModel.startMixedTest(chosen, count) },
                                    onStartFinalAssessment25 = { viewModel.startFinalAssessment25() },
                                    onGoToQuestion = { viewModel.goToQuestion(it) },
                                    onSelectAnswer = { i, a -> viewModel.setQuizAnswer(i, a) },
                                    onRevealHint = { viewModel.revealHint(it) },
                                    onSubmit = { viewModel.submitAssessment() },
                                    onReset = { viewModel.resetQuiz() },
                                    onOpenMilestoneReward = onOpenMilestoneReward
                                )
                                else -> TutorAndLessonPane(
                                    journey = journey,
                                    roadmapTopics = topics,
                                    topic = activeTopic,
                                    progressivePlan = progressivePlan,
                                    chatScope = chatScope,
                                    teachingMode = teachingMode,
                                    lessonState = lessonState,
                                    remedialVideosState = remedialVideosState,
                                    messagesState = messagesState,
                                    tutorStreamState = tutorStreamState,
                                    suggestedTest = chatSuggestedTest,
                                    onSelectChatScope = { viewModel.setChatScope(it) },
                                    onSelectTeachingMode = { viewModel.setTeachingMode(it) },
                                    onGenerateLesson = { viewModel.generateOrRefreshLesson(it) },
                                    onFetchRemedialVideos = { viewModel.fetchRemedialVideosForActiveTopic() },
                                    onCompleteConceptAndQuiz = {
                                        selectedTab = 3
                                        viewModel.completeConceptAndStartQuiz()
                                    },
                                    onLaunchSuggestedTest = launchSuggestedTest,
                                    onDismissSuggestedTest = { viewModel.dismissSuggestedTest() },
                                    onSendMessage = { viewModel.sendTutorMessage(it) }
                                )
                            }
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        listOf("Path", "Practice", "Coach", "Quiz").forEachIndexed { index, label ->
                            SegmentedButton(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                shape = SegmentedButtonDefaults.itemShape(index, 4),
                                modifier = Modifier.testTag("workspace_tab_$index")
                            ) {
                                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    when (selectedTab) {
                        0 -> LearningRoadmapTimeline(
                            journey = journey,
                            topicsState = topicsState,
                            activeTopicId = activeTopic?.id,
                            updatingTopicId = updatingTopicId,
                            onSelectTopic = { topic ->
                                viewModel.selectTopic(topic)
                                viewModel.setChatScope(ChatScope.TOPIC)
                                selectedTab = 2
                            },
                            onToggleCompleted = { topic -> viewModel.toggleStepCompleted(topic) },
                            onUpdateStatus = { topic, newState -> viewModel.updateStepStatus(topic, newState) },
                            onAskAiRoadmap = {
                                viewModel.setChatScope(ChatScope.ROADMAP)
                                selectedTab = 2
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        1 -> PracticeRoutinePane(
                            journey = journey,
                            topics = topics,
                            activeTopic = activeTopic,
                            practiceAttempts = practiceAttempts,
                            aiRoutineState = aiRoutineState,
                            updatingTopicId = updatingTopicId,
                            onUpdateTopicStatus = { topic, newState ->
                                viewModel.updateStepStatus(topic, newState)
                            },
                            onSelectTopic = { topic -> viewModel.selectTopic(topic) },
                            onGenerateAiRoutine = { stage -> viewModel.generateAiPracticeRoutine(stage) },
                            onLogPracticeSession = { routine, completedCount, notes ->
                                viewModel.logPracticeRoutineSession(routine, completedCount, notes)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        2 -> TutorAndLessonPane(
                            journey = journey,
                            roadmapTopics = topics,
                            topic = activeTopic,
                            progressivePlan = progressivePlan,
                            chatScope = chatScope,
                            teachingMode = teachingMode,
                            lessonState = lessonState,
                            remedialVideosState = remedialVideosState,
                            messagesState = messagesState,
                            tutorStreamState = tutorStreamState,
                            suggestedTest = chatSuggestedTest,
                            onSelectChatScope = { viewModel.setChatScope(it) },
                            onSelectTeachingMode = { viewModel.setTeachingMode(it) },
                            onGenerateLesson = { viewModel.generateOrRefreshLesson(it) },
                            onFetchRemedialVideos = { viewModel.fetchRemedialVideosForActiveTopic() },
                            onCompleteConceptAndQuiz = {
                                selectedTab = 3
                                viewModel.completeConceptAndStartQuiz()
                            },
                            onLaunchSuggestedTest = launchSuggestedTest,
                            onDismissSuggestedTest = { viewModel.dismissSuggestedTest() },
                            onSendMessage = { viewModel.sendTutorMessage(it) },
                            modifier = Modifier.fillMaxSize()
                        )
                        else -> AdaptiveQuizPane(
                            topic = activeTopic,
                            allTopics = topics,
                            progressivePlan = progressivePlan,
                            quizState = quizState,
                            onStartCheck = { viewModel.startAssessment(it) },
                            onStartMixedTest = { chosen, count -> viewModel.startMixedTest(chosen, count) },
                            onStartFinalAssessment25 = { viewModel.startFinalAssessment25() },
                            onGoToQuestion = { viewModel.goToQuestion(it) },
                            onSelectAnswer = { i, a -> viewModel.setQuizAnswer(i, a) },
                            onRevealHint = { viewModel.revealHint(it) },
                            onSubmit = { viewModel.submitAssessment() },
                            onReset = { viewModel.resetQuiz() },
                            onOpenMilestoneReward = onOpenMilestoneReward,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
        }
    }

    if (showExportSheet && journey != null) {
        val exportBundle = remember(journey, topics, messages, activeTopic, lessonState) {
            RoadmapExportEngine.fromWorkspace(
                journey = journey,
                topics = topics,
                messages = messages,
                activeTopic = activeTopic,
                lessonState = lessonState
            )
        }
        RoadmapExportSheet(
            bundle = exportBundle,
            onDismiss = { showExportSheet = false },
            onExportComplete = { message ->
                coroutineScope.launch { snackbarHostState.showSnackbar(message) }
            },
            onExportError = { message ->
                coroutineScope.launch { snackbarHostState.showSnackbar(message) }
            }
        )
    }

    if (focusController.showDistractionWarning) {
        FocusWardenAlertDialog(
            title = "Distraction Flagged!",
            message = CharacterCast.wardenDistractionLine(streakDays, focusController.distractionCount),
            isDistractionFlag = true,
            onStayLockedIn = { focusController.dismissDistractionWarning(rePinScreen = false) },
            onPinScreen = { focusController.dismissDistractionWarning(rePinScreen = true) }
        )
    } else if (focusController.showEarlyExitWarning) {
        FocusWardenAlertDialog(
            title = "Leave Focus Block Early?",
            message = CharacterCast.wardenEarlyExitLine(streakDays),
            isDistractionFlag = false,
            onStayLockedIn = { focusController.dismissEarlyExitWarning() },
            onPinScreen = {
                focusController.dismissEarlyExitWarning()
                focusController.requestScreenPinning()
            },
            onAllowExit = {
                userManualLock = false
                focusController.disableFocusLock()
                if (isQuizRunning) {
                    viewModel.resetQuiz()
                } else {
                    onBack()
                }
            }
        )
    }
}
