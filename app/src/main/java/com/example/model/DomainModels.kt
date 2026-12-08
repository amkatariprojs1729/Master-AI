package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PrimaryFocus(val label: String) {
    MASTERY("Deep Subject Mastery"),
    EXAM("Exam Preparation"),
    BOTH("Mastery + Exam Success");

    companion object {
        fun fromRaw(raw: String?): PrimaryFocus =
            entries.firstOrNull { it.name == raw } ?: BOTH
    }
}

enum class JourneyMode(val label: String) {
    MASTERY("Mastery Mode"),
    EXAM("Exam Mode");

    companion object {
        fun fromRaw(raw: String?): JourneyMode =
            entries.firstOrNull { it.name == raw } ?: MASTERY
    }
}

enum class TeachingMode(
    val label: String,
    val shortLabel: String,
    val description: String
) {
    BEGINNER("Beginner Mode", "Beginner", "Explain from zero without assuming prior knowledge"),
    DEEP_LEARNING("Deep-Learning Mode", "Deep", "First-principles reasoning and conceptual links"),
    SOCRATIC("Socratic Mode", "Socratic", "Guide step-by-step with questions and hints"),
    EXAM("Exam Mode", "Exam", "Align to exam syllabus, traps, and scoring format"),
    PRACTICAL("Practical Mode", "Practical", "Emphasize real-world use cases and projects"),
    REVISION("Revision Mode", "Revision", "Concise active-recall drill for weak or due topics"),
    ADVANCED("Advanced Mode", "Advanced", "Complex unfamiliar edge cases and mastery challenges");

    companion object {
        fun fromRaw(raw: String?): TeachingMode =
            entries.firstOrNull { it.name == raw } ?: DEEP_LEARNING
    }
}

enum class MasteryState(val label: String, val weight: Double) {
    NOT_STARTED("Not Started", 0.0),
    LEARNING("Learning", 0.25),
    PRACTISING("Practising", 0.55),
    NEEDS_REVISION("Needs Revision", 0.35),
    PROVISIONAL_MASTERY("Provisional Mastery", 0.8),
    MASTERED("Mastered", 1.0);

    companion object {
        fun fromRaw(raw: String?): MasteryState =
            entries.firstOrNull { it.name == raw } ?: NOT_STARTED
    }
}

enum class AssessmentType(val label: String) {
    DIAGNOSTIC("Diagnostic Check"),
    TOPIC_CHECK("Mastery Check"),
    RETENTION_CHECK("Retention Check"),
    MOCK_EXAM("Timed Mock Exam");

    companion object {
        fun fromRaw(raw: String?): AssessmentType =
            entries.firstOrNull { it.name == raw } ?: TOPIC_CHECK
    }
}

@Keep
@IgnoreExtraProperties
data class LearnerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val primaryFocus: String = PrimaryFocus.BOTH.name,
    val dailyGoalMinutes: Long = 45L,
    val preferredTeachingMode: String = TeachingMode.DEEP_LEARNING.name,
    val streakDays: Long = 0L,
    val lastStudyDate: String = "",
    val totalStudyMinutes: Long = 0L,
    val onboardingDone: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val focusEnum: PrimaryFocus get() = PrimaryFocus.fromRaw(primaryFocus)
    val teachingModeEnum: TeachingMode get() = TeachingMode.fromRaw(preferredTeachingMode)
}

@Keep
@IgnoreExtraProperties
data class LearningJourney(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mode: String = JourneyMode.MASTERY.name,
    val title: String = "",
    val subjectOrExam: String = "",
    val currentLevel: String = "Beginner",
    val goalSummary: String = "",
    val examDateLabel: String = "",
    val targetScoreLabel: String = "",
    val dailyHours: Double = 1.5,
    val negativeMarkingRatio: Double = 0.0,
    val readinessScore: Long = 0L,
    val masteryPercent: Long = 0L,
    val totalTopics: Long = 0L,
    val masteredTopics: Long = 0L,
    val activeTopicId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val modeEnum: JourneyMode get() = JourneyMode.fromRaw(mode)
}

