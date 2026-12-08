package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MasterAiEngine
import com.example.data.MasterRepository
import com.example.domain.MasteryEngine
import com.example.model.AssessmentAttempt
import com.example.model.AssessmentType
import com.example.model.LearningJourney
import com.example.model.MasteryState
import com.example.model.MockExamPaper
import com.example.model.QuestionFormat
import com.example.model.RoadmapTopic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

enum class MockDurationPreset(
    val label: String,
    val questionCount: Int,
    val durationMinutes: Int
) {
    QUICK("Quick Sprint (5 Qs • 8m)", 5, 8),
    STANDARD("Standard (8 Qs • 15m)", 8, 15),
    DEEP("Deep Mock (12 Qs • 25m)", 12, 25),
    FINAL_ASSESSMENT("Final Assessment (25 Qs • 40m)", 25, 40)
}

enum class MockQuestionMix(
    val label: String,
    val includeDescriptiveAndNumerical: Boolean
) {
    OBJECTIVE_ONLY("MCQ & True/False", false),
    FULL_MIX("Objective + Numerical & Descriptive", true)
}

data class MockExamTopicBreakdown(
    val topicTitle: String,
    val correct: Int,
    val total: Int,
    val needsRevision: Boolean
)

data class MockQuestionReview(
    val index: Int,
    val prompt: String,
    val topicTag: String,
    val userAnswer: String,
    val correctAnswer: String,
    val isCorrect: Boolean,
    val isSkipped: Boolean,
    val explanation: String
)

data class MockPerformanceInsights(
    val headline: String,
    val pacingNote: String,
    val strengths: List<String>,
    val improvements: List<String>,
    val nextAction: String
)

sealed interface MockExamUiState {
    data object Idle : MockExamUiState
    data object Generating : MockExamUiState
    data class Running(
        val paper: MockExamPaper,
        val currentIndex: Int = 0,
        val answers: Map<Int, String> = emptyMap(),
        val flagged: Set<Int> = emptySet(),
        val remainingSeconds: Int
    ) : MockExamUiState
    data object Grading : MockExamUiState
    data class Completed(
        val examTitle: String,
        val rawScore: Double,
        val maxScore: Double,
        val correctCount: Int,
        val incorrectCount: Int,
        val unansweredCount: Int,
        val accuracyPercent: Int,
        val timeSpentSeconds: Int,
        val negativePenaltyApplied: Double,
        val topicBreakdown: List<MockExamTopicBreakdown>,
        val questionReviews: List<MockQuestionReview>,
        val insights: MockPerformanceInsights,
        val savedToFirestore: Boolean,
        val saveErrorMessage: String? = null,
        val updatedStreakDays: Long? = null,
        val previousAccuracyPercent: Int? = null,
        val accuracyDeltaFromPrevious: Int? = null
    ) : MockExamUiState
    data class Error(val message: String) : MockExamUiState
}

