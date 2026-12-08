package com.example.domain

import com.example.model.AssessmentAttempt
import com.example.model.AssessmentType
import com.example.model.ConceptPerformanceBreakdown
import com.example.model.CuratedVideoResource
import com.example.model.DashboardStreakSummary
import com.example.model.EvaluatedQuizResult
import com.example.model.ExamPreset
import com.example.model.LearnerProfile
import com.example.model.LearningJourney
import com.example.model.MasteryState
import com.example.model.PostQuizComparisonReport
import com.example.model.PracticeQuestion
import com.example.model.ProgressiveQuizPlan
import com.example.model.QuestionFormat
import com.example.model.QuizModeKind
import com.example.model.ReviewUrgency
import com.example.model.RoadmapTopic
import com.example.model.SpacedReviewItem
import com.example.model.StreakDaySlot
import com.example.model.StreakMilestoneStatus
import com.example.model.StudyRecommendation
import com.example.model.WeakAreaRemediation
import com.example.model.WeakSpotTrend
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object MasteryEngine {

    private const val HOUR_MS = 3_600_000L
    private const val DAY_MS = 86_400_000L

    data class MasteryOutcome(
        val nextState: MasteryState,
        val retentionScore: Double,
        val consecutivePasses: Int,
        val nextReviewAtMs: Long,
        val intervalLabel: String,
        val scheduleRationale: String
    )

    fun startOfTodayMs(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfTodayMs(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    /**
     * SM-2 inspired adaptive spaced repetition scheduler driven by last mastery test results,
     * hint independence, prior retention ease, and consecutive pass streak.
     */
    fun evaluateTopicTransition(
        currentTopic: RoadmapTopic,
        accuracyPercent: Int,
        hintsUsed: Int,
        assessmentType: AssessmentType,
        nowMs: Long = System.currentTimeMillis()
    ): MasteryOutcome {
        val currentPasses = currentTopic.consecutivePasses.toInt()
        val effectivePenalty = min(25, hintsUsed * 5)
        val adjustedAccuracy = max(0, accuracyPercent - effectivePenalty)
        val priorRetention = currentTopic.retentionScore.coerceIn(0.0, 1.0)
        val easeFactor = (1.3 + (adjustedAccuracy - 60).coerceAtLeast(0) * 0.025 + priorRetention * 0.4)
            .coerceIn(1.3, 2.5)

        val nextState: MasteryState
        val nextPasses: Int
        val retentionScore: Double
        val intervalMs: Long
        val intervalLabel: String
        val scheduleRationale: String

        when {
            adjustedAccuracy < 60 -> {
                nextState = MasteryState.NEEDS_REVISION
                nextPasses = 0
                retentionScore = (adjustedAccuracy / 100.0).coerceIn(0.15, 0.45)
                intervalMs = 6 * HOUR_MS
                intervalLabel = "Today (6 hours)"
                scheduleRationale = "Score $accuracyPercent% ($hintsUsed hint(s)) fell below 60% — scheduled for same-day revision."
            }
            adjustedAccuracy < 80 -> {
                nextState = MasteryState.PRACTISING
                nextPasses = if (adjustedAccuracy < 70) 0 else currentPasses
                retentionScore = (0.52 + (adjustedAccuracy - 60) * 0.01).coerceIn(0.52, 0.72)
                val intervalDays = if (adjustedAccuracy >= 72 && hintsUsed == 0) 2 else 1
                intervalMs = intervalDays * DAY_MS
                intervalLabel = if (intervalDays == 1) "1 day" else "$intervalDays days"
                scheduleRationale = "Score $accuracyPercent% shows developing recall — scheduled in $intervalLabel to strengthen memory."
            }
            else -> {
                nextPasses = currentPasses + 1
                nextState = if (
                    assessmentType == AssessmentType.RETENTION_CHECK ||
                    (nextPasses >= 2 && hintsUsed <= 1)
                ) {
                    MasteryState.MASTERED
                } else {
                    MasteryState.PROVISIONAL_MASTERY
                }

                val baseDays = when (nextPasses) {
                    1 -> if (adjustedAccuracy >= 92 && hintsUsed == 0) 3 else 2
                    2 -> (5.0 * (easeFactor / 1.6)).roundToInt().coerceIn(5, 8)
                    else -> (7.0 * easeFactor * (nextPasses - 1)).roundToInt().coerceIn(9, 30)
                }
                val intervalDays = if (assessmentType == AssessmentType.RETENTION_CHECK && nextPasses >= 2) {
                    min(30, baseDays + 2)
                } else {
                    baseDays
                }
                intervalMs = intervalDays * DAY_MS
                retentionScore = if (nextState == MasteryState.MASTERED) {
                    (0.91 + (adjustedAccuracy - 80) * 0.004).coerceIn(0.91, 0.99)
                } else {
                    (0.78 + (adjustedAccuracy - 80) * 0.006).coerceIn(0.78, 0.90)
                }
                intervalLabel = "$intervalDays days"
                val easeText = String.format(Locale.US, "%.1f", easeFactor)
                scheduleRationale = "Score $accuracyPercent% ($nextPasses-pass streak, ${easeText}x ease) spaces next review to $intervalLabel."
            }
        }

        return MasteryOutcome(
            nextState = nextState,
            retentionScore = retentionScore,
            consecutivePasses = nextPasses,
            nextReviewAtMs = nowMs + intervalMs,
            intervalLabel = intervalLabel,
            scheduleRationale = scheduleRationale
        )
    }

    /**
     * Exponential memory decay forecast based on stored retention score and time until/past nextReviewAtMs.
     */
    fun predictRetentionPercent(topic: RoadmapTopic, nowMs: Long = System.currentTimeMillis()): Int {
        val state = topic.masteryEnum
        if (state == MasteryState.NOT_STARTED) return 0
        if (topic.nextReviewAtMs <= 0L) {
            return (topic.retentionScore * 100.0).roundToInt().coerceIn(25, 100)
        }
        val base = topic.retentionScore.coerceIn(0.25, 1.0)
        val msPastDue = nowMs - topic.nextReviewAtMs
        if (msPastDue <= 0L) {
            val totalWindow = when (state) {
                MasteryState.MASTERED -> 14.0 * DAY_MS
                MasteryState.PROVISIONAL_MASTERY -> 3.0 * DAY_MS
                else -> 1.0 * DAY_MS
            }
            val elapsedRatio = (1.0 - ((-msPastDue).toDouble() / totalWindow)).coerceIn(0.0, 1.0)
            val gentleDecay = base * (1.0 - 0.16 * elapsedRatio)
            return (gentleDecay * 100.0).roundToInt().coerceIn(30, 100)
        }
        val daysOverdue = msPastDue.toDouble() / DAY_MS.toDouble()
        val decayHalfLifeDays = if (state == MasteryState.MASTERED) 10.0 else 3.5
        val decayed = base * exp(-0.693 * (daysOverdue / decayHalfLifeDays))
        return (decayed * 100.0).roundToInt().coerceIn(15, 95)
    }

    fun isDueToday(topic: RoadmapTopic, nowMs: Long = System.currentTimeMillis()): Boolean {
        val state = topic.masteryEnum
        if (state == MasteryState.NOT_STARTED) return false
        val todayEnd = endOfTodayMs(nowMs)
        if (topic.nextReviewAtMs > todayEnd) return false
        if (state == MasteryState.NEEDS_REVISION) return true
        return topic.nextReviewAtMs in 1..todayEnd
    }

    fun isDueForRetentionCheck(topic: RoadmapTopic, nowMs: Long = System.currentTimeMillis()): Boolean {
        return isDueToday(topic, nowMs)
    }

    fun formatNextReviewLabel(nextReviewAtMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        if (nextReviewAtMs <= 0L) return "Unscheduled"
        val startToday = startOfTodayMs(nowMs)
        val endToday = endOfTodayMs(nowMs)
        val endTomorrow = endToday + DAY_MS
        val dateStr = SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(nextReviewAtMs))

        return when {
            nextReviewAtMs < startToday -> {
                val daysAgo = (((startToday - nextReviewAtMs) / DAY_MS) + 1).toInt()
                "Overdue ${daysAgo}d ($dateStr)"
            }
            nextReviewAtMs <= endToday -> "Due Today ($dateStr)"
            nextReviewAtMs <= endTomorrow -> "Tomorrow ($dateStr)"
            else -> {
                val daysAhead = (((nextReviewAtMs - endToday) / DAY_MS) + 1).toInt()
                "In ${daysAhead}d ($dateStr)"
            }
        }
    }

    fun buildTodayReviewQueue(
        journeys: List<LearningJourney>,
        topicsByJourney: Map<String, List<RoadmapTopic>>,
        nowMs: Long = System.currentTimeMillis()
    ): List<SpacedReviewItem> {
        val startToday = startOfTodayMs(nowMs)
        val items = mutableListOf<SpacedReviewItem>()

        journeys.forEach { journey ->
            val topics = topicsByJourney[journey.id].orEmpty().sortedBy { it.orderIndex }
            topics.forEach { topic ->
                if (!isDueToday(topic, nowMs)) return@forEach
                val retentionPct = predictRetentionPercent(topic, nowMs)
                val lastAcc = topic.accuracyPercent.toInt()
                val isWeak = topic.masteryEnum == MasteryState.NEEDS_REVISION ||
                    (topic.attemptsCount > 0L && lastAcc < 60)
                val isOverdue = topic.nextReviewAtMs in 1L until startToday

                val urgency = when {
                    isWeak -> ReviewUrgency.NEEDS_REBUILD
                    isOverdue -> ReviewUrgency.OVERDUE
                    else -> ReviewUrgency.DUE_TODAY
                }

                val priority = when (urgency) {
                    ReviewUrgency.NEEDS_REBUILD -> 120 + (100 - lastAcc).coerceIn(0, 60)
                    ReviewUrgency.OVERDUE -> {
                        val daysOverdue = ((startToday - topic.nextReviewAtMs) / DAY_MS).toInt().coerceIn(1, 30)
                        95 + daysOverdue
                    }
                    ReviewUrgency.DUE_TODAY -> 75 + ((100 - retentionPct) / 4)
                    ReviewUrgency.UPCOMING -> 10
                }

                val reason = when {
                    topic.attemptsCount > 0L && topic.lastMisconception.isNotBlank() ->
                        "Last test: $lastAcc% • Gap: ${topic.lastMisconception}"
                    topic.attemptsCount > 0L ->
                        "Last test: $lastAcc% (${topic.consecutivePasses} pass streak) • $retentionPct% predicted recall"
                    else ->
                        "${topic.masteryEnum.label} • $retentionPct% predicted recall"
                }

                items += SpacedReviewItem(
                    journeyId = journey.id,
                    journeyTitle = journey.title,
                    subjectOrExam = journey.subjectOrExam.ifBlank { journey.title },
                    topic = topic,
                    urgency = urgency,
                    predictedRetentionPercent = retentionPct,
                    lastAccuracyPercent = lastAcc,
                    dueLabel = if (topic.nextReviewAtMs > 0L) {
                        formatNextReviewLabel(topic.nextReviewAtMs, nowMs)
                    } else {
                        "Review Today"
                    },
                    reason = reason,
                    priorityScore = priority
                )
            }
        }

        return items.sortedByDescending { it.priorityScore }
    }

    fun buildUpcomingReviewSchedule(
        journeys: List<LearningJourney>,
        topicsByJourney: Map<String, List<RoadmapTopic>>,
        nowMs: Long = System.currentTimeMillis()
    ): List<SpacedReviewItem> {
        val endToday = endOfTodayMs(nowMs)
        val items = mutableListOf<SpacedReviewItem>()

        journeys.forEach { journey ->
            val topics = topicsByJourney[journey.id].orEmpty()
            topics.forEach { topic ->
                if (topic.masteryEnum == MasteryState.NOT_STARTED || topic.nextReviewAtMs <= endToday) {
                    return@forEach
                }
                val retentionPct = predictRetentionPercent(topic, nowMs)
                items += SpacedReviewItem(
                    journeyId = journey.id,
                    journeyTitle = journey.title,
                    subjectOrExam = journey.subjectOrExam.ifBlank { journey.title },
                    topic = topic,
                    urgency = ReviewUrgency.UPCOMING,
                    predictedRetentionPercent = retentionPct,
                    lastAccuracyPercent = topic.accuracyPercent.toInt(),
                    dueLabel = formatNextReviewLabel(topic.nextReviewAtMs, nowMs),
                    reason = if (topic.attemptsCount > 0L) {
                        "Last test: ${topic.accuracyPercent}% • ${topic.consecutivePasses} pass streak"
                    } else {
                        topic.masteryEnum.label
                    },
                    priorityScore = 0
                )
            }
        }

        return items.sortedBy { it.topic.nextReviewAtMs }.take(8)
    }

    fun computeJourneyMasteryPercent(topics: List<RoadmapTopic>): Int {
        if (topics.isEmpty()) return 0
        val totalWeight = topics.sumOf { it.masteryEnum.weight }
        return ((totalWeight / topics.size.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
    }

    fun computeJourneyReadiness(
        topics: List<RoadmapTopic>,
        latestMockAccuracy: Int? = null
    ): Int {
        if (topics.isEmpty()) return 0
        val masteryPct = computeJourneyMasteryPercent(topics)
        val avgRetention = topics
            .filter { it.masteryEnum != MasteryState.NOT_STARTED }
            .map { predictRetentionPercent(it) }
            .average()
            .takeIf { !it.isNaN() } ?: 0.0
        val baseReadiness = (masteryPct * 0.65 + avgRetention * 0.35).roundToInt()
        return if (latestMockAccuracy != null) {
            (baseReadiness * 0.6 + latestMockAccuracy * 0.4).roundToInt().coerceIn(0, 100)
        } else {
            baseReadiness.coerceIn(0, 100)
        }
    }

    fun arePrerequisitesMet(topic: RoadmapTopic, allTopics: List<RoadmapTopic>): Boolean {
        if (topic.prerequisiteTitles.isEmpty()) return true
        val titleMap = allTopics.associateBy { it.title.trim().lowercase() }
        return topic.prerequisiteTitles.all { prereq ->
            val matched = titleMap[prereq.trim().lowercase()]
            matched == null || matched.masteryEnum in setOf(
                MasteryState.PRACTISING,
                MasteryState.PROVISIONAL_MASTERY,
                MasteryState.MASTERED
            )
        }
    }

    fun buildRecommendations(
        journeys: List<LearningJourney>,
        topicsByJourney: Map<String, List<RoadmapTopic>>,
        nowMs: Long = System.currentTimeMillis()
    ): List<StudyRecommendation> {
        val recs = mutableListOf<Pair<Int, StudyRecommendation>>()
        journeys.forEach { journey ->
            val topics = topicsByJourney[journey.id].orEmpty().sortedBy { it.orderIndex }
            topics.forEach { topic ->
                val state = topic.masteryEnum
                val retentionPct = predictRetentionPercent(topic, nowMs)
                when {
                    state == MasteryState.NEEDS_REVISION -> {
                        recs += 100 to StudyRecommendation(
                            journeyId = journey.id,
                            journeyTitle = journey.title,
                            topicId = topic.id,
                            topicTitle = topic.title,
                            reason = if (topic.lastMisconception.isNotBlank()) {
                                "Gap flagged: ${topic.lastMisconception}"
                            } else {
                                "Accuracy dropped — targeted revision needed"
                            },
                            actionLabel = "Revise Now",
                            predictedRetentionPercent = retentionPct,
                            isUrgent = true
                        )
                    }
                    isDueToday(topic, nowMs) -> {
                        recs += 90 to StudyRecommendation(
                            journeyId = journey.id,
                            journeyTitle = journey.title,
                            topicId = topic.id,
                            topicTitle = topic.title,
                            reason = "Predicted retention at $retentionPct% — spaced check due today",
                            actionLabel = "Retention Check",
                            predictedRetentionPercent = retentionPct,
                            isUrgent = true
                        )
                    }
                    state == MasteryState.LEARNING || state == MasteryState.PRACTISING -> {
                        recs += 70 to StudyRecommendation(
                            journeyId = journey.id,
                            journeyTitle = journey.title,
                            topicId = topic.id,
                            topicTitle = topic.title,
                            reason = "In progress (${state.label}) — take check to advance",
                            actionLabel = "Continue",
                            predictedRetentionPercent = retentionPct,
                            isUrgent = false
                        )
                    }
                    state == MasteryState.NOT_STARTED && arePrerequisitesMet(topic, topics) -> {
                        recs += 50 to StudyRecommendation(
                            journeyId = journey.id,
                            journeyTitle = journey.title,
                            topicId = topic.id,
                            topicTitle = topic.title,
                            reason = "Prerequisites ready — next step in roadmap",
                            actionLabel = "Start Lesson",
                            predictedRetentionPercent = 0,
                            isUrgent = false
                        )
                    }
                }
            }
        }
        return recs
            .sortedByDescending { it.first }
            .map { it.second }
            .distinctBy { "${it.journeyId}_${it.topicId}" }
            .take(6)
    }

    data class StreakUpdateResult(
        val newStreakDays: Long,
        val newLastStudyDate: String,
        val didAdvanceDay: Boolean,
        val wasReset: Boolean
    )

    fun localDateString(
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            this.timeZone = timeZone
        }
        return formatter.format(Date(nowMs))
    }

    private fun parseLocalDateUtcMidnightMs(dateStr: String): Long? {
        val trimmed = dateStr.trim()
        val parts = trimmed.split("-")
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        if (year !in 1970..2100 || month !in 1..12 || day !in 1..31) return null
        return try {
            val cal = GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
                isLenient = false
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month - 1)
                set(Calendar.DAY_OF_MONTH, day)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            cal.timeInMillis
        } catch (_: Exception) {
            null
        }
    }

    fun daysBetweenLocalDates(fromDate: String, toDate: String): Int? {
        val fromMs = parseLocalDateUtcMidnightMs(fromDate) ?: return null
        val toMs = parseLocalDateUtcMidnightMs(toDate) ?: return null
        return ((toMs - fromMs) / DAY_MS).toInt()
    }

    fun evaluateStreakUpdate(
        currentStreak: Long,
        lastStudyDate: String,
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): StreakUpdateResult {
        val today = localDateString(nowMs, timeZone)
        val cleanLast = lastStudyDate.trim()
        if (cleanLast.isEmpty()) {
            return StreakUpdateResult(
                newStreakDays = 1L,
                newLastStudyDate = today,
                didAdvanceDay = true,
                wasReset = false
            )
        }
        val diffDays = daysBetweenLocalDates(cleanLast, today)
        return when {
            diffDays == null -> StreakUpdateResult(
                newStreakDays = 1L,
                newLastStudyDate = today,
                didAdvanceDay = true,
                wasReset = currentStreak > 0L
            )
            diffDays == 0 -> StreakUpdateResult(
                newStreakDays = currentStreak.coerceAtLeast(1L),
                newLastStudyDate = today,
                didAdvanceDay = currentStreak <= 0L,
                wasReset = false
            )
            diffDays < 0 -> StreakUpdateResult(
                newStreakDays = currentStreak.coerceAtLeast(1L),
                newLastStudyDate = cleanLast,
                didAdvanceDay = false,
                wasReset = false
            )
            diffDays == 1 -> StreakUpdateResult(
                newStreakDays = (currentStreak.coerceAtLeast(0L) + 1L).coerceAtMost(10_000L),
                newLastStudyDate = today,
                didAdvanceDay = true,
                wasReset = false
            )
            else -> StreakUpdateResult(
                newStreakDays = 1L,
                newLastStudyDate = today,
                didAdvanceDay = true,
                wasReset = currentStreak > 0L
            )
        }
    }

    fun computeDashboardStreakSummary(
        profile: LearnerProfile?,
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): DashboardStreakSummary {
        val today = localDateString(nowMs, timeZone)
        val storedStreak = (profile?.streakDays ?: 0L).coerceAtLeast(0L)
        val lastDate = profile?.lastStudyDate.orEmpty().trim()
        val diffFromLast = if (lastDate.isEmpty()) null else daysBetweenLocalDates(lastDate, today)

        val studiedToday = diffFromLast == 0 && storedStreak > 0L
        val activeStreakDays = when {
            lastDate.isEmpty() -> 0L
            diffFromLast == null || diffFromLast >= 2 -> 0L
            else -> storedStreak
        }
        val isAtRiskToday = activeStreakDays > 0L && !studiedToday

        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { this.timeZone = timeZone }
        val dayInitialFmt = SimpleDateFormat("EEEEE", Locale.getDefault()).apply { this.timeZone = timeZone }
        val dayNumberFmt = SimpleDateFormat("d", Locale.US).apply { this.timeZone = timeZone }

        val baseCal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val weekSlots = (6 downTo 0).map { daysAgo ->
            val cal = (baseCal.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, -daysAgo)
            }
            val slotDateStr = dateFmt.format(cal.time)
            val isCompleted = if (activeStreakDays > 0L && lastDate.isNotEmpty()) {
                val offsetToLast = daysBetweenLocalDates(slotDateStr, lastDate)
                offsetToLast != null && offsetToLast in 0 until activeStreakDays.toInt().coerceAtMost(3650)
            } else {
                false
            }
            StreakDaySlot(
                dateString = slotDateStr,
                dayInitial = dayInitialFmt.format(cal.time).uppercase(Locale.getDefault()),
                dayNumber = dayNumberFmt.format(cal.time),
                isToday = daysAgo == 0,
                isCompleted = isCompleted
            )
        }

        val (statusTitle, statusSubtitle) = when {
            studiedToday -> "Studied Today" to "Today's study activity is synced. Complete more tasks or mocks anytime."
            isAtRiskToday -> "Keep Streak Alive" to "Finish a roadmap task or mock exam today to reach ${activeStreakDays + 1} consecutive days."
            else -> "Start Your Streak" to "Complete a roadmap task or mock exam today to begin your daily streak."
        }

        return DashboardStreakSummary(
            activeStreakDays = activeStreakDays,
            studiedToday = studiedToday,
            isAtRiskToday = isAtRiskToday,
            statusTitle = statusTitle,
            statusSubtitle = statusSubtitle,
            weekSlots = weekSlots
        )
    }

    val examPresets = listOf(
        ExamPreset("GATE CS", "Engineering Entrance", 0.33, "Score 70+/100", "Algorithms, OS, DBMS, Computer Networks, Discrete Math"),
        ExamPreset("JEE Main", "STEM Entrance", 0.25, "99+ Percentile", "Physics Mechanics, Electrostatics, Calculus, Organic Chemistry"),
        ExamPreset("NEET UG", "Medical Entrance", 0.25, "650+/720", "Human Physiology, Genetics, Chemical Bonding, Optics"),
        ExamPreset("SAT Digital", "University Admission", 0.0, "1500+/1600", "Algebra, Advanced Math, Craft & Structure, Command of Evidence"),
        ExamPreset("GRE General", "Graduate Admission", 0.0, "325+/340", "Quantitative Reasoning, Text Completion, Analytical Writing"),
        ExamPreset("AWS Solutions Architect", "Cloud Certification", 0.0, "820+/1000", "IAM, VPC Networking, Resilient Compute, Storage & Cost Design"),
        ExamPreset("UPSC Prelims GS", "Civil Services", 0.33, "115+/200", "Indian Polity, Modern History, Economy, Environment & Geography")
    )

    private val conceptTagRegex = Regex("""^\[(.+?):\s*(\d{1,3})%\]\s*(.*)$""")

    fun isQuizAttempt(attempt: AssessmentAttempt): Boolean {
        if (attempt.assessmentTypeEnum == AssessmentType.DIAGNOSTIC) return false
        if (attempt.aiGeneratedLabel.startsWith("Skill Practice", ignoreCase = true)) return false
        return true
    }

    fun computeProgressiveQuizPlan(
        activeTopic: RoadmapTopic?,
        allTopics: List<RoadmapTopic>,
        pastAttempts: List<AssessmentAttempt>
    ): ProgressiveQuizPlan {
        val ordered = allTopics.sortedBy { it.orderIndex }
        val quizAttempts = pastAttempts.filter(::isQuizAttempt)
        val quizzedTopicIds = quizAttempts.map { it.topicId }.filter { it.isNotBlank() }.toSet()

        fun isConceptProgressed(topic: RoadmapTopic): Boolean {
            return topic.masteryEnum == MasteryState.MASTERED ||
                topic.masteryEnum == MasteryState.PROVISIONAL_MASTERY ||
                topic.masteryEnum == MasteryState.PRACTISING ||
                topic.attemptsCount > 0L ||
                topic.id in quizzedTopicIds
        }

        val otherProgressedCount = ordered.count { it.id != activeTopic?.id && isConceptProgressed(it) }
        val conceptOrdinal = otherProgressedCount + 1
        val questionCount = when (otherProgressedCount) {
            0 -> 5
            1 -> 7
            2 -> 10
            3 -> 12
            else -> (12 + (otherProgressedCount - 3)).coerceAtMost(15)
        }

        val coveredConcepts = ordered.filter { topic ->
            isConceptProgressed(topic) ||
                topic.masteryEnum == MasteryState.LEARNING ||
                topic.masteryEnum == MasteryState.NEEDS_REVISION ||
                topic.cachedLessonJson.isNotBlank()
        }.ifEmpty { ordered.take(2) }

        val completedCount = ordered.count {
            it.masteryEnum == MasteryState.MASTERED || it.masteryEnum == MasteryState.PROVISIONAL_MASTERY
        }
        val allCompleted = ordered.isNotEmpty() && completedCount == ordered.size

        return ProgressiveQuizPlan(
            conceptOrdinal = conceptOrdinal,
            questionCount = questionCount,
            coveredConcepts = coveredConcepts,
            allConceptsCompleted = allCompleted,
            completedCount = completedCount,
            totalCount = ordered.size
        )
    }

    fun encodeConceptBreakdownTag(
        conceptName: String,
        accuracyPercent: Int,
        note: String = ""
    ): String {
        val cleanConcept = conceptName.replace("[", "(").replace("]", ")").take(48)
        val cleanNote = note.trim().take(60)
        return if (cleanNote.isEmpty()) {
            "[$cleanConcept: ${accuracyPercent.coerceIn(0, 100)}%]"
        } else {
            "[$cleanConcept: ${accuracyPercent.coerceIn(0, 100)}%] $cleanNote"
        }
    }

    fun parseConceptBreakdownTags(misconceptions: List<String>): Map<String, Int> {
        val result = linkedMapOf<String, Int>()
        misconceptions.forEach { raw ->
            val match = conceptTagRegex.find(raw.trim()) ?: return@forEach
            val name = match.groupValues[1].trim()
            val pct = match.groupValues[2].toIntOrNull()?.coerceIn(0, 100) ?: return@forEach
            if (name.isNotEmpty()) {
                result[name] = pct
            }
        }
        return result
    }

    fun buildStoredMisconceptions(
        evaluated: EvaluatedQuizResult,
        breakdowns: List<ConceptPerformanceBreakdown>
    ): List<String> {
        val tags = mutableListOf<String>()
        breakdowns.forEach { item ->
            val note = if (item.accuracyPercent < 75) {
                evaluated.misconceptions.firstOrNull().orEmpty()
            } else {
                ""
            }
            tags += encodeConceptBreakdownTag(item.conceptName, item.accuracyPercent, note)
        }
        evaluated.misconceptions.forEach { mis ->
            val clean = mis.trim().take(120)
            if (clean.isNotEmpty() && tags.none { it.contains(clean, ignoreCase = true) }) {
                tags += clean
            }
        }
        return tags.take(10)
    }

    fun buildPostQuizComparisonReport(
        quizKind: QuizModeKind,
        quizTitle: String,
        questions: List<PracticeQuestion>,
        evaluated: EvaluatedQuizResult,
        pastAttempts: List<AssessmentAttempt>,
        subjectOrSkill: String,
        aiWeakAreas: List<WeakAreaRemediation> = emptyList(),
        remedialVideos: List<CuratedVideoResource> = emptyList()
    ): PostQuizComparisonReport {
        val quizHistory = pastAttempts.filter(::isQuizAttempt)
        val previousQuiz = quizHistory.firstOrNull()
        val previousAcc = previousQuiz?.accuracyPercent?.toInt()
        val deltaFromPrevious = previousAcc?.let { evaluated.accuracyPercent - it }

        val historicalAvg = if (quizHistory.isNotEmpty()) {
            quizHistory.map { it.accuracyPercent.toDouble() }.average().roundToInt()
        } else {
            null
        }
        val deltaFromAvg = historicalAvg?.let { evaluated.accuracyPercent - it }

        val recentTrend = (quizHistory.take(5).reversed().map { it.accuracyPercent.toInt() } + evaluated.accuracyPercent)

        // Build map of most recent historical accuracy per concept (newest attempt wins)
        val priorConceptAccuracy = linkedMapOf<String, Int>()
        val historicalMisconceptionCounts = linkedMapOf<String, Int>()
        quizHistory.forEach { attempt ->
            val parsedTags = parseConceptBreakdownTags(attempt.misconceptions)
            parsedTags.forEach { (conceptKey, pct) ->
                val normalized = conceptKey.lowercase(Locale.US)
                if (!priorConceptAccuracy.containsKey(normalized)) {
                    priorConceptAccuracy[normalized] = pct
                }
            }
            val directTopic = attempt.topicTitle.trim().lowercase(Locale.US)
            if (directTopic.isNotEmpty() &&
                directTopic != "mixed concepts test" &&
                directTopic != "final comprehensive assessment" &&
                !directTopic.startsWith("mixed test") &&
                !priorConceptAccuracy.containsKey(directTopic)
            ) {
                priorConceptAccuracy[directTopic] = attempt.accuracyPercent.toInt()
            }
            attempt.misconceptions.forEach { rawMis ->
                val cleaned = conceptTagRegex.find(rawMis.trim())
                    ?.groupValues?.getOrNull(3)?.trim()
                    ?.ifBlank { "" }
                    ?: rawMis.trim()
                if (cleaned.isNotEmpty()) {
                    val key = cleaned.lowercase(Locale.US)
                    historicalMisconceptionCounts[key] = (historicalMisconceptionCounts[key] ?: 0) + 1
                }
            }
        }

        // Per-concept breakdown for this quiz
        val evalMap = evaluated.evaluations.associateBy { it.questionIndex }
        val grouped = linkedMapOf<String, Pair<Int, Int>>()
        questions.forEach { q ->
            val concept = q.topicTag.ifBlank { quizTitle }.trim()
            val isCorrect = evalMap[q.index]?.correct == true
            val cur = grouped[concept] ?: (0 to 0)
            grouped[concept] = (cur.first + if (isCorrect) 1 else 0) to (cur.second + 1)
        }

        val improvedSpots = mutableListOf<String>()
        val slippedSpots = mutableListOf<String>()

        val conceptBreakdowns = grouped.map { (concept, counts) ->
            val pct = if (counts.second > 0) ((counts.first * 100.0) / counts.second).roundToInt() else 0
            val lowerConcept = concept.lowercase(Locale.US)
            val parentConcept = concept.substringBefore(':').trim().lowercase(Locale.US)
            val prior = priorConceptAccuracy[lowerConcept]
                ?: priorConceptAccuracy[parentConcept]
                ?: if (quizKind == QuizModeKind.CONCEPT_QUIZ || quizKind == QuizModeKind.RETENTION_DRILL) {
                    priorConceptAccuracy[quizTitle.trim().lowercase(Locale.US)]
                } else null
            val trend = when {
                prior != null && pct - prior >= 8 -> {
                    improvedSpots += "$concept ($prior% → $pct%)"
                    WeakSpotTrend.IMPROVED
                }
                prior != null && prior - pct >= 8 -> {
                    slippedSpots += "$concept ($prior% → $pct%)"
                    WeakSpotTrend.SLIPPED
                }
                prior != null && pct < 75 && prior < 75 -> WeakSpotTrend.PERSISTENT
                pct < 75 -> WeakSpotTrend.NEW_GAP
                else -> null
            }
            ConceptPerformanceBreakdown(
                conceptName = concept,
                correct = counts.first,
                total = counts.second,
                accuracyPercent = pct,
                priorAccuracyPercent = prior,
                trend = trend
            )
        }

        // Detect cross-attempt recurring error patterns
        val recurringPatterns = mutableListOf<String>()
        conceptBreakdowns.filter { it.trend == WeakSpotTrend.PERSISTENT || it.trend == WeakSpotTrend.SLIPPED }
            .forEach { item ->
                val priorTxt = item.priorAccuracyPercent?.let { "$it% → " } ?: ""
                recurringPatterns += "Recurring gap in ${item.conceptName} ($priorTxt${item.accuracyPercent}%)"
            }

        evaluated.misconceptions.forEach { currentMis ->
            val lower = currentMis.lowercase(Locale.US)
            val repeatedBefore = historicalMisconceptionCounts.entries.any { (histKey, count) ->
                count >= 1 && (
                    histKey.contains(lower.take(24)) ||
                        lower.contains(histKey.take(24))
                    )
            }
            if (repeatedBefore) {
                recurringPatterns += "Repeated error pattern: $currentMis"
            }
        }

        val shortAnswerQs = questions.filter { it.format == QuestionFormat.SHORT_ANSWER }
        val objectiveQs = questions.filter { it.format != QuestionFormat.SHORT_ANSWER }
        if (shortAnswerQs.isNotEmpty() && objectiveQs.isNotEmpty()) {
            val shortAcc = (shortAnswerQs.count { evalMap[it.index]?.correct == true } * 100.0 / shortAnswerQs.size).roundToInt()
            val objAcc = (objectiveQs.count { evalMap[it.index]?.correct == true } * 100.0 / objectiveQs.size).roundToInt()
            if (shortAcc + 20 <= objAcc) {
                recurringPatterns += "Free-response recall ($shortAcc%) lags behind recognition ($objAcc%) — practice explaining concepts aloud without cues."
            }
        }
        val blankCount = evaluated.evaluations.count { it.userAnswer.equals("No answer", ignoreCase = true) }
        if (blankCount > 0) {
            recurringPatterns += "$blankCount unanswered item(s) — slow down and attempt every prompt before submitting."
        }

        // Build weak areas + actionable remediation steps
        val weakConceptBreakdowns = conceptBreakdowns.filter { it.accuracyPercent < 75 }
        val aiByArea = aiWeakAreas.associateBy { it.areaName.lowercase(Locale.US) }
        val weakAreas = if (weakConceptBreakdowns.isNotEmpty()) {
            weakConceptBreakdowns.map { cb ->
                val matchedAi = aiByArea[cb.conceptName.lowercase(Locale.US)]
                    ?: aiWeakAreas.firstOrNull {
                        it.areaName.contains(cb.conceptName, ignoreCase = true) ||
                            cb.conceptName.contains(it.areaName, ignoreCase = true)
                    }
                val trend = cb.trend ?: WeakSpotTrend.NEW_GAP
                val trendLabel = when (trend) {
                    WeakSpotTrend.SLIPPED -> "Slipped (${cb.priorAccuracyPercent}% → ${cb.accuracyPercent}%)"
                    WeakSpotTrend.PERSISTENT -> "Persistent weak spot (${cb.priorAccuracyPercent}% → ${cb.accuracyPercent}%)"
                    WeakSpotTrend.IMPROVED -> "Still recovering (${cb.priorAccuracyPercent}% → ${cb.accuracyPercent}%)"
                    WeakSpotTrend.NEW_GAP -> "Flagged at ${cb.accuracyPercent}%"
                }
                val defaultSteps = listOf(
                    "Review first-principles notes and worked examples for ${cb.conceptName} in $subjectOrSkill.",
                    "Run a focused 10-minute deliberate practice or teach-back drill targeting missed prompts in ${cb.conceptName}.",
                    "Re-verify with a Retention Drill or Mixed Test before moving to harder material."
                )
                WeakAreaRemediation(
                    areaName = cb.conceptName,
                    accuracyPercent = cb.accuracyPercent,
                    errorPattern = matchedAi?.errorPattern?.ifBlank { null }
                        ?: evaluated.misconceptions.firstOrNull().orEmpty()
                            .ifBlank { "Missed ${cb.total - cb.correct}/${cb.total} items in ${cb.conceptName}" },
                    trendLabel = trendLabel,
                    trend = trend,
                    actionSteps = matchedAi?.actionSteps?.takeIf { it.isNotEmpty() } ?: defaultSteps
                )
            }
        } else {
            aiWeakAreas
        }

        val coachSummary = buildString {
            append("${quizKind.label}: ${evaluated.accuracyPercent}% (${evaluated.score.toInt()}/${evaluated.maxScore.toInt()}). ")
            when {
                deltaFromPrevious == null || previousQuiz == null -> append("Baseline recorded for future comparisons. ")
                deltaFromPrevious > 0 -> append("Up +$deltaFromPrevious% vs your previous quiz (${previousQuiz.accuracyPercent}%). ")
                deltaFromPrevious < 0 -> append("Down ${deltaFromPrevious}% vs your previous quiz (${previousQuiz.accuracyPercent}%). ")
                else -> append("Matched your previous quiz (${previousQuiz.accuracyPercent}%). ")
            }
            if (improvedSpots.isNotEmpty()) {
                append("Improved: ${improvedSpots.joinToString(", ")}. ")
            }
            if (slippedSpots.isNotEmpty()) {
                append("Slipped: ${slippedSpots.joinToString(", ")}. ")
            }
            if (weakAreas.isEmpty()) {
                append("No weak spots flagged—great mastery trajectory!")
            }
        }.trim()

        return PostQuizComparisonReport(
            quizKind = quizKind,
            score = evaluated.score,
            maxScore = evaluated.maxScore,
            accuracyPercent = evaluated.accuracyPercent,
            previousQuizAccuracy = previousAcc,
            previousQuizTitle = previousQuiz?.topicTitle,
            deltaFromPrevious = deltaFromPrevious,
            historicalAverageAccuracy = historicalAvg,
            deltaFromAverage = deltaFromAvg,
            recentAccuracyTrend = recentTrend,
            weakAreas = weakAreas,
            recurringPatterns = recurringPatterns.distinct(),
            conceptBreakdowns = conceptBreakdowns,
            improvedSpots = improvedSpots,
            slippedSpots = slippedSpots,
            coachSummary = coachSummary,
            remedialVideos = remedialVideos
        )
    }

    fun evaluateStreakMilestone(streakDays: Long): StreakMilestoneStatus {
        val safeDays = streakDays.coerceAtLeast(0L)
        val isMilestoneDay = safeDays >= 7L && (safeDays % 7L == 0L || safeDays % 7L == 1L)
        val cycle = if (safeDays < 7L) 0 else ((safeDays - 7L) / 7L).toInt() + 1
        val daysUntilNext = when {
            safeDays < 7L -> (7L - safeDays).toInt()
            isMilestoneDay -> 0
            else -> (7L - (safeDays % 7L)).toInt()
        }
        val headline = when {
            isMilestoneDay -> "Day $safeDays Streak Milestone Reached! Unlock your reward!"
            safeDays == 0L -> "Start Day 1 today to begin your 7–8 day milestone run."
            else -> "$daysUntilNext more day${if (daysUntilNext == 1) "" else "s"} until your next 7–8 day milestone reward."
        }
        return StreakMilestoneStatus(
            streakDays = safeDays,
            isMilestoneDay = isMilestoneDay,
            milestoneCycle = cycle,
            daysUntilNextMilestone = daysUntilNext,
            celebrationHeadline = headline
        )
    }
}