@Keep
@IgnoreExtraProperties
data class RoadmapTopic(
    @DocumentId val id: String = "",
    val userId: String = "",
    val journeyId: String = "",
    val chapterIndex: Long = 0L,
    val chapterTitle: String = "",
    val orderIndex: Long = 0L,
    val title: String = "",
    val summary: String = "",
    val objectives: List<String> = emptyList(),
    val prerequisiteTitles: List<String> = emptyList(),
    val estimatedMinutes: Long = 25L,
    val masteryState: String = MasteryState.NOT_STARTED.name,
    val retentionScore: Double = 0.0,
    val accuracyPercent: Long = 0L,
    val attemptsCount: Long = 0L,
    val hintsUsedTotal: Long = 0L,
    val consecutivePasses: Long = 0L,
    val lastMisconception: String = "",
    val nextReviewAtMs: Long = 0L,
    val cachedLessonJson: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val masteryEnum: MasteryState get() = MasteryState.fromRaw(masteryState)
}

@Keep
@IgnoreExtraProperties
data class TutorMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val journeyId: String = "",
    val topicId: String = "",
    val topicTitle: String = "",
    val role: String = "USER",
    val teachingMode: String = TeachingMode.DEEP_LEARNING.name,
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val isFromUser: Boolean get() = role == "USER"
    val teachingModeEnum: TeachingMode get() = TeachingMode.fromRaw(teachingMode)
}

@Keep
@IgnoreExtraProperties
data class AssessmentAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val journeyId: String = "",
    val journeyTitle: String = "",
    val topicId: String = "",
    val topicTitle: String = "",
    val assessmentType: String = AssessmentType.TOPIC_CHECK.name,
    val score: Double = 0.0,
    val maxScore: Double = 5.0,
    val accuracyPercent: Long = 0L,
    val hintsUsed: Long = 0L,
    val timeSpentSeconds: Long = 0L,
    val misconceptions: List<String> = emptyList(),
    val feedbackSummary: String = "",
    val aiGeneratedLabel: String = "AI-generated practice",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val assessmentTypeEnum: AssessmentType get() = AssessmentType.fromRaw(assessmentType)
}

// --- Non-Firestore AI & UI Domain Models ---

data class DiagnosticQuestion(
    val id: Int,
    val question: String,
    val options: List<String>,
    val correctOptionIndex: Int,
    val conceptTag: String
)

data class GeneratedTopicSpec(
    val chapterIndex: Int,
    val chapterTitle: String,
    val title: String,
    val summary: String,
    val objectives: List<String>,
    val prerequisiteTitles: List<String>,
    val estimatedMinutes: Int,
    val initialMasteryState: MasteryState = MasteryState.NOT_STARTED
)

data class GeneratedRoadmap(
    val journeyTitle: String,
    val goalSummary: String,
    val topics: List<GeneratedTopicSpec>
)

data class CuratedVideoResource(
    val title: String,
    val channelOrSource: String,
    val searchQueryOrUrl: String,
    val watchForNote: String,
    val isRemedial: Boolean = false
)

data class LessonContent(
    val title: String,
    val objectives: List<String>,
    val prerequisites: List<String>,
    val introduction: String,
    val firstPrinciples: String,
    val stepByStepExample: String,
    val realWorldApplication: String,
    val commonMistakes: List<String>,
    val summary: String,
    val curatedVideos: List<CuratedVideoResource> = emptyList()
)

enum class QuestionFormat {
    MULTIPLE_CHOICE,
    TRUE_FALSE,
    SHORT_ANSWER
}

data class PracticeQuestion(
    val index: Int,
    val format: QuestionFormat,
    val prompt: String,
    val options: List<String>,
    val correctAnswer: String,
    val hint: String,
    val explanation: String,
    val topicTag: String = ""
)

data class QuestionEvaluation(
    val questionIndex: Int,
    val correct: Boolean,
    val userAnswer: String,
    val expectedAnswer: String,
    val feedback: String
)

data class EvaluatedQuizResult(
    val score: Double,
    val maxScore: Double,
    val accuracyPercent: Int,
    val evaluations: List<QuestionEvaluation>,
    val misconceptions: List<String>,
    val feedbackSummary: String
)

data class MockExamPaper(
    val examTitle: String,
    val durationMinutes: Int,
    val instructions: String,
    val questions: List<PracticeQuestion>
)

data class ExamPreset(
    val name: String,
    val category: String,
    val defaultNegativeRatio: Double,
    val defaultTargetLabel: String,
    val sampleSyllabusFocus: String
)

data class StudyRecommendation(
    val journeyId: String,
    val journeyTitle: String,
    val topicId: String,
    val topicTitle: String,
    val reason: String,
    val actionLabel: String,
    val predictedRetentionPercent: Int,
    val isUrgent: Boolean
)

