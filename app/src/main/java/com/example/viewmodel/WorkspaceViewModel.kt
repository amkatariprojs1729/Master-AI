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
import com.example.model.AssessmentType
import com.example.model.CuratedVideoResource
import com.example.model.EvaluatedQuizResult
import com.example.model.JourneyMode
import com.example.model.LearningJourney
import com.example.model.LessonContent
import com.example.model.MasteryState
import com.example.model.PostQuizComparisonReport
import com.example.model.PracticeQuestion
import com.example.model.PracticeRoutineTemplate
import com.example.model.ProgressiveQuizPlan
import com.example.model.QuizModeKind
import com.example.model.RoadmapTopic
import com.example.model.StreakMilestoneStatus
import com.example.model.TeachingMode
import com.example.model.TutorMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

sealed interface LessonUiState {
    data object Idle : LessonUiState
    data object Loading : LessonUiState
    data class Ready(val lesson: LessonContent, val modeUsed: TeachingMode) : LessonUiState
    data class Error(val message: String) : LessonUiState
}

sealed interface RemedialVideosUiState {
    data object Idle : RemedialVideosUiState
    data object Loading : RemedialVideosUiState
    data class Ready(val videos: List<CuratedVideoResource>) : RemedialVideosUiState
    data class Error(val message: String) : RemedialVideosUiState
}

data class CoachTestSuggestion(
    val quizKind: QuizModeKind,
    val title: String,
    val subtitle: String,
    val questionCount: Int
)

sealed interface TopicQuizState {
    data object Idle : TopicQuizState
    data class Generating(val message: String) : TopicQuizState
    data class Active(
        val quizKind: QuizModeKind,
        val assessmentType: AssessmentType,
        val quizTitle: String,
        val questions: List<PracticeQuestion>,
        val currentQuestionIndex: Int = 0,
        val answers: Map<Int, String> = emptyMap(),
        val revealedHints: Set<Int> = emptySet(),
        val startedAtMs: Long = System.currentTimeMillis(),
        val targetTopicIds: List<String> = emptyList(),
        val conceptOrdinal: Int = 1
    ) : TopicQuizState
    data object Evaluating : TopicQuizState
    data class Completed(
        val quizKind: QuizModeKind,
        val assessmentType: AssessmentType,
        val quizTitle: String,
        val result: EvaluatedQuizResult,
        val report: PostQuizComparisonReport,
        val newMasteryState: MasteryState,
        val newRetentionPercent: Int,
        val nextReviewAtMs: Long,
        val intervalLabel: String,
        val scheduleRationale: String,
        val savedToFirestore: Boolean = true,
        val saveErrorMessage: String? = null,
        val updatedStreakDays: Long? = null,
        val milestoneStatus: StreakMilestoneStatus? = null
    ) : TopicQuizState
    data class Error(val message: String) : TopicQuizState
}

enum class ChatScope(val label: String) {
    ROADMAP("Whole Roadmap"),
    TOPIC("Current Step")
}

sealed interface PracticeRoutineUiState {
    data object Idle : PracticeRoutineUiState
    data object Generating : PracticeRoutineUiState
    data class Ready(val routine: PracticeRoutineTemplate) : PracticeRoutineUiState
    data class Error(val message: String) : PracticeRoutineUiState
}

