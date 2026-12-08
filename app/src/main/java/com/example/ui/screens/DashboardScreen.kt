package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.domain.MasteryEngine
import com.example.model.AssessmentAttempt
import com.example.model.CharacterCast
import com.example.model.DashboardStreakSummary
import com.example.model.JourneyMode
import com.example.model.LearnerProfile
import com.example.model.LearningJourney
import com.example.model.MasteryState
import com.example.model.ReviewUrgency
import com.example.model.RoadmapTopic
import com.example.model.SkillCatalog
import com.example.model.SkillCategory
import com.example.model.SpacedReviewItem
import com.example.model.StreakMilestoneStatus
import com.example.model.StudyRecommendation
import com.example.ui.components.AttentionQuoteHighlightCard
import com.example.ui.components.CharacterAvatar
import com.example.ui.components.CourseConfidenceQuoteCard
import com.example.ui.components.EmbeddedSubjectRoadmapSection
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.MasteryAnalyticsSection
import com.example.ui.components.PaperCard
import com.example.ui.components.RetentionMeter
import com.example.ui.components.SectionHeader
import com.example.ui.components.StreakMilestoneUnlockCard
import com.example.viewmodel.StudioMode

@Composable
fun DashboardScreen(
    profile: LearnerProfile?,
    journeysState: UiState<List<LearningJourney>>,
    topicsByJourney: Map<String, List<RoadmapTopic>>,
    attemptsState: UiState<List<AssessmentAttempt>>,
    updatingTopicId: String?,
    recommendations: List<StudyRecommendation>,
    todayReviews: List<SpacedReviewItem>,
    upcomingReviews: List<SpacedReviewItem>,
    onDeferTopicReview: (String, RoadmapTopic) -> Unit,
    onUpdateStepStatus: (String, RoadmapTopic, MasteryState) -> Unit,
    onOpenRoadmapChat: (String) -> Unit,
    onOpenWorkspace: (String, String?) -> Unit,
    onCreateNewJourney: (JourneyMode) -> Unit,
    onOpenMockExam: (String) -> Unit,
    onOpenStudio: (StudioMode) -> Unit,
    onOpenSkillCatalog: (SkillCategory?) -> Unit = {},
    onOpenMilestoneReward: () -> Unit = {},
    onOpenSquadKickoff: () -> Unit = {}
) {
    val activeJourneys = (journeysState as? UiState.Success)?.data.orEmpty()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val trimmedQuery = searchQuery.trim()
    val isSearching = trimmedQuery.isNotEmpty()

    val filteredJourneys = remember(activeJourneys, topicsByJourney, trimmedQuery) {
        if (trimmedQuery.isEmpty()) {
            activeJourneys
        } else {
            activeJourneys.filter { journey ->
                val matchesJourney =
                    journey.title.contains(trimmedQuery, ignoreCase = true) ||
                        journey.subjectOrExam.contains(trimmedQuery, ignoreCase = true) ||
                        journey.goalSummary.contains(trimmedQuery, ignoreCase = true) ||
                        journey.currentLevel.contains(trimmedQuery, ignoreCase = true) ||
                        journey.modeEnum.label.contains(trimmedQuery, ignoreCase = true)
                val matchesTopics = topicsByJourney[journey.id].orEmpty().any { topic ->
                    topic.title.contains(trimmedQuery, ignoreCase = true) ||
                        topic.chapterTitle.contains(trimmedQuery, ignoreCase = true)
                }
                matchesJourney || matchesTopics
            }
        }
    }

    val filteredJourneyIds = remember(filteredJourneys) {
        filteredJourneys.map { it.id }.toSet()
    }
    val visibleRecommendations = remember(recommendations, filteredJourneyIds, isSearching) {
        if (!isSearching) recommendations else recommendations.filter { it.journeyId in filteredJourneyIds }
    }
    val visibleTodayReviews = remember(todayReviews, filteredJourneyIds, isSearching) {
        if (!isSearching) todayReviews else todayReviews.filter { it.journeyId in filteredJourneyIds }
    }
    val visibleUpcomingReviews = remember(upcomingReviews, filteredJourneyIds, isSearching) {
        if (!isSearching) upcomingReviews else upcomingReviews.filter { it.journeyId in filteredJourneyIds }
    }

    var selectedRoadmapJourneyId by remember(filteredJourneys.map { it.id }) {
        mutableStateOf(filteredJourneys.firstOrNull()?.id)
    }

    val selectedCourseJourney = remember(activeJourneys, filteredJourneys, selectedRoadmapJourneyId, isSearching) {
        val pool = if (isSearching) filteredJourneys else activeJourneys
        pool.firstOrNull { it.id == selectedRoadmapJourneyId } ?: pool.firstOrNull()
    }
    val selectedCourseActiveTopic = remember(selectedCourseJourney, topicsByJourney) {
        val list = selectedCourseJourney?.let { topicsByJourney[it.id].orEmpty() }.orEmpty()
        list.firstOrNull { it.masteryEnum != MasteryState.MASTERED } ?: list.firstOrNull()
    }

    val streakSummary = remember(profile) {
        MasteryEngine.computeDashboardStreakSummary(profile)
    }
    val milestoneStatus = remember(streakSummary.activeStreakDays) {
        MasteryEngine.evaluateStreakMilestone(streakSummary.activeStreakDays)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                HeroDashboardBanner(
                    profile = profile,
                    streakSummary = streakSummary,
                    onCreateMastery = { onCreateNewJourney(JourneyMode.MASTERY) },
                    onCreateExam = { onCreateNewJourney(JourneyMode.EXAM) }
                )
            }

            item(key = "home_attention_quote_highlight") {
                AttentionQuoteHighlightCard()
            }

            if (milestoneStatus.isMilestoneDay) {
                item(key = "streak_milestone_unlock_card") {
                    StreakMilestoneUnlockCard(
                        streakDays = streakSummary.activeStreakDays,
                        onOpenRewardChooser = onOpenMilestoneReward
                    )
                }
            }

            item(key = "coaching_squad_kickoff_banner") {
                CoachingSquadKickoffCard(
                    streakDays = streakSummary.activeStreakDays,
                    milestoneStatus = milestoneStatus,
                    onOpenSquadKickoff = onOpenSquadKickoff
                )
            }

            item(key = "learning_streak_card") {
                LearningStreakCard(
                    streakSummary = streakSummary,
                    milestoneStatus = milestoneStatus,
                    lastStudyDate = profile?.lastStudyDate.orEmpty(),
                    primaryJourney = activeJourneys.firstOrNull(),
                    onContinueStudy = { journey -> onOpenWorkspace(journey.id, null) },
                    onStartMock = { journey -> onOpenMockExam(journey.id) }
                )
            }

            item(key = "multimodal_studio_quick_strip") {
                MultimodalStudioQuickStrip(onOpenStudio = onOpenStudio)
            }

            item(key = "skill_categories_spotlight") {
                SkillCategoriesSpotlightCard(onOpenSkillCatalog = onOpenSkillCatalog)
            }

            if (activeJourneys.isNotEmpty()) {
                item(key = "dashboard_roadmap_search_bar") {
                    DashboardRoadmapSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        totalCount = activeJourneys.size,
                        matchedCount = filteredJourneys.size
                    )
                }
            }

            // When searching, surface matching active roadmaps immediately below the search bar
            if (isSearching) {
                item {
                    SectionHeader(
                        title = "Matching Subject Roadmaps",
                        subtitle = "${filteredJourneys.size} of ${activeJourneys.size} active path(s) match \"$trimmedQuery\"",
                        trailing = {
                            TextButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("dashboard_search_reset_button")
                            ) {
                                Text("Clear")
                            }
                        }
                    )
                }

                if (filteredJourneys.isEmpty()) {
                    item(key = "dashboard_search_empty") {
                        EmptyStateCard(
                            icon = Icons.Rounded.SearchOff,
                            title = "No matching roadmaps",
                            subtitle = "No active subjects, exam tracks, or topics matched \"$trimmedQuery\". Try another keyword or clear your search.",
                            action = {
                                OutlinedButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Show All Roadmaps")
                                }
                            }
                        )
                    }
                } else {
                    items(filteredJourneys, key = { "search_${it.id}" }) { journey ->
                        JourneyOverviewCard(
                            journey = journey,
                            onOpen = { onOpenWorkspace(journey.id, null) },
                            onStartMock = { onOpenMockExam(journey.id) }
                        )
                    }

                    item {
                        SectionHeader(
                            title = "Subject Learning Roadmap",
                            subtitle = "Step-by-step progress synced with Firestore"
                        )
                    }
                    item(key = "embedded_subject_roadmap_filtered") {
                        EmbeddedSubjectRoadmapSection(
                            journeys = filteredJourneys,
                            selectedJourneyId = selectedRoadmapJourneyId,
                            topicsByJourney = topicsByJourney,
                            updatingTopicId = updatingTopicId,
                            onSelectJourney = { selectedRoadmapJourneyId = it },
                            onToggleStepStatus = onUpdateStepStatus,
                            onOpenWorkspace = onOpenWorkspace,
                            onAskAiRoadmap = onOpenRoadmapChat
                        )
                    }
                    if (selectedCourseJourney != null) {
                        item(key = "dashboard_course_quote_filtered") {
                            CourseConfidenceQuoteCard(
                                journey = selectedCourseJourney,
                                activeTopic = selectedCourseActiveTopic
                            )
                        }
                    }
                }
            } else {
                if (activeJourneys.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "Mastery & Learning Trends",
                            subtitle = "Cross-subject mastery composition, accuracy curves & 7-day memory forecast"
                        )
                    }
                    item(key = "mastery_analytics_charts") {
                        MasteryAnalyticsSection(
                            journeys = activeJourneys,
                            topicsByJourney = topicsByJourney,
                            attemptsState = attemptsState,
                            onOpenWorkspace = { jId -> onOpenWorkspace(jId, null) }
                        )
                    }
                }

                item {
                    SectionHeader(
                        title = "Today's Spaced Review Queue",
                        subtitle = "Topics suggested today from your last mastery test results & Firestore review dates",
                        trailing = if (visibleTodayReviews.isNotEmpty()) {
                            {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "${visibleTodayReviews.size} due today",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        } else null
                    )
                }

                item(key = "spaced_repetition_queue_section") {
                    SpacedRepetitionQueueSection(
                        todayItems = visibleTodayReviews,
                        upcomingItems = visibleUpcomingReviews,
                        updatingTopicId = updatingTopicId,
                        onReviewNow = { item -> onOpenWorkspace(item.journeyId, item.topic.id) },
                        onDeferTomorrow = { item -> onDeferTopicReview(item.journeyId, item.topic) }
                    )
                }

                item {
                    SectionHeader(
                        title = "Next Recommended Steps",
                        subtitle = "Priority topics across active roadmaps"
                    )
                }

                if (visibleRecommendations.isEmpty()) {
                    item {
                        PaperCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Create a Mastery Roadmap or Exam Prep track to unlock personalized next-step and retention scheduling.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(visibleRecommendations, key = { "${it.journeyId}_${it.topicId}" }) { rec ->
                                RecommendationCard(
                                    rec = rec,
                                    onClick = { onOpenWorkspace(rec.journeyId, rec.topicId) }
                                )
                            }
                        }
                    }
                }

                if (activeJourneys.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = "Subject Learning Roadmap",
                            subtitle = "Step-by-step progress synced with Firestore"
                        )
                    }
                    item(key = "embedded_subject_roadmap") {
                        EmbeddedSubjectRoadmapSection(
                            journeys = activeJourneys,
                            selectedJourneyId = selectedRoadmapJourneyId,
                            topicsByJourney = topicsByJourney,
                            updatingTopicId = updatingTopicId,
                            onSelectJourney = { selectedRoadmapJourneyId = it },
                            onToggleStepStatus = onUpdateStepStatus,
                            onOpenWorkspace = onOpenWorkspace,
                            onAskAiRoadmap = onOpenRoadmapChat
                        )
                    }
                    if (selectedCourseJourney != null) {
                        item(key = "dashboard_course_quote") {
                            CourseConfidenceQuoteCard(
                                journey = selectedCourseJourney,
                                activeTopic = selectedCourseActiveTopic
                            )
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = "Active Learning Paths",
                        subtitle = "Continue your roadmaps and exam tracks"
                    )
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
                        val journeys = journeysState.data
                        if (journeys.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.MenuBook,
                                    title = "No active journeys yet",
                                    subtitle = "Start a Subject Mastery roadmap or configure an Exam Preparation track with an AI diagnostic.",
                                    action = {
                                        Button(
                                            onClick = { onCreateNewJourney(JourneyMode.MASTERY) },
                                            modifier = Modifier.testTag("empty_start_journey_button")
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Start First Roadmap")
                                        }
                                    }
                                )
                            }
                        } else {
                            items(journeys, key = { it.id }) { journey ->
                                JourneyOverviewCard(
                                    journey = journey,
                                    onOpen = { onOpenWorkspace(journey.id, null) },
                                    onStartMock = { onOpenMockExam(journey.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardRoadmapSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    totalCount: Int,
    matchedCount: Int
) {
    val focusManager = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { onQueryChange(it.take(80)) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dashboard_search_input"),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            placeholder = {
                Text(
                    text = "Search active subjects, exam tracks, or topics...",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search roadmaps",
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.testTag("dashboard_search_clear")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search"
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            )
        )
        if (query.isNotBlank()) {
            Text(
                text = "$matchedCount of $totalCount subject roadmap(s) matched",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun SpacedRepetitionQueueSection(
    todayItems: List<SpacedReviewItem>,
    upcomingItems: List<SpacedReviewItem>,
    updatingTopicId: String?,
    onReviewNow: (SpacedReviewItem) -> Unit,
    onDeferTomorrow: (SpacedReviewItem) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("spaced_review_queue_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (todayItems.isEmpty()) {
            PaperCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "No spaced reviews due today",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = if (upcomingItems.isNotEmpty()) {
                                "Next scheduled review: ${upcomingItems.first().topic.title} (${upcomingItems.first().dueLabel})."
                            } else {
                                "Take a Mastery Check on any topic to schedule its optimal review interval in Firestore."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            todayItems.take(5).forEach { item ->
                val isBusy = updatingTopicId == item.topic.id
                val badgeColor = when (item.urgency) {
                    ReviewUrgency.NEEDS_REBUILD -> MaterialTheme.colorScheme.errorContainer
                    ReviewUrgency.OVERDUE -> MaterialTheme.colorScheme.secondaryContainer
                    ReviewUrgency.DUE_TODAY, ReviewUrgency.UPCOMING -> MaterialTheme.colorScheme.primaryContainer
                }
                val badgeTextColor = when (item.urgency) {
                    ReviewUrgency.NEEDS_REBUILD -> MaterialTheme.colorScheme.onErrorContainer
                    ReviewUrgency.OVERDUE -> MaterialTheme.colorScheme.onSecondaryContainer
                    ReviewUrgency.DUE_TODAY, ReviewUrgency.UPCOMING -> MaterialTheme.colorScheme.onPrimaryContainer
                }
                PaperCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("spaced_review_card_${item.topic.id}")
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
                                color = badgeColor
                            ) {
                                Text(
                                    text = "${item.urgency.label} • ${item.dueLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = badgeTextColor,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = item.subjectOrExam,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = item.topic.title,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = item.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        RetentionMeter(
                            retentionPercent = item.predictedRetentionPercent,
                            label = "Predicted Memory Recall"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onReviewNow(item) },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("spaced_review_now_${item.topic.id}")
                            ) {
                                Icon(Icons.Rounded.EventRepeat, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Review Now")
                            }
                            OutlinedButton(
                                onClick = { onDeferTomorrow(item) },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("spaced_review_defer_${item.topic.id}")
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Defer +1d")
                            }
                        }
                    }
                }
            }
        }

        if (upcomingItems.isNotEmpty()) {
            Text(
                text = "Upcoming Spaced Schedule (Firestore)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(upcomingItems, key = { "upcoming_${it.journeyId}_${it.topic.id}" }) { upcoming ->
                    PaperCard(
                        onClick = { onReviewNow(upcoming) },
                        modifier = Modifier.width(210.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = upcoming.dueLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = upcoming.topic.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${upcoming.subjectOrExam} • ${upcoming.predictedRetentionPercent}% recall",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroDashboardBanner(
    profile: LearnerProfile?,
    streakSummary: DashboardStreakSummary,
    onCreateMastery: () -> Unit,
    onCreateExam: () -> Unit
) {
    val name = profile?.displayName?.split(" ")?.firstOrNull().orEmpty().ifBlank { "Scholar" }
    val streak = streakSummary.activeStreakDays
    val mins = profile?.totalStudyMinutes ?: 0L
    val goal = profile?.dailyGoalMinutes ?: 45L

    PaperCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.primary
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "WELCOME BACK, ${name.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Ready to build mastery?",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                        modifier = Modifier.testTag("hero_streak_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Study streak",
                                tint = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${streak}d streak",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }

                Text(
                    text = "Logged $mins study mins • Daily goal $goal min • Mode: ${profile?.teachingModeEnum?.shortLabel ?: "Deep"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onCreateMastery,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dashboard_new_mastery_button")
                    ) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New Subject", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    FilledTonalButton(
                        onClick = onCreateExam,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dashboard_new_exam_button")
                    ) {
                        Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New Exam", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun CoachingSquadKickoffCard(
    streakDays: Long,
    milestoneStatus: StreakMilestoneStatus,
    onOpenSquadKickoff: () -> Unit
) {
    PaperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_squad_kickoff_card"),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
                CharacterCast.allCharacters.forEach { character ->
                    CharacterAvatar(character = character, size = 34.dp)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Coach Squad & Focus Guard",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (milestoneStatus.isMilestoneDay) {
                        "Day $streakDays milestone active! Pick your topic, level, or claim reward."
                    } else {
                        "Set subject, level, focus rules & streak day (${milestoneStatus.daysUntilNextMilestone}d to 7-day reward)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FilledTonalButton(
                onClick = onOpenSquadKickoff,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("open_squad_kickoff_button")
            ) {
                Text("Squad Setup")
            }
        }
    }
}

@Composable
private fun LearningStreakCard(
    streakSummary: DashboardStreakSummary,
    milestoneStatus: StreakMilestoneStatus,
    lastStudyDate: String,
    primaryJourney: LearningJourney?,
    onContinueStudy: (LearningJourney) -> Unit,
    onStartMock: (LearningJourney) -> Unit
) {
    val badgeBg = when {
        streakSummary.studiedToday -> MaterialTheme.colorScheme.primaryContainer
        streakSummary.isAtRiskToday -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val badgeFg = when {
        streakSummary.studiedToday -> MaterialTheme.colorScheme.onPrimaryContainer
        streakSummary.isAtRiskToday -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    PaperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_learning_streak_card"),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (streakSummary.activeStreakDays > 0L) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Learning streak counter",
                                tint = if (streakSummary.activeStreakDays > 0L) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "LEARNING STREAK",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${streakSummary.activeStreakDays} ${if (streakSummary.activeStreakDays == 1L) "Day" else "Days"}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("streak_count_value")
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeBg,
                    modifier = Modifier.testTag("streak_status_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (streakSummary.studiedToday) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = badgeFg,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = streakSummary.statusTitle,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeFg
                        )
                    }
                }
            }

            Text(
                text = streakSummary.statusSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("streak_week_strip"),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                streakSummary.weekSlots.forEach { slot ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = slot.dayInitial,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (slot.isToday) FontWeight.Bold else FontWeight.Medium,
                            color = if (slot.isToday) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Surface(
                            shape = CircleShape,
                            color = when {
                                slot.isCompleted -> MaterialTheme.colorScheme.primary
                                slot.isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = if (slot.isToday && !slot.isCompleted) {
                                BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                            } else {
                                null
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (slot.isCompleted) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Studied on ${slot.dateString}",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Text(
                                        text = slot.dayNumber,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (slot.isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = if (slot.isToday) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = buildString {
                        if (lastStudyDate.isNotBlank()) {
                            append("Last synced: $lastStudyDate")
                        } else {
                            append("Syncs on roadmap task or mock completion")
                        }
                        if (milestoneStatus.isMilestoneDay) {
                            append(" • Milestone Reward Ready!")
                        } else {
                            append(" • ${milestoneStatus.daysUntilNextMilestone}d to 7–8d milestone reward")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (!streakSummary.studiedToday && primaryJourney != null) {
                    Spacer(Modifier.width(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = { onContinueStudy(primaryJourney) },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("streak_complete_task_button")
                        ) {
                            Text("Study Task", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onStartMock(primaryJourney) },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("streak_take_mock_button")
                        ) {
                            Text("Mock", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MultimodalStudioQuickStrip(
    onOpenStudio: (StudioMode) -> Unit
) {
    PaperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_studio_quick_strip"),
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
                    text = "Multimodal AI Studio",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onOpenStudio(StudioMode.IMAGE) },
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_launch_studio_image")
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Images", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { onOpenStudio(StudioMode.VOICE) },
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_launch_studio_voice")
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Voice", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { onOpenStudio(StudioMode.VIDEO) },
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_launch_studio_video")
                ) {
                    Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Video", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkillCategoriesSpotlightCard(
    onOpenSkillCatalog: (SkillCategory?) -> Unit
) {
    PaperCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_skill_spotlight_card"),
        containerColor = MaterialTheme.colorScheme.surface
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
                        imageVector = Icons.Rounded.Workspaces,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Real-World Skill Mastery Library",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${SkillCatalog.allSkills.size} structured paths across Mind, Creative, Career & Hands-On skills",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SkillCategory.entries.forEach { category ->
                    OutlinedButton(
                        onClick = { onOpenSkillCatalog(category) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("dashboard_skill_cat_${category.id}")
                    ) {
                        Icon(
                            imageVector = categoryIcon(category),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(category.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            FilledTonalButton(
                onClick = { onOpenSkillCatalog(null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("dashboard_open_skills_catalog_button")
            ) {
                Text("Browse All ${SkillCatalog.allSkills.size} Skill Paths & Routines")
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

@Composable
private fun RecommendationCard(
    rec: StudyRecommendation,
    onClick: () -> Unit
) {
    val container = if (rec.isUrgent) {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    PaperCard(
        onClick = onClick,
        modifier = Modifier
            .width(268.dp)
            .testTag("recommendation_card_${rec.topicId}"),
        containerColor = container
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
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = rec.actionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (rec.predictedRetentionPercent > 0) {
                    Text(
                        text = "${rec.predictedRetentionPercent}% retention",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = rec.topicTitle,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${rec.journeyTitle} • ${rec.reason}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun JourneyOverviewCard(
    journey: LearningJourney,
    onOpen: () -> Unit,
    onStartMock: () -> Unit
) {
    PaperCard(
        onClick = onOpen,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("journey_card_${journey.id}")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = if (journey.modeEnum == JourneyMode.EXAM) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    }
                ) {
                    Text(
                        text = journey.modeEnum.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (journey.modeEnum == JourneyMode.EXAM) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "${journey.masteredTopics}/${journey.totalTopics} mastered",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column {
                Text(
                    text = journey.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (journey.modeEnum == JourneyMode.EXAM && journey.examDateLabel.isNotBlank()) {
                        "${journey.subjectOrExam} • Target: ${journey.targetScoreLabel.ifBlank { "Top rank" }} • Exam: ${journey.examDateLabel}"
                    } else {
                        journey.goalSummary.ifBlank { journey.subjectOrExam }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            RetentionMeter(
                retentionPercent = journey.masteryPercent.toInt(),
                label = if (journey.modeEnum == JourneyMode.EXAM) {
                    "Syllabus Mastery (Readiness ${journey.readinessScore}%)"
                } else {
                    "Overall Mastery"
                }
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
                    Text("Open Workspace")
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                OutlinedButton(
                    onClick = onStartMock,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("journey_mock_button_${journey.id}")
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Mock")
                }
            }
        }
    }
}
