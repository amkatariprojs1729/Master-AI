package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.core.UiState
import com.example.core.signOut
import com.example.data.MasterAiEngine
import com.example.data.MasterRepository
import com.example.model.JourneyMode
import com.example.model.SkillCategory
import com.example.ui.components.MilestoneRewardDialog
import com.example.ui.components.RoadmapCoachBottomSheet
import com.example.ui.components.SquadKickoffDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.JourneysAndExamsScreen
import com.example.ui.screens.MockExamScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProgressAndProfileScreen
import com.example.ui.screens.SkillCatalogScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.WorkspaceScreen
import com.example.viewmodel.ExamArenaViewModel
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.StudioViewModel
import com.example.viewmodel.WorkspaceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private object Routes {
    const val DASHBOARD = "dashboard"
    const val MASTERY = "mastery"
    const val EXAMS = "exams"
    const val STUDIO = "studio"
    const val PROGRESS = "progress"
    const val SKILLS_CATALOG = "skills_catalog?category={category}"
    const val WORKSPACE = "workspace/{journeyId}"
    const val MOCK_EXAM = "mock/{journeyId}"
}

private data class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topTabs = listOf(
    TopTab(Routes.DASHBOARD, "Home", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    TopTab(Routes.MASTERY, "Mastery", Icons.Rounded.MenuBook, Icons.Outlined.MenuBook),
    TopTab(Routes.EXAMS, "Exams", Icons.Rounded.School, Icons.Outlined.School),
    TopTab(Routes.STUDIO, "Studio", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    TopTab(Routes.PROGRESS, "Progress", Icons.Rounded.Assessment, Icons.Outlined.Assessment)
)

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName.orEmpty(),
                userEmail = user.email.orEmpty()
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val mainViewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                MainViewModel(
                    repository = MasterRepository(db),
                    aiEngine = MasterAiEngine(),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                    userEmail = userEmail
                )
            }
        }
    )

    val studioViewModel: StudioViewModel = viewModel(key = "${currentUserId}_studio")

    val profileState by mainViewModel.profileState.collectAsStateWithLifecycle()
    val journeysState by mainViewModel.journeysState.collectAsStateWithLifecycle()
    val topicsByJourney by mainViewModel.topicsByJourney.collectAsStateWithLifecycle()
    val attemptsState by mainViewModel.attemptsState.collectAsStateWithLifecycle()
    val recommendations by mainViewModel.recommendations.collectAsStateWithLifecycle()
    val todayReviews by mainViewModel.todayReviewQueue.collectAsStateWithLifecycle()
    val upcomingReviews by mainViewModel.upcomingReviewSchedule.collectAsStateWithLifecycle()
    val creationState by mainViewModel.creationState.collectAsStateWithLifecycle()
    val statusBanner by mainViewModel.statusBanner.collectAsStateWithLifecycle()
    val updatingTopicId by mainViewModel.updatingTopicId.collectAsStateWithLifecycle()
    val activeChatJourneyId by mainViewModel.activeChatJourneyId.collectAsStateWithLifecycle()
    val roadmapChatMessages by mainViewModel.roadmapChatMessages.collectAsStateWithLifecycle()
    val roadmapChatStreamState by mainViewModel.roadmapChatStreamState.collectAsStateWithLifecycle()
    val roadmapChatMode by mainViewModel.roadmapChatMode.collectAsStateWithLifecycle()
    val milestoneRewardState by mainViewModel.milestoneRewardState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        if (!statusBanner.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusBanner!!)
            mainViewModel.clearStatusBanner()
        }
    }

    // Wait for initial profile load; show OnboardingScreen if onboardingDone is false
    when (val pState = profileState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }
        is UiState.Success -> {
            val profile = pState.data
            if (profile != null && !profile.onboardingDone) {
                OnboardingScreen(
                    initialName = profile.displayName.ifBlank { userDisplayName },
                    onSaveProfile = { name, focus, goal, mode ->
                        mainViewModel.saveProfile(name, focus, goal, mode)
                    },
                    onSaveWithKickoff = { name, focus, goal, mode, streakDay, subject, level ->
                        mainViewModel.completeOnboardingWithKickoff(
                            displayName = name,
                            primaryFocus = focus,
                            dailyGoalMinutes = goal,
                            preferredTeachingMode = mode,
                            startingStreakDay = streakDay,
                            initialSubjectOrSkill = subject,
                            initialLevel = level
                        )
                    }
                )
                return
            }
        }
        is UiState.Error -> Unit
    }

    val profile = (profileState as? UiState.Success)?.data
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in topTabs.map { it.route }

    var showCreateDialog by remember { mutableStateOf(false) }
    var createMode by remember { mutableStateOf(JourneyMode.MASTERY) }
    var showMilestoneDialog by remember { mutableStateOf(false) }
    var showSquadKickoffDialog by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 720.dp && showTopLevelNav

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showTopLevelNav && !useNavRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        topTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(Routes.DASHBOARD) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        topTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(Routes.DASHBOARD) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.DASHBOARD,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Routes.DASHBOARD) {
                        DashboardScreen(
                            profile = profile,
                            journeysState = journeysState,
                            topicsByJourney = topicsByJourney,
                            attemptsState = attemptsState,
                            updatingTopicId = updatingTopicId,
                            recommendations = recommendations,
                            todayReviews = todayReviews,
                            upcomingReviews = upcomingReviews,
                            onDeferTopicReview = { jId, topic ->
                                mainViewModel.deferTopicReview(jId, topic, daysAhead = 1)
                            },
                            onUpdateStepStatus = { jId, topic, newState ->
                                mainViewModel.updateStepCompletionStatus(jId, topic, newState)
                            },
                            onOpenRoadmapChat = { jId ->
                                mainViewModel.openRoadmapChat(jId)
                            },
                            onOpenWorkspace = { journeyId, topicId ->
                                if (!topicId.isNullOrBlank()) {
                                    mainViewModel.selectActiveTopic(journeyId, topicId)
                                }
                                navController.navigate("workspace/$journeyId")
                            },
                            onCreateNewJourney = { mode ->
                                createMode = mode
                                mainViewModel.resetCreationState()
                                showCreateDialog = true
                                navController.navigate(
                                    if (mode == JourneyMode.EXAM) Routes.EXAMS else Routes.MASTERY
                                ) {
                                    popUpTo(Routes.DASHBOARD) { saveState = true }
                                    launchSingleTop = true
                                }
                            },
                            onOpenMockExam = { journeyId ->
                                navController.navigate("mock/$journeyId")
                            },
                            onOpenStudio = { mode ->
                                studioViewModel.selectMode(mode)
                                navController.navigate(Routes.STUDIO) {
                                    popUpTo(Routes.DASHBOARD) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onOpenSkillCatalog = { category ->
                                mainViewModel.resetCreationState()
                                val catArg = category?.id.orEmpty()
                                navController.navigate("skills_catalog?category=$catArg")
                            },
                            onOpenMilestoneReward = {
                                mainViewModel.resetMilestoneRewardState()
                                showMilestoneDialog = true
                            },
                            onOpenSquadKickoff = {
                                showSquadKickoffDialog = true
                            }
                        )
                    }

                    composable(Routes.MASTERY) {
                        JourneysAndExamsScreen(
                            modeFilter = JourneyMode.MASTERY,
                            journeysState = journeysState,
                            creationState = creationState,
                            showCreateDialog = showCreateDialog && createMode == JourneyMode.MASTERY,
                            onSetShowCreateDialog = { open ->
                                createMode = JourneyMode.MASTERY
                                showCreateDialog = open
                            },
                            onOpenWorkspace = { journeyId ->
                                navController.navigate("workspace/$journeyId")
                            },
                            onOpenMockExam = { journeyId ->
                                navController.navigate("mock/$journeyId")
                            },
                            onDeleteJourney = { mainViewModel.deleteJourney(it) },
                            onRunDiagnostic = { s, m, l -> mainViewModel.generateDiagnostic(s, m, l) },
                            onCreateJourney = { m, s, l, g, ed, ts, dh, nr, dq, da, syl ->
                                mainViewModel.createJourney(m, s, l, g, ed, ts, dh, nr, dq, da, syl)
                            },
                            onSaveGeneratedRoadmap = { subject, level, roadmap ->
                                mainViewModel.saveGeneratedRoadmap(subject, level, roadmap)
                            },
                            onOpenSkillCatalog = { category ->
                                mainViewModel.resetCreationState()
                                val catArg = category?.id.orEmpty()
                                navController.navigate("skills_catalog?category=$catArg")
                            },
                            onResetCreation = { mainViewModel.resetCreationState() }
                        )
                    }

                    composable(Routes.EXAMS) {
                        JourneysAndExamsScreen(
                            modeFilter = JourneyMode.EXAM,
                            journeysState = journeysState,
                            creationState = creationState,
                            showCreateDialog = showCreateDialog && createMode == JourneyMode.EXAM,
                            onSetShowCreateDialog = { open ->
                                createMode = JourneyMode.EXAM
                                showCreateDialog = open
                            },
                            onOpenWorkspace = { journeyId ->
                                navController.navigate("workspace/$journeyId")
                            },
                            onOpenMockExam = { journeyId ->
                                navController.navigate("mock/$journeyId")
                            },
                            onDeleteJourney = { mainViewModel.deleteJourney(it) },
                            onRunDiagnostic = { s, m, l -> mainViewModel.generateDiagnostic(s, m, l) },
                            onCreateJourney = { m, s, l, g, ed, ts, dh, nr, dq, da, syl ->
                                mainViewModel.createJourney(m, s, l, g, ed, ts, dh, nr, dq, da, syl)
                            },
                            onResetCreation = { mainViewModel.resetCreationState() }
                        )
                    }

                    composable(Routes.STUDIO) {
                        StudioScreen(
                            studioViewModel = studioViewModel,
                            journeysState = journeysState,
                            topicsByJourney = topicsByJourney
                        )
                    }

                    composable(Routes.PROGRESS) {
                        ProgressAndProfileScreen(
                            profile = profile,
                            topicsByJourney = topicsByJourney,
                            attemptsState = attemptsState,
                            onUpdateProfile = { name, focus, goal, mode ->
                                mainViewModel.saveProfile(name, focus, goal, mode)
                            },
                            onSignOut = {
                                signOut(credentialManager = credentialManager, scope = scope)
                            }
                        )
                    }

                    composable(
                        route = Routes.SKILLS_CATALOG,
                        arguments = listOf(
                            navArgument("category") {
                                type = NavType.StringType
                                defaultValue = ""
                                nullable = true
                            }
                        )
                    ) { entry ->
                        val catId = entry.arguments?.getString("category")
                        SkillCatalogScreen(
                            initialCategory = SkillCategory.fromId(catId),
                            journeysState = journeysState,
                            creationState = creationState,
                            onBack = { navController.popBackStack() },
                            onOpenWorkspace = { journeyId ->
                                navController.navigate("workspace/$journeyId")
                            },
                            onStartSkillPath = { skill, variant, level, customizeWithAi ->
                                mainViewModel.startCuratedSkillPath(
                                    skill = skill,
                                    selectedVariant = variant,
                                    level = level,
                                    customizeWithAi = customizeWithAi
                                )
                            },
                            onResetCreation = { mainViewModel.resetCreationState() }
                        )
                    }

                    composable(
                        route = Routes.WORKSPACE,
                        arguments = listOf(navArgument("journeyId") { type = NavType.StringType })
                    ) { entry ->
                        val journeyId = entry.arguments?.getString("journeyId").orEmpty()
                        val workspaceVm: WorkspaceViewModel = viewModel(
                            key = "${currentUserId}_ws_$journeyId",
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY])
                                    val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                    WorkspaceViewModel(
                                        repository = MasterRepository(db),
                                        aiEngine = MasterAiEngine(),
                                        currentUserId = currentUserId,
                                        journeyId = journeyId
                                    )
                                }
                            }
                        )
                        WorkspaceScreen(
                            viewModel = workspaceVm,
                            onBack = { navController.popBackStack() },
                            onOpenMockExam = { id -> navController.navigate("mock/$id") },
                            onOpenMilestoneReward = {
                                mainViewModel.resetMilestoneRewardState()
                                showMilestoneDialog = true
                            }
                        )
                    }

                    composable(
                        route = Routes.MOCK_EXAM,
                        arguments = listOf(navArgument("journeyId") { type = NavType.StringType })
                    ) { entry ->
                        val journeyId = entry.arguments?.getString("journeyId").orEmpty()
                        val examVm: ExamArenaViewModel = viewModel(
                            key = "${currentUserId}_mock_$journeyId",
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY])
                                    val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                    ExamArenaViewModel(
                                        repository = MasterRepository(db),
                                        aiEngine = MasterAiEngine(),
                                        currentUserId = currentUserId,
                                        journeyId = journeyId
                                    )
                                }
                            }
                        )
                        MockExamScreen(
                            viewModel = examVm,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }

        val chatJourney = activeChatJourneyId?.let { id ->
            (journeysState as? UiState.Success)?.data?.firstOrNull { it.id == id }
        }
        if (chatJourney != null) {
            RoadmapCoachBottomSheet(
                journey = chatJourney,
                roadmapTopics = topicsByJourney[chatJourney.id].orEmpty(),
                teachingMode = roadmapChatMode,
                messagesState = roadmapChatMessages,
                streamState = roadmapChatStreamState,
                onSelectMode = { mainViewModel.setRoadmapChatMode(it) },
                onSendMessage = { mainViewModel.sendRoadmapChatMessage(it) },
                onDismiss = { mainViewModel.closeRoadmapChat() }
            )
        }

        if (showMilestoneDialog) {
            MilestoneRewardDialog(
                streakDays = (profile?.streakDays ?: 7L).coerceAtLeast(7L),
                rewardState = milestoneRewardState,
                onClaimReward = { type, customTopic ->
                    mainViewModel.claimMilestoneReward(
                        rewardType = type,
                        streakDays = (profile?.streakDays ?: 7L).coerceAtLeast(7L),
                        customAdvancedTopic = customTopic
                    )
                },
                onResetReward = { mainViewModel.resetMilestoneRewardState() },
                onDismiss = { showMilestoneDialog = false }
            )
        }

        if (showSquadKickoffDialog) {
            SquadKickoffDialog(
                initialStreakDays = profile?.streakDays ?: 1L,
                onConfirmKickoff = { streakDay, subjectOrSkill, level ->
                    showSquadKickoffDialog = false
                    mainViewModel.setStartingStreakDay(streakDay)
                    if (subjectOrSkill.isNotBlank()) {
                        mainViewModel.createJourney(
                            mode = JourneyMode.MASTERY,
                            subjectOrExam = subjectOrSkill,
                            level = level,
                            goal = "Master $subjectOrSkill with focus blocks and progressive quizzes",
                            examDateLabel = "",
                            targetScoreLabel = "",
                            dailyHours = 1.0,
                            negativeMarkingRatio = 0.0
                        )
                        navController.navigate(Routes.MASTERY) {
                            popUpTo(Routes.DASHBOARD) { saveState = true }
                            launchSingleTop = true
                        }
                    }
                },
                onDismiss = { showSquadKickoffDialog = false }
            )
        }
    }
}