class ExamArenaViewModel(
    private val repository: MasterRepository,
    private val aiEngine: MasterAiEngine,
    private val currentUserId: String,
    private val journeyId: String
) : ViewModel() {

    private companion object {
        const val TAG = "ExamArenaVM"
    }

    private val _uiState = MutableStateFlow<MockExamUiState>(MockExamUiState.Idle)
    val uiState: StateFlow<MockExamUiState> = _uiState.asStateFlow()

    val journey: StateFlow<LearningJourney?> =
        repository.observeJourney(currentUserId, journeyId)
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing journey", error)
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val pastMockAttempts: StateFlow<List<AssessmentAttempt>> =
        repository.observeAttempts(currentUserId)
            .map { attempts ->
                attempts.filter {
                    it.journeyId == journeyId && it.assessmentTypeEnum == AssessmentType.MOCK_EXAM
                }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing past mock attempts", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private var timerJob: Job? = null
    private var totalDurationSeconds: Int = 0
    private var cachedTopics: List<RoadmapTopic> = emptyList()

    fun generateAndStartMockExam(
        preset: MockDurationPreset = MockDurationPreset.STANDARD,
        focusWeakOnly: Boolean = false,
        questionMix: MockQuestionMix = MockQuestionMix.OBJECTIVE_ONLY
    ) {
        if (_uiState.value is MockExamUiState.Generating) return
        viewModelScope.launch {
            _uiState.value = MockExamUiState.Generating
            try {
                val j = repository.observeJourney(currentUserId, journeyId).first()
                    ?: error("Subject or exam journey not found.")
                val topics = repository.observeTopics(currentUserId, journeyId).first()
                cachedTopics = topics
                val paper = aiEngine.generateMockExam(
                    journey = j,
                    topics = topics,
                    questionCount = preset.questionCount,
                    targetDurationMinutes = preset.durationMinutes,
                    focusWeakOnly = focusWeakOnly,
                    includeDescriptiveAndNumerical = questionMix.includeDescriptiveAndNumerical
                )
                totalDurationSeconds = paper.durationMinutes * 60
                _uiState.value = MockExamUiState.Running(
                    paper = paper,
                    remainingSeconds = totalDurationSeconds
                )
                startTimer()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Mock exam generation failed: ${e::class.simpleName} | cause=${e.cause}", e)
                _uiState.value = MockExamUiState.Error(
                    MasterAiEngine.describeError(e, "Failed to generate mock exam.")
                )
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _uiState.value as? MockExamUiState.Running ?: break
                if (current.remainingSeconds <= 1) {
                    submitMockExam()
                    break
                } else {
                    _uiState.value = current.copy(remainingSeconds = current.remainingSeconds - 1)
                }
            }
        }
    }

    fun selectQuestion(index: Int) {
        val current = _uiState.value as? MockExamUiState.Running ?: return
        _uiState.value = current.copy(
            currentIndex = index.coerceIn(0, (current.paper.questions.size - 1).coerceAtLeast(0))
        )
    }

    fun selectAnswer(questionIndex: Int, option: String) {
        val current = _uiState.value as? MockExamUiState.Running ?: return
        _uiState.value = current.copy(answers = current.answers + (questionIndex to option))
    }

    fun clearAnswer(questionIndex: Int) {
        val current = _uiState.value as? MockExamUiState.Running ?: return
        _uiState.value = current.copy(answers = current.answers - questionIndex)
    }

    fun toggleFlag(questionIndex: Int) {
        val current = _uiState.value as? MockExamUiState.Running ?: return
        val updated = if (questionIndex in current.flagged) {
            current.flagged - questionIndex
        } else {
            current.flagged + questionIndex
        }
        _uiState.value = current.copy(flagged = updated)
    }

    fun resetToSetup() {
        timerJob?.cancel()
        _uiState.value = MockExamUiState.Idle
    }

    fun submitMockExam() {
        val running = _uiState.value as? MockExamUiState.Running ?: return
        timerJob?.cancel()
        val j = journey.value ?: return
        val questions = running.paper.questions
        val timeSpent = (totalDurationSeconds - running.remainingSeconds).coerceAtLeast(1)

        _uiState.value = MockExamUiState.Grading

        viewModelScope.launch {
            val shortQuestionsToGrade = questions.filter { q ->
                q.format == QuestionFormat.SHORT_ANSWER &&
                    !running.answers[q.index].isNullOrBlank()
            }
            val aiShortEvalMap = if (shortQuestionsToGrade.isNotEmpty()) {
                runCatching {
                    aiEngine.evaluateAssessment(
                        journey = j,
                        assessmentTitle = running.paper.examTitle,
                        questions = shortQuestionsToGrade,
                        answers = running.answers
                    ).evaluations.associateBy { it.questionIndex }
                }.getOrElse { emptyMap() }
            } else {
                emptyMap()
            }

            var correctCount = 0
            var incorrectCount = 0
            var objectiveIncorrectCount = 0
            var unansweredCount = 0
            val perTopic = linkedMapOf<String, Pair<Int, Int>>()
            val reviews = mutableListOf<MockQuestionReview>()

            questions.forEach { q ->
                val ans = running.answers[q.index]?.trim().orEmpty()
                val isSkipped = ans.isEmpty()
                val aiShortEval = aiShortEvalMap[q.index]
                val isCorrect = when {
                    isSkipped -> false
                    q.format == QuestionFormat.SHORT_ANSWER -> {
                        aiShortEval?.correct ?: ans.equals(q.correctAnswer.trim(), ignoreCase = true)
                    }
                    else -> ans.equals(q.correctAnswer.trim(), ignoreCase = true)
                }
                when {
                    isSkipped -> unansweredCount++
                    isCorrect -> correctCount++
                    else -> {
                        incorrectCount++
                        if (q.format != QuestionFormat.SHORT_ANSWER) {
                            objectiveIncorrectCount++
                        }
                    }
                }
                val prev = perTopic[q.topicTag] ?: (0 to 0)
                perTopic[q.topicTag] = (prev.first + if (isCorrect) 1 else 0) to (prev.second + 1)
                val detailedExplanation = buildString {
                    if (!aiShortEval?.feedback.isNullOrBlank()) {
                        append(aiShortEval.feedback)
                        if (q.explanation.isNotBlank()) {
                            append("\n\n")
                        }
                    }
                    append(q.explanation)
                }
                reviews += MockQuestionReview(
                    index = q.index,
                    prompt = q.prompt,
                    topicTag = q.topicTag,
                    userAnswer = if (isSkipped) "Skipped" else ans,
                    correctAnswer = q.correctAnswer,
                    isCorrect = isCorrect,
                    isSkipped = isSkipped,
                    explanation = detailedExplanation
                )
            }

            val negPenalty = objectiveIncorrectCount * j.negativeMarkingRatio
            val rawScore = max(0.0, correctCount.toDouble() - negPenalty)
            val maxScore = questions.size.coerceAtLeast(1).toDouble()
            val accuracy = ((correctCount.toDouble() / maxScore) * 100.0).roundToInt().coerceIn(0, 100)

            val breakdown = perTopic.map { (tag, counts) ->
                val pct = if (counts.second > 0) (counts.first * 100) / counts.second else 0
                MockExamTopicBreakdown(
                    topicTitle = tag,
                    correct = counts.first,
                    total = counts.second,
                    needsRevision = pct < 60
                )
            }
            val weakTags = breakdown.filter { it.needsRevision }.map { it.topicTitle }
            val strongTags = breakdown.filter {
                !it.needsRevision && it.total > 0 && (it.correct * 100 / it.total) >= 80
            }.map { it.topicTitle }

            val secPerQuestion = (timeSpent.toDouble() / questions.size.coerceAtLeast(1)).roundToInt()
            val targetSecPerQ = (totalDurationSeconds.toDouble() / questions.size.coerceAtLeast(1)).roundToInt()

            val headline = when {
                accuracy >= 85 -> "Strong exam readiness (${accuracy}% accuracy)"
                accuracy >= 65 -> "Solid foundation with targeted gaps (${accuracy}% accuracy)"
                else -> "Core concept reinforcement needed (${accuracy}% accuracy)"
            }
            val pacingNote = when {
                unansweredCount > 0 -> "Averaged ${secPerQuestion}s/question with $unansweredCount skipped — focus on time budgeting."
                secPerQuestion <= (targetSecPerQ * 0.7).roundToInt() -> "Fast pace (${secPerQuestion}s/question vs ${targetSecPerQ}s budget). Double-check tricky stems before locking answers."
                else -> "Steady pacing at ${secPerQuestion}s/question within your ${targetSecPerQ}s budget."
            }
            val nextAction = when {
                weakTags.isNotEmpty() -> "Revise ${weakTags.take(2).joinToString(" & ")} in your roadmap, then run a Weak-Focus mock."
                else -> "Great consistency! Advance to the next unmastered step or try a Deep Mock."
            }

            val insights = MockPerformanceInsights(
                headline = headline,
                pacingNote = pacingNote,
                strengths = strongTags,
                improvements = weakTags,
                nextAction = nextAction
            )

            val feedbackSummary = buildString {
                append("Mock score ${String.format("%.2f", rawScore)}/${maxScore.toInt()} ")
                append("($correctCount correct, $incorrectCount wrong, $unansweredCount skipped). ")
                append(headline).append(". ").append(pacingNote).append(" ").append(nextAction)
            }
            val attemptResult = repository.recordAttempt(
                userId = currentUserId,
                journeyId = journeyId,
                journeyTitle = j.title,
                topicId = "MOCK_EXAM",
                topicTitle = running.paper.examTitle,
                assessmentType = AssessmentType.MOCK_EXAM,
                score = rawScore,
                maxScore = maxScore,
                accuracyPercent = accuracy,
                hintsUsed = 0,
                timeSpentSeconds = timeSpent,
                misconceptions = weakTags.map { "Weak mock performance in $it" },
                feedbackSummary = feedbackSummary
            )

            // Push weak syllabus topics back to NEEDS_REVISION and schedule same-day spaced review
            val breakdownMap = breakdown.associateBy { it.topicTitle.lowercase() }
            val updatedTopics = cachedTopics.map { topic ->
                val matched = breakdownMap[topic.title.lowercase()]
                val matchWeak = weakTags.any { it.equals(topic.title, ignoreCase = true) }
                if (matchWeak) {
                    val topicAcc = if (matched != null && matched.total > 0) {
                        (matched.correct * 100) / matched.total
                    } else accuracy
                    topic.copy(
                        masteryState = MasteryState.NEEDS_REVISION.name,
                        retentionScore = (topicAcc / 100.0).coerceIn(0.2, 0.45),
                        accuracyPercent = topicAcc.toLong(),
                        lastMisconception = "Needs revision after mock exam (${topicAcc}%)",
                        nextReviewAtMs = System.currentTimeMillis() + 21_600_000L
                    )
                } else topic
            }

            val weakTopics = updatedTopics.filter { it.masteryEnum == MasteryState.NEEDS_REVISION }
            if (weakTopics.isNotEmpty()) {
                weakTopics.forEach { weakTopic ->
                    repository.updateTopicMasteryAndJourney(
                        userId = currentUserId,
                        journeyId = journeyId,
                        topicId = weakTopic.id,
                        masteryState = MasteryState.NEEDS_REVISION,
                        retentionScore = weakTopic.retentionScore,
                        accuracyPercent = accuracy,
                        attemptsCount = weakTopic.attemptsCount.toInt() + 1,
                        hintsUsedTotal = weakTopic.hintsUsedTotal.toInt(),
                        consecutivePasses = 0,
                        lastMisconception = weakTopic.lastMisconception,
                        nextReviewAtMs = weakTopic.nextReviewAtMs,
                        allTopicsUpdated = updatedTopics,
                        latestMockAccuracy = accuracy
                    )
                }
            } else {
                val updatedReadiness = MasteryEngine.computeJourneyReadiness(updatedTopics, accuracy)
                repository.updateJourneyReadiness(currentUserId, journeyId, updatedReadiness)
            }

            repository.addStudyMinutes(currentUserId, (timeSpent / 60L).coerceAtLeast(5L))
            val streakResult = repository.recordStudyStreakActivity(currentUserId).getOrNull()

            val priorAttempts = pastMockAttempts.value
            val prevAcc = priorAttempts.firstOrNull()?.accuracyPercent?.toInt()
            val deltaPrev = prevAcc?.let { accuracy - it }

            _uiState.value = MockExamUiState.Completed(
                examTitle = running.paper.examTitle,
                rawScore = rawScore,
                maxScore = maxScore,
                correctCount = correctCount,
                incorrectCount = incorrectCount,
                unansweredCount = unansweredCount,
                accuracyPercent = accuracy,
                timeSpentSeconds = timeSpent,
                negativePenaltyApplied = negPenalty,
                topicBreakdown = breakdown,
                questionReviews = reviews,
                insights = insights,
                savedToFirestore = attemptResult.isSuccess,
                saveErrorMessage = attemptResult.exceptionOrNull()?.localizedMessage,
                updatedStreakDays = streakResult?.newStreakDays,
                previousAccuracyPercent = prevAcc,
                accuracyDeltaFromPrevious = deltaPrev
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}
