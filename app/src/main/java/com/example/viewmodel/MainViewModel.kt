package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AiStreamState
import com.example.core.UiState
import com.example.data.MasterAiEngine
import com.example.data.MasterRepository
import com.example.domain.MasteryEngine
import com.example.model.AssessmentAttempt
import com.example.model.DiagnosticQuestion
import com.example.model.GeneratedRoadmap
import com.example.model.JourneyMode
import com.example.model.LearnerProfile
import com.example.model.LearningJourney
import com.example.model.MasteryState
import com.example.model.MilestoneRewardContent
import com.example.model.MilestoneRewardType
import com.example.model.PrimaryFocus
import com.example.model.RoadmapTopic
import com.example.model.SkillCatalog
import com.example.model.SkillTemplate
import com.example.model.SpacedReviewItem
import com.example.model.StudyRecommendation
import com.example.model.TeachingMode
import com.example.model.TutorMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface JourneyCreationState {
    data object Idle : JourneyCreationState
    data object GeneratingDiagnostic : JourneyCreationState
    data class DiagnosticReady(val questions: List<DiagnosticQuestion>) : JourneyCreationState
    data object GeneratingRoadmap : JourneyCreationState
    data class Created(val journeyId: String) : JourneyCreationState
    data class Error(val message: String) : JourneyCreationState
}