enum class ReviewUrgency(val label: String) {
    NEEDS_REBUILD("Rebuild Recall"),
    OVERDUE("Overdue"),
    DUE_TODAY("Due Today"),
    UPCOMING("Scheduled")
}

data class SpacedReviewItem(
    val journeyId: String,
    val journeyTitle: String,
    val subjectOrExam: String,
    val topic: RoadmapTopic,
    val urgency: ReviewUrgency,
    val predictedRetentionPercent: Int,
    val lastAccuracyPercent: Int,
    val dueLabel: String,
    val reason: String,
    val priorityScore: Int
)

data class StreakDaySlot(
    val dateString: String,
    val dayInitial: String,
    val dayNumber: String,
    val isToday: Boolean,
    val isCompleted: Boolean
)

data class DashboardStreakSummary(
    val activeStreakDays: Long,
    val studiedToday: Boolean,
    val isAtRiskToday: Boolean,
    val statusTitle: String,
    val statusSubtitle: String,
    val weekSlots: List<StreakDaySlot>
)

enum class QuizModeKind(val label: String) {
    CONCEPT_QUIZ("Concept Quiz"),
    RETENTION_DRILL("Retention Check"),
    MIXED_TEST("Mixed Concepts Test"),
    FINAL_ASSESSMENT("25-Question Final Assessment")
}

enum class WeakSpotTrend(val label: String) {
    IMPROVED("Improved"),
    SLIPPED("Slipped"),
    PERSISTENT("Persistent Gap"),
    NEW_GAP("New Weak Area")
}

data class ProgressiveQuizPlan(
    val conceptOrdinal: Int,
    val questionCount: Int,
    val coveredConcepts: List<RoadmapTopic>,
    val allConceptsCompleted: Boolean,
    val completedCount: Int,
    val totalCount: Int
)

data class ConceptPerformanceBreakdown(
    val conceptName: String,
    val correct: Int,
    val total: Int,
    val accuracyPercent: Int,
    val priorAccuracyPercent: Int? = null,
    val trend: WeakSpotTrend? = null
)

data class WeakAreaRemediation(
    val areaName: String,
    val accuracyPercent: Int,
    val errorPattern: String,
    val trendLabel: String,
    val trend: WeakSpotTrend,
    val actionSteps: List<String>
)

data class PostQuizComparisonReport(
    val quizKind: QuizModeKind,
    val score: Double,
    val maxScore: Double,
    val accuracyPercent: Int,
    val previousQuizAccuracy: Int?,
    val previousQuizTitle: String?,
    val deltaFromPrevious: Int?,
    val historicalAverageAccuracy: Int?,
    val deltaFromAverage: Int?,
    val recentAccuracyTrend: List<Int>,
    val weakAreas: List<WeakAreaRemediation>,
    val recurringPatterns: List<String>,
    val conceptBreakdowns: List<ConceptPerformanceBreakdown>,
    val improvedSpots: List<String>,
    val slippedSpots: List<String>,
    val coachSummary: String,
    val remedialVideos: List<CuratedVideoResource> = emptyList()
)

enum class CoachCharacterId {
    MENTOR_SOL,
    QUIZ_MASTER_PIP,
    ANALYST_NOVA,
    FOCUS_WARDEN_KAEL
}

enum class MilestoneRewardType(
    val label: String,
    val subtitle: String
) {
    MINI_PROJECT(
        "Custom Real-World Mini-Project",
        "Hands-on build or performance challenge tailored to your learning path"
    ),
    BOSS_CHALLENGE(
        "Elite Boss-Level Challenge",
        "High-stakes synthesis scenarios and multi-step mastery puzzles"
    ),
    CHEAT_SHEET(
        "Personalized Cheat Sheet",
        "Dense quick-reference sheet targeting your weak areas and core rules"
    ),
    ADVANCED_DEEP_DIVE(
        "Advanced Topic Deep Dive",
        "Explore an advanced topic you pick with guided breakdown and curated videos"
    )
}

data class MilestoneRewardContent(
    val type: MilestoneRewardType,
    val title: String,
    val introByCharacter: String,
    val sections: List<String>,
    val bonusChallenge: String,
    val streakDayUnlocked: Long
)

data class StreakMilestoneStatus(
    val streakDays: Long,
    val isMilestoneDay: Boolean,
    val milestoneCycle: Int,
    val daysUntilNextMilestone: Int,
    val celebrationHeadline: String
)


