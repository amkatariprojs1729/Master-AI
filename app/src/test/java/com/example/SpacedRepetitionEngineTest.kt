package com.example

import com.example.domain.MasteryEngine
import com.example.model.AssessmentType
import com.example.model.LearningJourney
import com.example.model.MasteryState
import com.example.model.ReviewUrgency
import com.example.model.RoadmapTopic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpacedRepetitionEngineTest {

    private val fixedNowMs = 1_700_000_000_000L
    private val dayMs = 86_400_000L

    @Test
    fun lowAccuracySchedulesSameDayReviewAndResetsStreak() {
        val topic = RoadmapTopic(
            id = "t1",
            title = "Recursion",
            masteryState = MasteryState.PROVISIONAL_MASTERY.name,
            retentionScore = 0.85,
            consecutivePasses = 2
        )

        val outcome = MasteryEngine.evaluateTopicTransition(
            currentTopic = topic,
            accuracyPercent = 45,
            hintsUsed = 1,
            assessmentType = AssessmentType.TOPIC_CHECK,
            nowMs = fixedNowMs
        )

        assertEquals(MasteryState.NEEDS_REVISION, outcome.nextState)
        assertEquals(0, outcome.consecutivePasses)
        assertTrue(outcome.nextReviewAtMs <= fixedNowMs + 12 * 3_600_000L)
        assertTrue(outcome.intervalLabel.contains("Today", ignoreCase = true))
    }

    @Test
    fun consecutiveHighAccuracyExpandsIntervalProgressively() {
        val initial = RoadmapTopic(
            id = "t2",
            title = "Dynamic Programming",
            masteryState = MasteryState.LEARNING.name,
            retentionScore = 0.5,
            consecutivePasses = 0
        )

        val pass1 = MasteryEngine.evaluateTopicTransition(
            currentTopic = initial,
            accuracyPercent = 95,
            hintsUsed = 0,
            assessmentType = AssessmentType.TOPIC_CHECK,
            nowMs = fixedNowMs
        )
        assertEquals(MasteryState.PROVISIONAL_MASTERY, pass1.nextState)
        assertEquals(1, pass1.consecutivePasses)
        val interval1 = pass1.nextReviewAtMs - fixedNowMs

        val afterPass1 = initial.copy(
            masteryState = pass1.nextState.name,
            retentionScore = pass1.retentionScore,
            consecutivePasses = pass1.consecutivePasses.toLong(),
            nextReviewAtMs = pass1.nextReviewAtMs
        )

        val pass2 = MasteryEngine.evaluateTopicTransition(
            currentTopic = afterPass1,
            accuracyPercent = 92,
            hintsUsed = 0,
            assessmentType = AssessmentType.RETENTION_CHECK,
            nowMs = fixedNowMs
        )
        assertEquals(MasteryState.MASTERED, pass2.nextState)
        assertEquals(2, pass2.consecutivePasses)
        val interval2 = pass2.nextReviewAtMs - fixedNowMs

        assertTrue("Second pass interval ($interval2) should exceed first ($interval1)", interval2 > interval1)
    }

    @Test
    fun todayReviewQueuePrioritizesWeakAndDueTopicsAndExcludesFutureTopics() {
        val journey = LearningJourney(id = "j1", title = "Algorithms", subjectOrExam = "Algorithms")
        val endToday = MasteryEngine.endOfTodayMs(fixedNowMs)

        val weakTopic = RoadmapTopic(
            id = "t_weak",
            journeyId = "j1",
            title = "Graphs",
            masteryState = MasteryState.NEEDS_REVISION.name,
            accuracyPercent = 40,
            attemptsCount = 2,
            nextReviewAtMs = fixedNowMs + 3_600_000L
        )
        val dueTodayTopic = RoadmapTopic(
            id = "t_due",
            journeyId = "j1",
            title = "Trees",
            masteryState = MasteryState.PROVISIONAL_MASTERY.name,
            accuracyPercent = 85,
            attemptsCount = 1,
            retentionScore = 0.82,
            nextReviewAtMs = endToday - 1_000L
        )
        val futureTopic = RoadmapTopic(
            id = "t_future",
            journeyId = "j1",
            title = "Sorting",
            masteryState = MasteryState.MASTERED.name,
            accuracyPercent = 96,
            attemptsCount = 3,
            retentionScore = 0.95,
            nextReviewAtMs = endToday + 3 * dayMs
        )

        val todayQueue = MasteryEngine.buildTodayReviewQueue(
            journeys = listOf(journey),
            topicsByJourney = mapOf("j1" to listOf(futureTopic, dueTodayTopic, weakTopic)),
            nowMs = fixedNowMs
        )

        assertEquals(2, todayQueue.size)
        assertEquals("t_weak", todayQueue[0].topic.id)
        assertEquals(ReviewUrgency.NEEDS_REBUILD, todayQueue[0].urgency)
        assertEquals("t_due", todayQueue[1].topic.id)
        assertEquals(ReviewUrgency.DUE_TODAY, todayQueue[1].urgency)

        val upcoming = MasteryEngine.buildUpcomingReviewSchedule(
            journeys = listOf(journey),
            topicsByJourney = mapOf("j1" to listOf(futureTopic, dueTodayTopic, weakTopic)),
            nowMs = fixedNowMs
        )
        assertEquals(1, upcoming.size)
        assertEquals("t_future", upcoming.first().topic.id)
        assertFalse(MasteryEngine.isDueToday(futureTopic, fixedNowMs))
    }
}