sealed interface MilestoneRewardUiState {
    data object Idle : MilestoneRewardUiState
    data class Generating(val rewardType: MilestoneRewardType) : MilestoneRewardUiState
    data class Ready(val reward: MilestoneRewardContent) : MilestoneRewardUiState
    data class Error(val message: String) : MilestoneRewardUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: MasterRepository,
    private val aiEngine: MasterAiEngine,
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String
) : ViewModel() {

    private companion object {
        const val TAG = "MainVM"
        const val STOP_TIMEOUT_MS = 5000L
    }

    init {
        viewModelScope.launch {
            repository.ensureProfileExists(currentUserId, userDisplayName, userEmail)
        }
    }

    val profileState: StateFlow<UiState<LearnerProfile?>> =
        repository.observeProfile(currentUserId)
            .map<LearnerProfile?, UiState<LearnerProfile?>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreOrRethrow(error)
                Log.w(TAG, "Error observing profile", root)
                emit(UiState.Error(root.message ?: "Failed to load profile"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val journeysState: StateFlow<UiState<List<LearningJourney>>> =
        repository.observeJourneys(currentUserId)
            .map<List<LearningJourney>, UiState<List<LearningJourney>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreOrRethrow(error)
                Log.w(TAG, "Error observing journeys", root)
                emit(UiState.Error(root.message ?: "Failed to load journeys"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val attemptsState: StateFlow<UiState<List<AssessmentAttempt>>> =
        repository.observeAttempts(currentUserId)
            .map<List<AssessmentAttempt>, UiState<List<AssessmentAttempt>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreOrRethrow(error)
                Log.w(TAG, "Error observing attempts", root)
                emit(UiState.Error(root.message ?: "Failed to load evidence history"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val topicsByJourney: StateFlow<Map<String, List<RoadmapTopic>>> =
        journeysState
            .distinctUntilChangedBy { state ->
                (state as? UiState.Success)?.data?.map { it.id }
            }
            .flatMapLatest { state ->
                if (state !is UiState.Success || state.data.isEmpty()) {
                    flowOf(emptyMap())
                } else {
                    val topicFlows = state.data.take(8).map { journey ->
                        repository.observeTopics(currentUserId, journey.id)
                            .map { list -> journey.id to list }
                            .catch { error ->
                                val root = unwrapFirestoreOrRethrow(error)
                                Log.w(TAG, "Error observing topics for ${journey.id}", root)
                                emit(journey.id to emptyList())
                            }
                    }
                    combine(topicFlows) { pairs -> pairs.toMap() }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyMap())

    val recommendations: StateFlow<List<StudyRecommendation>> =
        combine(journeysState, topicsByJourney) { jState, tMap ->
            val journeys = (jState as? UiState.Success)?.data.orEmpty()
            MasteryEngine.buildRecommendations(journeys, tMap)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val todayReviewQueue: StateFlow<List<SpacedReviewItem>> =
        combine(journeysState, topicsByJourney) { jState, tMap ->
            val journeys = (jState as? UiState.Success)?.data.orEmpty()
            MasteryEngine.buildTodayReviewQueue(journeys, tMap)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val upcomingReviewSchedule: StateFlow<List<SpacedReviewItem>> =
        combine(journeysState, topicsByJourney) { jState, tMap ->
            val journeys = (jState as? UiState.Success)?.data.orEmpty()
            MasteryEngine.buildUpcomingReviewSchedule(journeys, tMap)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _creationState = MutableStateFlow<JourneyCreationState>(JourneyCreationState.Idle)
    val creationState: StateFlow<JourneyCreationState> = _creationState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _updatingTopicId = MutableStateFlow<String?>(null)
    val updatingTopicId: StateFlow<String?> = _updatingTopicId.asStateFlow()

    private val _activeChatJourneyId = MutableStateFlow<String?>(null)
    val activeChatJourneyId: StateFlow<String?> = _activeChatJourneyId.asStateFlow()

    private val _roadmapChatMode = MutableStateFlow(TeachingMode.DEEP_LEARNING)
    val roadmapChatMode: StateFlow<TeachingMode> = _roadmapChatMode.asStateFlow()

    private val _roadmapChatStreamState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val roadmapChatStreamState: StateFlow<AiStreamState> = _roadmapChatStreamState.asStateFlow()

    private val _milestoneRewardState = MutableStateFlow<MilestoneRewardUiState>(MilestoneRewardUiState.Idle)
    val milestoneRewardState: StateFlow<MilestoneRewardUiState> = _milestoneRewardState.asStateFlow()

    val roadmapChatMessages: StateFlow<UiState<List<TutorMessage>>> =
        _activeChatJourneyId
            .flatMapLatest { jId ->
                if (jId.isNullOrBlank()) {
                    flowOf(UiState.Success(emptyList()))
                } else {
                    repository.observeMessages(currentUserId, jId)
                        .map<List<TutorMessage>, UiState<List<TutorMessage>>> { UiState.Success(it) }
                        .catch { error ->
                            val root = unwrapFirestoreOrRethrow(error)
                            Log.w(TAG, "Error observing roadmap chat messages", root)
                            emit(UiState.Error(root.message ?: "Failed to load conversation"))
                        }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))

    fun openRoadmapChat(journeyId: String) {
        val journey = (journeysState.value as? UiState.Success)?.data?.firstOrNull { it.id == journeyId }
        if (journey != null) {
            _roadmapChatMode.value = if (journey.modeEnum == JourneyMode.EXAM) {
                TeachingMode.EXAM
            } else {
                (profileState.value as? UiState.Success)?.data?.teachingModeEnum ?: TeachingMode.DEEP_LEARNING
            }
        }
        _roadmapChatStreamState.value = AiStreamState.Idle
        _activeChatJourneyId.value = journeyId
    }

    fun closeRoadmapChat() {
        _activeChatJourneyId.value = null
        _roadmapChatStreamState.value = AiStreamState.Idle
    }

    fun setRoadmapChatMode(mode: TeachingMode) {
        _roadmapChatMode.value = mode
    }

    fun sendRoadmapChatMessage(rawInput: String) {
        val text = rawInput.trim()
        val jId = _activeChatJourneyId.value ?: return
        if (text.isEmpty()) return
        if (_roadmapChatStreamState.value is AiStreamState.Loading ||
            _roadmapChatStreamState.value is AiStreamState.Streaming
        ) {
            return
        }
        val journey = (journeysState.value as? UiState.Success)?.data?.firstOrNull { it.id == jId } ?: return
        val roadmapTopics = topicsByJourney.value[jId].orEmpty()
        val activeTopic = roadmapTopics.firstOrNull { it.id == journey.activeTopicId }
            ?: roadmapTopics.firstOrNull { it.masteryEnum != MasteryState.MASTERED }
        val mode = _roadmapChatMode.value
        val history = (roadmapChatMessages.value as? UiState.Success)?.data.orEmpty()
            .filter { it.topicId.isEmpty() }
        val titleTag = "${journey.subjectOrExam.ifBlank { journey.title }} Roadmap".take(120)

        viewModelScope.launch {
            _roadmapChatStreamState.value = AiStreamState.Loading
            repository.appendTutorMessage(
                userId = currentUserId,
                journeyId = jId,
                topicId = "",
                topicTitle = titleTag,
                role = "USER",
                teachingMode = mode,
                content = text
            )

            var finalText = ""
            try {
                aiEngine.streamTutorReply(
                    journey = journey,
                    topic = activeTopic,
                    teachingMode = mode,
                    history = history,
                    userMessage = text,
                    roadmapTopics = roadmapTopics,
                    isRoadmapWideScope = true
                ).collect { partial ->
                    finalText = partial
                    _roadmapChatStreamState.value = AiStreamState.Streaming(partial)
                }

                if (finalText.isNotBlank()) {
                    repository.appendTutorMessage(
                        userId = currentUserId,
                        journeyId = jId,
                        topicId = "",
                        topicTitle = titleTag,
                        role = "MODEL",
                        teachingMode = mode,
                        content = finalText
                    )
                    repository.addStudyMinutes(currentUserId, 2L)
                }
                _roadmapChatStreamState.value = AiStreamState.Idle
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Roadmap chat streaming failed: ${e::class.simpleName} | cause=${e.cause}", e)
                _roadmapChatStreamState.value = AiStreamState.Error(
                    MasterAiEngine.describeError(e, "AI Coach failed to respond.")
                )
            }
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun updateStepCompletionStatus(
        journeyId: String,
        topic: RoadmapTopic,
        newMasteryState: MasteryState
    ) {
        if (_updatingTopicId.value != null) return
        val topics = topicsByJourney.value[journeyId].orEmpty()
        if (topics.isEmpty()) return

        viewModelScope.launch {
            _updatingTopicId.value = topic.id
            val result = repository.updateTopicCompletionStatus(
                userId = currentUserId,
                journeyId = journeyId,
                topic = topic,
                newMasteryState = newMasteryState,
                allTopicsUpdated = topics
            )
            result.onSuccess {
                val streakNote = if (newMasteryState != MasteryState.NOT_STARTED) {
                    val streakOutcome = repository.recordStudyStreakActivity(currentUserId).getOrNull()
                    if (streakOutcome != null && streakOutcome.didAdvanceDay) {
                        val ms = MasteryEngine.evaluateStreakMilestone(streakOutcome.newStreakDays)
                        if (ms.isMilestoneDay) {
                            " • ${streakOutcome.newStreakDays}-day streak! Milestone Reward unlocked!"
                        } else {
                            " • ${streakOutcome.newStreakDays}-day streak!"
                        }
                    } else {
                        ""
                    }
                } else {
                    ""
                }
                _statusBanner.value = "${topic.title} marked as ${newMasteryState.label}$streakNote"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to update step status."
            }
            _updatingTopicId.value = null
        }
    }

    fun selectActiveTopic(journeyId: String, topicId: String) {
        viewModelScope.launch {
            repository.setActiveTopic(currentUserId, journeyId, topicId)
        }
    }

    fun deferTopicReview(journeyId: String, topic: RoadmapTopic, daysAhead: Int = 1) {
        if (_updatingTopicId.value != null) return
        val nextMs = MasteryEngine.endOfTodayMs() + (daysAhead.coerceIn(1, 30) - 1) * 86_400_000L + 43_200_000L
        viewModelScope.launch {
            _updatingTopicId.value = topic.id
            val result = repository.rescheduleTopicReview(
                userId = currentUserId,
                journeyId = journeyId,
                topicId = topic.id,
                nextReviewAtMs = nextMs
            )
            result.onSuccess {
                val label = MasteryEngine.formatNextReviewLabel(nextMs)
                _statusBanner.value = "${topic.title} rescheduled to $label."
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to reschedule review."
            }
            _updatingTopicId.value = null
        }
    }

    fun resetCreationState() {
        _creationState.value = JourneyCreationState.Idle
    }

    fun saveProfile(
        displayName: String,
        primaryFocus: PrimaryFocus,
        dailyGoalMinutes: Int,
        preferredTeachingMode: TeachingMode
    ) {
        viewModelScope.launch {
            val result = repository.updateProfile(
                userId = currentUserId,
                displayName = displayName,
                primaryFocus = primaryFocus,
                dailyGoalMinutes = dailyGoalMinutes,
                preferredTeachingMode = preferredTeachingMode,
                onboardingDone = true
            )
            result.onSuccess {
                _statusBanner.value = "Learner profile saved."
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to update profile."
            }
        }
    }

    fun setStartingStreakDay(streakDay: Long) {
        viewModelScope.launch {
            val res = repository.setStartingStreakDay(currentUserId, streakDay)
            res.onSuccess {
                val ms = MasteryEngine.evaluateStreakMilestone(streakDay)
                _statusBanner.value = if (ms.isMilestoneDay) {
                    "Streak set to Day $streakDay — Milestone Reward unlocked!"
                } else {
                    "Streak calibrated to Day $streakDay."
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to update streak day."
            }
        }
    }

    fun completeOnboardingWithKickoff(
        displayName: String,
        primaryFocus: PrimaryFocus,
        dailyGoalMinutes: Int,
        preferredTeachingMode: TeachingMode,
        startingStreakDay: Long,
        initialSubjectOrSkill: String,
        initialLevel: String
    ) {
        viewModelScope.launch {
            val result = repository.updateProfile(
                userId = currentUserId,
                displayName = displayName,
                primaryFocus = primaryFocus,
                dailyGoalMinutes = dailyGoalMinutes,
                preferredTeachingMode = preferredTeachingMode,
                onboardingDone = true
            )
            if (startingStreakDay > 0L) {
                repository.setStartingStreakDay(currentUserId, startingStreakDay)
            }
            result.onSuccess {
                val cleanSubject = initialSubjectOrSkill.trim()
                if (cleanSubject.isNotEmpty()) {
                    _statusBanner.value = "Squad ready! Building your $cleanSubject path..."
                    createJourney(
                        mode = if (primaryFocus == PrimaryFocus.EXAM) JourneyMode.EXAM else JourneyMode.MASTERY,
                        subjectOrExam = cleanSubject,
                        level = initialLevel.ifBlank { "Beginner" },
                        goal = "Master $cleanSubject with focus locks and progressive quizzes",
                        examDateLabel = "",
                        targetScoreLabel = "",
                        dailyHours = (dailyGoalMinutes / 60.0).coerceIn(0.5, 6.0),
                        negativeMarkingRatio = 0.0
                    )
                } else {
                    _statusBanner.value = "Welcome to your Coaching Squad! Day $startingStreakDay streak active."
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to save onboarding setup."
            }
        }
    }

    fun claimMilestoneReward(
        rewardType: MilestoneRewardType,
        streakDays: Long,
        customAdvancedTopic: String = ""
    ) {
        if (_milestoneRewardState.value is MilestoneRewardUiState.Generating) return
        val activeJourney = (journeysState.value as? UiState.Success)?.data?.firstOrNull()
        val topics = activeJourney?.let { topicsByJourney.value[it.id] }.orEmpty()
        val weakAreas = topics.filter {
            it.masteryEnum == MasteryState.NEEDS_REVISION || it.accuracyPercent in 1L..74L
        }.map { it.title }

        viewModelScope.launch {
            _milestoneRewardState.value = MilestoneRewardUiState.Generating(rewardType)
            try {
                val reward = aiEngine.generateMilestoneReward(
                    rewardType = rewardType,
                    streakDay = streakDays.coerceAtLeast(7L),
                    journey = activeJourney,
                    weakAreas = weakAreas,
                    customAdvancedTopic = customAdvancedTopic
                )
                _milestoneRewardState.value = MilestoneRewardUiState.Ready(reward)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Milestone reward generation failed: ${e::class.simpleName} | cause=${e.cause}", e)
                _milestoneRewardState.value = MilestoneRewardUiState.Error(
                    MasterAiEngine.describeError(e, "Failed to craft milestone reward.")
                )
            }
        }
    }

    fun resetMilestoneRewardState() {
        _milestoneRewardState.value = MilestoneRewardUiState.Idle
    }

    fun generateDiagnostic(subjectOrExam: String, mode: JourneyMode, level: String) {
        if (subjectOrExam.isBlank()) {
            _creationState.value = JourneyCreationState.Error("Please enter a subject, skill, or exam name.")
            return
        }
        viewModelScope.launch {
            _creationState.value = JourneyCreationState.GeneratingDiagnostic
            try {
                val questions = aiEngine.generateDiagnosticQuiz(subjectOrExam.trim(), mode, level)
                _creationState.value = JourneyCreationState.DiagnosticReady(questions)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Diagnostic generation failed: ${e::class.simpleName} | cause=${e.cause}", e)
                _creationState.value = JourneyCreationState.Error(
                    MasterAiEngine.describeError(e, "Failed to generate diagnostic assessment.")
                )
            }
        }
    }

    fun createJourney(
        mode: JourneyMode,
        subjectOrExam: String,
        level: String,
        goal: String,
        examDateLabel: String,
        targetScoreLabel: String,
        dailyHours: Double,
        negativeMarkingRatio: Double,
        diagnosticQuestions: List<DiagnosticQuestion> = emptyList(),
        diagnosticAnswers: Map<Int, Int> = emptyMap(),
        syllabusText: String = ""
    ) {
        if (subjectOrExam.isBlank()) {
            _creationState.value = JourneyCreationState.Error("Subject or exam name is required.")
            return
        }
        viewModelScope.launch {
            _creationState.value = JourneyCreationState.GeneratingRoadmap
            try {
                val diagnosticSummary = if (diagnosticQuestions.isNotEmpty()) {
                    val correctTags = mutableListOf<String>()
                    val missedTags = mutableListOf<String>()
                    diagnosticQuestions.forEach { q ->
                        if (diagnosticAnswers[q.id] == q.correctOptionIndex) {
                            correctTags += q.conceptTag
                        } else {
                            missedTags += q.conceptTag
                        }
                    }
                    "Known concepts: ${correctTags.joinToString(", ").ifBlank { "None" }}. " +
                        "Gaps detected: ${missedTags.joinToString(", ").ifBlank { "None" }}."
                } else ""

                val roadmap = aiEngine.generateRoadmap(
                    subjectOrExam = subjectOrExam.trim(),
                    mode = mode,
                    level = level,
                    goal = goal.ifBlank { "Build mastery step by step" },
                    examDate = examDateLabel,
                    targetScore = targetScoreLabel,
                    dailyHours = dailyHours,
                    diagnosticSummary = diagnosticSummary,
                    syllabusText = syllabusText
                )

                val created = repository.createJourneyWithTopics(
                    userId = currentUserId,
                    mode = mode,
                    subjectOrExam = subjectOrExam.trim(),
                    currentLevel = level,
                    examDateLabel = examDateLabel,
                    targetScoreLabel = targetScoreLabel,
                    dailyHours = dailyHours,
                    negativeMarkingRatio = negativeMarkingRatio,
                    roadmap = roadmap
                )
                created.onSuccess { journeyId ->
                    _creationState.value = JourneyCreationState.Created(journeyId)
                }.onFailure { err ->
                    _creationState.value = JourneyCreationState.Error(
                        err.localizedMessage ?: "Failed to save roadmap to cloud."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Roadmap creation failed: ${e::class.simpleName} | cause=${e.cause}", e)
                _creationState.value = JourneyCreationState.Error(
                    MasterAiEngine.describeError(e, "Failed to build roadmap.")
                )
            }
        }
    }

    fun saveGeneratedRoadmap(
        subjectName: String,
        level: String,
        roadmap: GeneratedRoadmap
    ) {
        val cleanSubject = subjectName.trim()
        if (cleanSubject.isEmpty()) return
        viewModelScope.launch {
            _creationState.value = JourneyCreationState.GeneratingRoadmap
            val created = repository.createJourneyWithTopics(
                userId = currentUserId,
                mode = JourneyMode.MASTERY,
                subjectOrExam = cleanSubject,
                currentLevel = level.ifBlank { "Beginner" },
                examDateLabel = "",
                targetScoreLabel = "",
                dailyHours = 1.5,
                negativeMarkingRatio = 0.0,
                roadmap = roadmap
            )
            created.onSuccess { journeyId ->
                _statusBanner.value = "Saved \"$cleanSubject\" roadmap to Firestore."
                _creationState.value = JourneyCreationState.Created(journeyId)
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to save roadmap to cloud."
                _creationState.value = JourneyCreationState.Idle
            }
        }
    }

    fun startCuratedSkillPath(
        skill: SkillTemplate,
        selectedVariant: String?,
        level: String,
        customizeWithAi: Boolean
    ) {
        if (_creationState.value is JourneyCreationState.GeneratingRoadmap) return
        val cleanVariant = selectedVariant?.trim()?.takeIf { it.isNotEmpty() }
        val subjectName = when {
            cleanVariant != null && skill.id == "coding_multi_language" -> "$cleanVariant Coding"
            cleanVariant != null -> "${skill.name} ($cleanVariant)"
            else -> skill.name
        }
        viewModelScope.launch {
            _creationState.value = JourneyCreationState.GeneratingRoadmap
            try {
                val roadmap = if (customizeWithAi) {
                    aiEngine.generateRoadmap(
                        subjectOrExam = subjectName,
                        mode = JourneyMode.MASTERY,
                        level = level,
                        goal = if (cleanVariant != null) {
                            "${skill.defaultGoal} — focused track for $cleanVariant"
                        } else {
                            skill.defaultGoal
                        },
                        examDate = "",
                        targetScore = "",
                        dailyHours = 1.0,
                        diagnosticSummary = "Skill Category: ${skill.category.label}. Organize Beginner -> Intermediate -> Advanced milestones and deliberate practice drills."
                    )
                } else {
                    SkillCatalog.buildCuratedRoadmap(
                        skill = skill,
                        selectedVariant = cleanVariant,
                        startingLevel = level
                    )
                }

                val created = repository.createJourneyWithTopics(
                    userId = currentUserId,
                    mode = JourneyMode.MASTERY,
                    subjectOrExam = subjectName,
                    currentLevel = level,
                    examDateLabel = "",
                    targetScoreLabel = "",
                    dailyHours = 1.0,
                    negativeMarkingRatio = 0.0,
                    roadmap = roadmap
                )
                created.onSuccess { journeyId ->
                    _statusBanner.value = "Started \"$subjectName\" mastery path."
                    _creationState.value = JourneyCreationState.Created(journeyId)
                }.onFailure { err ->
                    val message = err.localizedMessage ?: "Failed to save skill roadmap to cloud."
                    _statusBanner.value = message
                    _creationState.value = JourneyCreationState.Error(message)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Skill path creation failed: ${e::class.simpleName} | cause=${e.cause}", e)
                val message = MasterAiEngine.describeError(e, "Failed to build skill mastery path.")
                _statusBanner.value = message
                _creationState.value = JourneyCreationState.Error(message)
            }
        }
    }

    fun deleteJourney(journeyId: String) {
        viewModelScope.launch {
            val res = repository.deleteJourney(currentUserId, journeyId)
            res.onSuccess {
                _statusBanner.value = "Journey deleted."
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Could not delete journey."
            }
        }
    }

    private fun unwrapFirestoreOrRethrow(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }
}