class WorkspaceViewModel(
    private val repository: MasterRepository,
    private val aiEngine: MasterAiEngine,
    private val currentUserId: String,
    private val journeyId: String
) : ViewModel() {

    private companion object {
        const val TAG = "WorkspaceVM"
        const val STOP_TIMEOUT_MS = 5000L
    }

    val journeyState: StateFlow<UiState<LearningJourney?>> =
        repository.observeJourney(currentUserId, journeyId)
            .map<LearningJourney?, UiState<LearningJourney?>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreOrRethrow(error)
                Log.w(TAG, "Error observing journey", root)
                emit(UiState.Error(root.message ?: "Failed to load journey"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val topicsState: StateFlow<UiState<List<RoadmapTopic>>> =
        repository.observeTopics(currentUserId, journeyId)
            .map<List<RoadmapTopic>, UiState<List<RoadmapTopic>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreOrRethrow(error)
                Log.w(TAG, "Error observing topics", root)
                emit(UiState.Error(root.message ?: "Failed to load roadmap topics"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val messagesState: StateFlow<UiState<List<TutorMessage>>> =
        repository.observeMessages(currentUserId, journeyId)
            .map<List<TutorMessage>, UiState<List<TutorMessage>>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreOrRethrow(error)
                Log.w(TAG, "Error observing messages", root)
                emit(UiState.Error(root.message ?: "Failed to load chat"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val practiceAttempts: StateFlow<List<AssessmentAttempt>> =
        repository.observeAttempts(currentUserId)
            .map { attempts -> attempts.filter { it.journeyId == journeyId } }
            .catch { error ->
                val root = unwrapFirestoreOrRethrow(error)
                Log.w(TAG, "Error observing practice attempts", root)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val streakDays: StateFlow<Long> =
        repository.observeProfile(currentUserId)
            .map { it?.streakDays ?: 0L }
            .catch { error ->
                unwrapFirestoreOrRethrow(error)
                emit(0L)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0L)

    private val _selectedTopicId = MutableStateFlow<String?>(null)
    val activeTopic: StateFlow<RoadmapTopic?> =
        combine(journeyState, topicsState, _selectedTopicId) { jState, tState, manualId ->
            val topics = (tState as? UiState.Success)?.data.orEmpty()
            val journey = (jState as? UiState.Success)?.data
            val targetId = manualId ?: journey?.activeTopicId
            topics.firstOrNull { it.id == targetId }
                ?: topics.firstOrNull { it.masteryEnum != MasteryState.MASTERED }
                ?: topics.firstOrNull()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val progressiveQuizPlan: StateFlow<ProgressiveQuizPlan> =
        combine(activeTopic, topicsState, practiceAttempts) { topic, tState, attempts ->
            val allTopics = (tState as? UiState.Success)?.data.orEmpty()
            MasteryEngine.computeProgressiveQuizPlan(topic, allTopics, attempts)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            ProgressiveQuizPlan(
                conceptOrdinal = 1,
                questionCount = 5,
                coveredConcepts = emptyList(),
                allConceptsCompleted = false,
                completedCount = 0,
                totalCount = 0
            )
        )

    private val _teachingMode = MutableStateFlow(TeachingMode.DEEP_LEARNING)
    val teachingMode: StateFlow<TeachingMode> = _teachingMode.asStateFlow()

    private val _lessonState = MutableStateFlow<LessonUiState>(LessonUiState.Idle)
    val lessonState: StateFlow<LessonUiState> = _lessonState.asStateFlow()

    private val _remedialVideosState = MutableStateFlow<RemedialVideosUiState>(RemedialVideosUiState.Idle)
    val remedialVideosState: StateFlow<RemedialVideosUiState> = _remedialVideosState.asStateFlow()

    private val _tutorStreamState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val tutorStreamState: StateFlow<AiStreamState> = _tutorStreamState.asStateFlow()

    private val _quizState = MutableStateFlow<TopicQuizState>(TopicQuizState.Idle)
    val quizState: StateFlow<TopicQuizState> = _quizState.asStateFlow()

    private val _aiRoutineState = MutableStateFlow<PracticeRoutineUiState>(PracticeRoutineUiState.Idle)
    val aiRoutineState: StateFlow<PracticeRoutineUiState> = _aiRoutineState.asStateFlow()

    private val _updatingTopicId = MutableStateFlow<String?>(null)
    val updatingTopicId: StateFlow<String?> = _updatingTopicId.asStateFlow()

    private val _roadmapStatusMessage = MutableStateFlow<String?>(null)
    val roadmapStatusMessage: StateFlow<String?> = _roadmapStatusMessage.asStateFlow()

    private val _chatScope = MutableStateFlow(ChatScope.ROADMAP)
    val chatScope: StateFlow<ChatScope> = _chatScope.asStateFlow()

    private val _chatSuggestedTest = MutableStateFlow<CoachTestSuggestion?>(null)
    val chatSuggestedTest: StateFlow<CoachTestSuggestion?> = _chatSuggestedTest.asStateFlow()

    private var lastLoadedTopicId: String? = null
    private var defaultModeApplied = false

    init {
        viewModelScope.launch {
            journeyState.collect { state ->
                val journey = (state as? UiState.Success)?.data
                if (journey != null && !defaultModeApplied) {
                    defaultModeApplied = true
                    _teachingMode.value = if (journey.modeEnum == JourneyMode.EXAM) {
                        TeachingMode.EXAM
                    } else {
                        TeachingMode.DEEP_LEARNING
                    }
                }
            }
        }
        viewModelScope.launch {
            activeTopic.collect { topic ->
                if (topic != null && topic.id != lastLoadedTopicId) {
                    lastLoadedTopicId = topic.id
                    loadCachedLessonIfAvailable(topic)
                }
            }
        }
    }

    fun selectTopic(topic: RoadmapTopic) {
        _selectedTopicId.value = topic.id
        _remedialVideosState.value = RemedialVideosUiState.Idle
        if (_quizState.value !is TopicQuizState.Active) {
            _quizState.value = TopicQuizState.Idle
        }
        viewModelScope.launch {
            repository.setActiveTopic(currentUserId, journeyId, topic.id)
        }
        loadCachedLessonIfAvailable(topic)
    }

    fun setChatScope(scope: ChatScope) {
        _chatScope.value = scope
        if (_tutorStreamState.value is AiStreamState.Error) {
            _tutorStreamState.value = AiStreamState.Idle
        }
    }

    fun clearTutorError() {
        if (_tutorStreamState.value is AiStreamState.Error) {
            _tutorStreamState.value = AiStreamState.Idle
        }
    }

    fun clearRoadmapStatusMessage() {
        _roadmapStatusMessage.value = null
    }

    fun dismissSuggestedTest() {
        _chatSuggestedTest.value = null
    }

    fun toggleStepCompleted(topic: RoadmapTopic) {
        val nextState = if (topic.masteryEnum == MasteryState.MASTERED) {
            MasteryState.NOT_STARTED
        } else {
            MasteryState.MASTERED
        }
        updateStepStatus(topic, nextState)
    }

    fun updateStepStatus(topic: RoadmapTopic, newMasteryState: MasteryState) {
        if (_updatingTopicId.value != null) return
        val allTopics = (topicsState.value as? UiState.Success)?.data.orEmpty()
        if (allTopics.isEmpty()) return

        viewModelScope.launch {
            _updatingTopicId.value = topic.id
            val result = repository.updateTopicCompletionStatus(
                userId = currentUserId,
                journeyId = journeyId,
                topic = topic,
                newMasteryState = newMasteryState,
                allTopicsUpdated = allTopics
            )
            result.onSuccess {
                if (newMasteryState == MasteryState.MASTERED && topic.id == activeTopic.value?.id) {
                    val nextPending = allTopics.firstOrNull {
                        it.id != topic.id && it.masteryEnum != MasteryState.MASTERED
                    }
                    if (nextPending != null) {
                        _selectedTopicId.value = nextPending.id
                    }
                }
                val streakNote = if (newMasteryState != MasteryState.NOT_STARTED) {
                    val streakOutcome = repository.recordStudyStreakActivity(currentUserId).getOrNull()
                    if (streakOutcome != null && streakOutcome.didAdvanceDay) {
                        " • ${streakOutcome.newStreakDays}-day streak!"
                    } else {
                        ""
                    }
                } else {
                    ""
                }
                _roadmapStatusMessage.value = "${topic.title} marked as ${newMasteryState.label}$streakNote."
            }.onFailure { err ->
                _roadmapStatusMessage.value = err.localizedMessage ?: "Failed to sync completion status."
            }
            _updatingTopicId.value = null
        }
    }

    fun setTeachingMode(mode: TeachingMode) {
        _teachingMode.value = mode
    }

    private fun loadCachedLessonIfAvailable(topic: RoadmapTopic) {
        if (topic.cachedLessonJson.isNotBlank()) {
            try {
                val parsed = aiEngine.parseLessonJson(topic.cachedLessonJson, topic.title)
                _lessonState.value = LessonUiState.Ready(parsed, _teachingMode.value)
                return
            } catch (_: Exception) {
                // Fall through to idle
            }
        }
        _lessonState.value = LessonUiState.Idle
    }

    fun generateOrRefreshLesson(forceRegenerate: Boolean = false) {
        val journey = (journeyState.value as? UiState.Success)?.data ?: return
        val topic = activeTopic.value ?: return
        if (!forceRegenerate && topic.cachedLessonJson.isNotBlank() && _lessonState.value is LessonUiState.Ready) {
            return
        }
        val mode = _teachingMode.value
        viewModelScope.launch {
            _lessonState.value = LessonUiState.Loading
            try {
                val (lesson, rawJson) = aiEngine.generateAdaptiveLesson(
                    journey = journey,
                    topic = topic,
                    teachingMode = mode,
                    learnerLevel = journey.currentLevel
                )
                _lessonState.value = LessonUiState.Ready(lesson, mode)
                repository.cacheTopicLesson(
                    userId = currentUserId,
                    journeyId = journeyId,
                    topicId = topic.id,
                    lessonJson = rawJson,
                    markLearningIfNotStarted = topic.masteryEnum == MasteryState.NOT_STARTED
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Lesson generation failed: ${e::class.simpleName} | cause=${e.cause}", e)
                _lessonState.value = LessonUiState.Error(
                    MasterAiEngine.describeError(e, "Failed to generate adaptive lesson.")
                )
            }
        }
    }

    fun fetchRemedialVideosForActiveTopic(stickingPointNote: String = "") {
        val journey = (journeyState.value as? UiState.Success)?.data ?: return
        val topic = activeTopic.value ?: return
        if (_remedialVideosState.value is RemedialVideosUiState.Loading) return
        viewModelScope.launch {
            _remedialVideosState.value = RemedialVideosUiState.Loading
            try {
                val patterns = buildList {
                    if (stickingPointNote.isNotBlank()) add(stickingPointNote.trim())
                    if (topic.lastMisconception.isNotBlank()) add(topic.lastMisconception)
                }
                val videos = aiEngine.generateRemedialVideos(
                    journey = journey,
                    topicTitle = topic.title,
                    weakConcepts = listOf(topic.title),
                    errorPatterns = patterns
                )
                if (videos.isEmpty()) {
                    _remedialVideosState.value = RemedialVideosUiState.Error("No remedial videos found right now.")
                } else {
                    _remedialVideosState.value = RemedialVideosUiState.Ready(videos)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Remedial videos fetch failed: ${e::class.simpleName} | cause=${e.cause}", e)
                _remedialVideosState.value = RemedialVideosUiState.Error(
                    MasterAiEngine.describeError(e, "Failed to fetch remedial videos.")
                )
            }
        }
    }

    private fun detectCoachAssessmentIntent(message: String, plan: ProgressiveQuizPlan, topic: RoadmapTopic?): CoachTestSuggestion? {
        val lower = message.lowercase()
        val mentionsTest = listOf("quiz", "test", "assess", "exam", "drill").any { it in lower }
        if (!mentionsTest) return null
        return when {
            "25" in lower || "final" in lower || "comprehensive" in lower -> CoachTestSuggestion(
                quizKind = QuizModeKind.FINAL_ASSESSMENT,
                title = "25-Question Final Assessment",
                subtitle = "Comprehensive test across all ${plan.totalCount} roadmap concepts",
                questionCount = 25
            )
            "mixed" in lower || "combined" in lower || "multiple concept" in lower || "everything" in lower || "covered" in lower -> CoachTestSuggestion(
                quizKind = QuizModeKind.MIXED_TEST,
                title = "Mixed Concepts Test",
                subtitle = "Combined quiz across ${plan.coveredConcepts.size.coerceAtLeast(1)} covered concepts",
                questionCount = 10
            )
            else -> CoachTestSuggestion(
                quizKind = QuizModeKind.CONCEPT_QUIZ,
                title = "${plan.questionCount}-Question Concept Quiz",
                subtitle = "Concept #${plan.conceptOrdinal}: ${topic?.title ?: "Active Concept"}",
                questionCount = plan.questionCount
            )
        }
    }

    fun sendTutorMessage(rawInput: String) {
        val text = rawInput.trim()
        if (text.isEmpty()) return
        if (_tutorStreamState.value is AiStreamState.Loading ||
            _tutorStreamState.value is AiStreamState.Streaming
        ) {
            return
        }
        val journey = (journeyState.value as? UiState.Success)?.data ?: return
        val roadmapTopics = (topicsState.value as? UiState.Success)?.data.orEmpty()
        val topic = activeTopic.value
        val plan = progressiveQuizPlan.value
        val isRoadmapScope = _chatScope.value == ChatScope.ROADMAP || topic == null
        val mode = _teachingMode.value
        val allHistory = (messagesState.value as? UiState.Success)?.data.orEmpty()
        val scopedHistory = if (isRoadmapScope || topic == null) {
            allHistory.filter { it.topicId.isEmpty() }
        } else {
            allHistory.filter { it.topicId == topic.id || it.topicId.isEmpty() }
        }
        val targetTopicId = if (isRoadmapScope || topic == null) "" else topic.id
        val targetTopicTitle = if (isRoadmapScope || topic == null) {
            "${journey.subjectOrExam.ifBlank { journey.title }} Roadmap".take(120)
        } else {
            topic.title.take(120)
        }

        val detected = detectCoachAssessmentIntent(text, plan, topic)
        if (detected != null) {
            _chatSuggestedTest.value = detected
        }

        viewModelScope.launch {
            _tutorStreamState.value = AiStreamState.Loading
            repository.appendTutorMessage(
                userId = currentUserId,
                journeyId = journeyId,
                topicId = targetTopicId,
                topicTitle = targetTopicTitle,
                role = "USER",
                teachingMode = mode,
                content = text
            )

            var finalText = ""
            try {
                aiEngine.streamTutorReply(
                    journey = journey,
                    topic = topic,
                    teachingMode = mode,
                    history = scopedHistory,
                    userMessage = text,
                    roadmapTopics = roadmapTopics,
                    isRoadmapWideScope = isRoadmapScope
                ).collect { partial ->
                    finalText = partial
                    _tutorStreamState.value = AiStreamState.Streaming(partial)
                }

                if (finalText.isNotBlank()) {
                    repository.appendTutorMessage(
                        userId = currentUserId,
                        journeyId = journeyId,
                        topicId = targetTopicId,
                        topicTitle = targetTopicTitle,
                        role = "MODEL",
                        teachingMode = mode,
                        content = finalText
                    )
                    repository.addStudyMinutes(currentUserId, 2L)
                }
                _tutorStreamState.value = AiStreamState.Idle
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Tutor streaming failed: ${e::class.simpleName} | cause=${e.cause}", e)
                _tutorStreamState.value = AiStreamState.Error(
                    MasterAiEngine.describeError(e, "AI Tutor failed to respond.")
                )
            }
        }
    }

    fun completeConceptAndStartQuiz() {
        val topic = activeTopic.value ?: return
        val allTopics = (topicsState.value as? UiState.Success)?.data.orEmpty()
        if (topic.masteryEnum == MasteryState.NOT_STARTED || topic.masteryEnum == MasteryState.LEARNING) {
            if (allTopics.isNotEmpty()) {
                viewModelScope.launch {
                    repository.updateTopicCompletionStatus(
                        userId = currentUserId,
                        journeyId = journeyId,
                        topic = topic,
                        newMasteryState = MasteryState.PRACTISING,
                        allTopicsUpdated = allTopics
                    )
                }
            }
        }
        startAssessment(AssessmentType.TOPIC_CHECK)
    }

    fun startAssessment(type: AssessmentType) {
        val journey = (journeyState.value as? UiState.Success)?.data ?: return
        val topic = activeTopic.value ?: return
        val plan = progressiveQuizPlan.value
        val quizKind = if (type == AssessmentType.RETENTION_CHECK) {
            QuizModeKind.RETENTION_DRILL
        } else {
            QuizModeKind.CONCEPT_QUIZ
        }
        val questionCount = if (type == AssessmentType.RETENTION_CHECK) 4 else plan.questionCount

        viewModelScope.launch {
            _quizState.value = TopicQuizState.Generating(
                "Preparing $questionCount progressive questions for Concept #${plan.conceptOrdinal} (${topic.title})..."
            )
            try {
                val questions = aiEngine.generateTopicAssessment(
                    journey = journey,
                    topic = topic,
                    assessmentType = type,
                    questionCountOverride = questionCount
                )
                _quizState.value = TopicQuizState.Active(
                    quizKind = quizKind,
                    assessmentType = type,
                    quizTitle = topic.title,
                    questions = questions,
                    targetTopicIds = listOf(topic.id),
                    conceptOrdinal = plan.conceptOrdinal
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Assessment generation failed: ${e::class.simpleName} | cause=${e.cause}", e)
                _quizState.value = TopicQuizState.Error(
                    MasterAiEngine.describeError(e, "Failed to generate quiz.")
                )
            }
        }
    }

    fun startMixedTest(selectedTopics: List<RoadmapTopic>, questionCount: Int = 10) {
        val journey = (journeyState.value as? UiState.Success)?.data ?: return
        val allTopics = (topicsState.value as? UiState.Success)?.data.orEmpty()
        val chosen = selectedTopics.ifEmpty { progressiveQuizPlan.value.coveredConcepts }.ifEmpty { allTopics.take(3) }
        if (chosen.isEmpty()) return

        val safeCount = questionCount.coerceIn(5, 15)
        viewModelScope.launch {
            _quizState.value = TopicQuizState.Generating(
                "Building a $safeCount-question mixed test across ${chosen.size} covered concepts..."
            )
            try {
                val questions = aiEngine.generateMixedConceptsTest(
                    journey = journey,
                    selectedTopics = chosen,
                    questionCount = safeCount
                )
                _quizState.value = TopicQuizState.Active(
                    quizKind = QuizModeKind.MIXED_TEST,
                    assessmentType = AssessmentType.RETENTION_CHECK,
                    quizTitle = "Mixed Concepts Test (${chosen.size} concepts)",
                    questions = questions,
                    targetTopicIds = chosen.map { it.id },
                    conceptOrdinal = chosen.size
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Mixed test generation failed: ${e::class.simpleName} | cause=${e.cause}", e)
                _quizState.value = TopicQuizState.Error(
                    MasterAiEngine.describeError(e, "Failed to generate mixed test.")
                )
            }
        }
    }

    fun startFinalAssessment25() {
        val journey = (journeyState.value as? UiState.Success)?.data ?: return
        val allTopics = (topicsState.value as? UiState.Success)?.data.orEmpty()
        if (allTopics.isEmpty()) return

        viewModelScope.launch {
            _quizState.value = TopicQuizState.Generating(
                "Generating comprehensive 25-question Final Assessment across all ${allTopics.size} concepts..."
            )
            try {
                val questions = aiEngine.generateFinalComprehensiveAssessment(
                    journey = journey,
                    allTopics = allTopics,
                    totalQuestions = 25
                )
                _quizState.value = TopicQuizState.Active(
                    quizKind = QuizModeKind.FINAL_ASSESSMENT,
                    assessmentType = AssessmentType.MOCK_EXAM,
                    quizTitle = "Final Comprehensive Assessment (25Q)",
                    questions = questions,
                    targetTopicIds = allTopics.map { it.id },
                    conceptOrdinal = allTopics.size
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Final 25Q assessment generation failed: ${e::class.simpleName} | cause=${e.cause}", e)
                _quizState.value = TopicQuizState.Error(
                    MasterAiEngine.describeError(e, "Failed to generate 25-question Final Assessment.")
                )
            }
        }
    }

    fun goToQuestion(index: Int) {
        val current = _quizState.value as? TopicQuizState.Active ?: return
        _quizState.value = current.copy(
            currentQuestionIndex = index.coerceIn(0, (current.questions.size - 1).coerceAtLeast(0))
        )
    }

    fun setQuizAnswer(questionIndex: Int, answer: String) {
        val current = _quizState.value as? TopicQuizState.Active ?: return
        _quizState.value = current.copy(
            answers = current.answers + (questionIndex to answer)
        )
    }

    fun revealHint(questionIndex: Int) {
        val current = _quizState.value as? TopicQuizState.Active ?: return
        _quizState.value = current.copy(
            revealedHints = current.revealedHints + questionIndex
        )
    }

    fun submitAssessment() {
        val active = _quizState.value as? TopicQuizState.Active ?: return
        val journey = (journeyState.value as? UiState.Success)?.data ?: return
        val allTopics = (topicsState.value as? UiState.Success)?.data.orEmpty()
        val primaryTopic = activeTopic.value ?: allTopics.firstOrNull() ?: return
        val priorAttempts = practiceAttempts.value

        viewModelScope.launch {
            _quizState.value = TopicQuizState.Evaluating
            try {
                val evaluated = aiEngine.evaluateAssessment(
                    journey = journey,
                    assessmentTitle = active.quizTitle,
                    questions = active.questions,
                    answers = active.answers
                )
                val hintsUsed = active.revealedHints.size
                val elapsedSec = ((System.currentTimeMillis() - active.startedAtMs) / 1000L)
                    .toInt()
                    .coerceAtLeast(10)

                val baseReport = MasteryEngine.buildPostQuizComparisonReport(
                    quizKind = active.quizKind,
                    quizTitle = active.quizTitle,
                    questions = active.questions,
                    evaluated = evaluated,
                    pastAttempts = priorAttempts,
                    subjectOrSkill = journey.subjectOrExam.ifBlank { journey.title }
                )

                val weakBreakdowns = baseReport.conceptBreakdowns.filter { it.accuracyPercent < 75 }
                val (aiWeakAreas, remedialVideos) = if (weakBreakdowns.isNotEmpty() || evaluated.accuracyPercent < 80) {
                    coroutineScope {
                        val remDeferred = async {
                            if (weakBreakdowns.isNotEmpty()) {
                                aiEngine.generateWeakAreaRemediationPlan(
                                    journey = journey,
                                    weakBreakdowns = weakBreakdowns,
                                    recurringPatterns = baseReport.recurringPatterns,
                                    questions = active.questions,
                                    evaluations = evaluated.evaluations
                                )
                            } else emptyList()
                        }
                        val vidDeferred = async {
                            aiEngine.generateRemedialVideos(
                                journey = journey,
                                topicTitle = active.quizTitle,
                                weakConcepts = weakBreakdowns.map { it.conceptName }.ifEmpty { listOf(primaryTopic.title) },
                                errorPatterns = (baseReport.recurringPatterns + evaluated.misconceptions).distinct()
                            )
                        }
                        remDeferred.await() to vidDeferred.await()
                    }
                } else {
                    emptyList<com.example.model.WeakAreaRemediation>() to emptyList()
                }

                val finalReport = MasteryEngine.buildPostQuizComparisonReport(
                    quizKind = active.quizKind,
                    quizTitle = active.quizTitle,
                    questions = active.questions,
                    evaluated = evaluated,
                    pastAttempts = priorAttempts,
                    subjectOrSkill = journey.subjectOrExam.ifBlank { journey.title },
                    aiWeakAreas = aiWeakAreas,
                    remedialVideos = remedialVideos
                )

                val storedMisconceptions = MasteryEngine.buildStoredMisconceptions(
                    evaluated = evaluated,
                    breakdowns = finalReport.conceptBreakdowns
                )

                val outcome = MasteryEngine.evaluateTopicTransition(
                    currentTopic = primaryTopic,
                    accuracyPercent = evaluated.accuracyPercent,
                    hintsUsed = hintsUsed,
                    assessmentType = active.assessmentType
                )

                if (active.quizKind == QuizModeKind.CONCEPT_QUIZ || active.quizKind == QuizModeKind.RETENTION_DRILL) {
                    val updatedTopic = primaryTopic.copy(
                        masteryState = outcome.nextState.name,
                        retentionScore = outcome.retentionScore,
                        accuracyPercent = evaluated.accuracyPercent.toLong(),
                        attemptsCount = primaryTopic.attemptsCount + 1L,
                        hintsUsedTotal = primaryTopic.hintsUsedTotal + hintsUsed.toLong(),
                        consecutivePasses = outcome.consecutivePasses.toLong(),
                        lastMisconception = evaluated.misconceptions.firstOrNull().orEmpty(),
                        nextReviewAtMs = outcome.nextReviewAtMs
                    )
                    val updatedList = allTopics.map { if (it.id == primaryTopic.id) updatedTopic else it }
                    repository.updateTopicMasteryAndJourney(
                        userId = currentUserId,
                        journeyId = journeyId,
                        topicId = primaryTopic.id,
                        masteryState = outcome.nextState,
                        retentionScore = outcome.retentionScore,
                        accuracyPercent = evaluated.accuracyPercent,
                        attemptsCount = updatedTopic.attemptsCount.toInt(),
                        hintsUsedTotal = updatedTopic.hintsUsedTotal.toInt(),
                        consecutivePasses = outcome.consecutivePasses,
                        lastMisconception = updatedTopic.lastMisconception,
                        nextReviewAtMs = outcome.nextReviewAtMs,
                        allTopicsUpdated = updatedList
                    )
                } else {
                    // Multi-concept update: flag weak concepts as NEEDS_REVISION and promote strong concepts
                    val breakdownByName = finalReport.conceptBreakdowns.associateBy { it.conceptName.lowercase() }
                    val updatedTopics = allTopics.map { topic ->
                        val cb = breakdownByName[topic.title.lowercase()]
                        if (cb != null) {
                            val tOutcome = MasteryEngine.evaluateTopicTransition(
                                currentTopic = topic,
                                accuracyPercent = cb.accuracyPercent,
                                hintsUsed = 0,
                                assessmentType = active.assessmentType
                            )
                            topic.copy(
                                masteryState = tOutcome.nextState.name,
                                retentionScore = tOutcome.retentionScore,
                                accuracyPercent = cb.accuracyPercent.toLong(),
                                attemptsCount = topic.attemptsCount + 1L,
                                consecutivePasses = tOutcome.consecutivePasses.toLong(),
                                lastMisconception = if (cb.accuracyPercent < 75) {
                                    "Flagged in ${active.quizKind.label} (${cb.accuracyPercent}%)"
                                } else topic.lastMisconception,
                                nextReviewAtMs = tOutcome.nextReviewAtMs
                            )
                        } else topic
                    }
                    updatedTopics.forEach { updated ->
                        val orig = allTopics.firstOrNull { it.id == updated.id }
                        if (orig != null && orig != updated) {
                            repository.updateTopicMasteryAndJourney(
                                userId = currentUserId,
                                journeyId = journeyId,
                                topicId = updated.id,
                                masteryState = updated.masteryEnum,
                                retentionScore = updated.retentionScore,
                                accuracyPercent = updated.accuracyPercent.toInt(),
                                attemptsCount = updated.attemptsCount.toInt(),
                                hintsUsedTotal = updated.hintsUsedTotal.toInt(),
                                consecutivePasses = updated.consecutivePasses.toInt(),
                                lastMisconception = updated.lastMisconception,
                                nextReviewAtMs = updated.nextReviewAtMs,
                                allTopicsUpdated = updatedTopics
                            )
                        }
                    }
                }

                val aiLabel = when (active.quizKind) {
                    QuizModeKind.CONCEPT_QUIZ -> "Concept Quiz • ${active.questions.size}Q (#${active.conceptOrdinal})"
                    QuizModeKind.RETENTION_DRILL -> "Retention Check • ${active.questions.size}Q"
                    QuizModeKind.MIXED_TEST -> "Mixed Test • ${active.targetTopicIds.size.coerceAtLeast(1)} concepts"
                    QuizModeKind.FINAL_ASSESSMENT -> "Final Assessment • ${active.questions.size}Q"
                }.take(80)

                val storedTopicId = when (active.quizKind) {
                    QuizModeKind.MIXED_TEST -> "MIXED_TEST"
                    QuizModeKind.FINAL_ASSESSMENT -> "FINAL_ASSESSMENT"
                    else -> primaryTopic.id
                }

                val attemptResult = repository.recordAttempt(
                    userId = currentUserId,
                    journeyId = journeyId,
                    journeyTitle = journey.title,
                    topicId = storedTopicId,
                    topicTitle = active.quizTitle.take(120),
                    assessmentType = active.assessmentType,
                    score = evaluated.score,
                    maxScore = evaluated.maxScore,
                    accuracyPercent = evaluated.accuracyPercent,
                    hintsUsed = hintsUsed,
                    timeSpentSeconds = elapsedSec,
                    misconceptions = storedMisconceptions,
                    feedbackSummary = finalReport.coachSummary.ifBlank { evaluated.feedbackSummary },
                    aiGeneratedLabel = aiLabel
                )

                repository.addStudyMinutes(currentUserId, (elapsedSec / 60L).coerceAtLeast(3L))
                val streakResult = repository.recordStudyStreakActivity(currentUserId).getOrNull()
                val effectiveStreak = streakResult?.newStreakDays ?: streakDays.value
                val milestoneStatus = MasteryEngine.evaluateStreakMilestone(effectiveStreak)

                _quizState.value = TopicQuizState.Completed(
                    quizKind = active.quizKind,
                    assessmentType = active.assessmentType,
                    quizTitle = active.quizTitle,
                    result = evaluated,
                    report = finalReport,
                    newMasteryState = outcome.nextState,
                    newRetentionPercent = (outcome.retentionScore * 100).toInt(),
                    nextReviewAtMs = outcome.nextReviewAtMs,
                    intervalLabel = outcome.intervalLabel,
                    scheduleRationale = outcome.scheduleRationale,
                    savedToFirestore = attemptResult.isSuccess,
                    saveErrorMessage = attemptResult.exceptionOrNull()?.localizedMessage,
                    updatedStreakDays = effectiveStreak,
                    milestoneStatus = milestoneStatus
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Assessment evaluation failed: ${e::class.simpleName} | cause=${e.cause}", e)
                _quizState.value = TopicQuizState.Error(
                    MasterAiEngine.describeError(e, "Failed to evaluate assessment.")
                )
            }
        }
    }

    fun resetQuiz() {
        _quizState.value = TopicQuizState.Idle
    }

    fun generateAiPracticeRoutine(stageLabel: String) {
        val journey = (journeyState.value as? UiState.Success)?.data ?: return
        if (_aiRoutineState.value is PracticeRoutineUiState.Generating) return
        viewModelScope.launch {
            _aiRoutineState.value = PracticeRoutineUiState.Generating
            try {
                val routine = aiEngine.generateSkillPracticeRoutine(
                    journey = journey,
                    focusTopic = activeTopic.value,
                    stageLabel = stageLabel
                )
                _aiRoutineState.value = PracticeRoutineUiState.Ready(routine)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Practice routine generation failed: ${e::class.simpleName} | cause=${e.cause}", e)
                _aiRoutineState.value = PracticeRoutineUiState.Error(
                    MasterAiEngine.describeError(e, "Failed to generate AI practice routine.")
                )
            }
        }
    }

    fun logPracticeRoutineSession(
        routine: PracticeRoutineTemplate,
        completedDrillCount: Int,
        notes: String = ""
    ) {
        val journey = (journeyState.value as? UiState.Success)?.data ?: return
        val allTopics = (topicsState.value as? UiState.Success)?.data.orEmpty()
        val targetTopic = activeTopic.value ?: allTopics.firstOrNull()
        val maxDrills = routine.drillSteps.size.coerceAtLeast(1)
        val clampedCompleted = completedDrillCount.coerceIn(1, maxDrills)
        val accuracy = ((clampedCompleted.toDouble() / maxDrills.toDouble()) * 100.0)
            .roundToInt()
            .coerceIn(0, 100)
        val cleanNotes = notes.trim()
        val summary = buildString {
            append("Completed ")
            append(clampedCompleted)
            append("/")
            append(maxDrills)
            append(" drills in \"")
            append(routine.title)
            append("\" (")
            append(routine.focusStage)
            append(").")
            if (cleanNotes.isNotEmpty()) {
                append(" Notes: ")
                append(cleanNotes)
            }
        }.take(480)

        viewModelScope.launch {
            val attemptResult = repository.recordAttempt(
                userId = currentUserId,
                journeyId = journeyId,
                journeyTitle = journey.title,
                topicId = targetTopic?.id.orEmpty(),
                topicTitle = routine.title.take(120),
                assessmentType = AssessmentType.TOPIC_CHECK,
                score = clampedCompleted.toDouble(),
                maxScore = maxDrills.toDouble(),
                accuracyPercent = accuracy,
                hintsUsed = 0,
                timeSpentSeconds = (routine.durationMinutes * 60).coerceIn(60, 7200),
                misconceptions = emptyList(),
                feedbackSummary = summary,
                aiGeneratedLabel = "Skill Practice • ${routine.durationMinutes}m"
            )

            if (attemptResult.isFailure) {
                _roadmapStatusMessage.value =
                    attemptResult.exceptionOrNull()?.localizedMessage ?: "Failed to log practice session."
                return@launch
            }

            repository.addStudyMinutes(currentUserId, routine.durationMinutes.toLong().coerceAtLeast(5L))
            val streakOutcome = repository.recordStudyStreakActivity(currentUserId).getOrNull()

            if (targetTopic != null && targetTopic.masteryEnum == MasteryState.NOT_STARTED && allTopics.isNotEmpty()) {
                repository.updateTopicCompletionStatus(
                    userId = currentUserId,
                    journeyId = journeyId,
                    topic = targetTopic,
                    newMasteryState = MasteryState.LEARNING,
                    allTopicsUpdated = allTopics
                )
            }

            val streakNote = if (streakOutcome != null && streakOutcome.didAdvanceDay) {
                " • ${streakOutcome.newStreakDays}-day streak!"
            } else {
                ""
            }
            _roadmapStatusMessage.value =
                "Logged \"${routine.title}\" (${routine.durationMinutes} min, $clampedCompleted/$maxDrills drills)$streakNote."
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
