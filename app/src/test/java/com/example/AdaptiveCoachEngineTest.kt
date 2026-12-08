package com.example

import com.example.domain.MasteryEngine
import com.example.model.AssessmentAttempt
import com.example.model.AssessmentType
import com.example.model.CuratedVideoResource
import com.example.model.EvaluatedQuizResult
import com.example.model.MasteryState
import com.example.model.PracticeQuestion
import com.example.model.QuestionEvaluation
import com.example.model.QuestionFormat
import com.example.model.QuizModeKind
import com.example.model.RoadmapTopic
import com.example.model.WeakSpotTrend
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveCoachEngineTest {

    private fun topic(
        id: String,
        title: String,
        order: Long,
        state: MasteryState = MasteryState.NOT_STARTED,
        attempts: Long = 0L
    ) = RoadmapTopic(
        id = id,
        orderIndex = order,
        title = title,
        masteryState = state.name,
        attemptsCount = attempts
    )

    @Test
    fun `progressive quiz count starts at 5 and increases per completed concept`() {
        val t1 = topic("t1", "Piece Development", 0)
        val t2 = topic("t2", "Forks & Pins", 1)
        val t3 = topic("t3", "Endgame Opposition", 2)

        val plan1 = MasteryEngine.computeProgressiveQuizPlan(
            activeTopic = t1,
            allTopics = listOf(t1, t2, t3),
            pastAttempts = emptyList()
        )
        assertEquals(1, plan1.conceptOrdinal)
        assertEquals(5, plan1.questionCount)
        assertFalse(plan1.allConceptsCompleted)

        // Skill Practice log and Diagnostic attempts must not advance progressive count
        val nonQuizHistory = listOf(
            AssessmentAttempt(
                id = "a0",
                topicId = t2.id,
                assessmentType = AssessmentType.TOPIC_CHECK.name,
                aiGeneratedLabel = "Skill Practice • 20m"
            ),
            AssessmentAttempt(
                id = "a_diag",
                topicId = t3.id,
                assessmentType = AssessmentType.DIAGNOSTIC.name
            )
        )
        val planAfterSkillPractice = MasteryEngine.computeProgressiveQuizPlan(
            activeTopic = t1,
            allTopics = listOf(t1, t2, t3),
            pastAttempts = nonQuizHistory
        )
        assertEquals(5, planAfterSkillPractice.questionCount)

        // After completing Concept 1, Concept 2 quiz increases to 7 questions (5 -> 7 -> 10 -> 12)
        val t1Done = t1.copy(masteryState = MasteryState.PROVISIONAL_MASTERY.name, attemptsCount = 1L)
        val plan2 = MasteryEngine.computeProgressiveQuizPlan(
            activeTopic = t2,
            allTopics = listOf(t1Done, t2, t3),
            pastAttempts = emptyList()
        )
        assertEquals(2, plan2.conceptOrdinal)
        assertEquals(7, plan2.questionCount)
        assertFalse(plan2.allConceptsCompleted)

        // After completing Concept 1 & 2, Concept 3 quiz increases to 10 questions
        val t2Done = t2.copy(masteryState = MasteryState.MASTERED.name, attemptsCount = 2L)
        val t3Done = t3.copy(masteryState = MasteryState.MASTERED.name, attemptsCount = 1L)
        val plan3 = MasteryEngine.computeProgressiveQuizPlan(
            activeTopic = t3,
            allTopics = listOf(t1Done, t2Done, t3),
            pastAttempts = emptyList()
        )
        assertEquals(3, plan3.conceptOrdinal)
        assertEquals(10, plan3.questionCount)

        // Concept 4 reaches 12 questions, Concept 5 reaches 13 questions
        val t4 = topic("t4", "Rook Endgames", 3)
        val t4Done = t4.copy(masteryState = MasteryState.MASTERED.name, attemptsCount = 1L)
        val t5 = topic("t5", "Pawn Structure", 4)
        val plan4 = MasteryEngine.computeProgressiveQuizPlan(
            activeTopic = t4,
            allTopics = listOf(t1Done, t2Done, t3Done, t4, t5),
            pastAttempts = emptyList()
        )
        assertEquals(4, plan4.conceptOrdinal)
        assertEquals(12, plan4.questionCount)

        val plan5 = MasteryEngine.computeProgressiveQuizPlan(
            activeTopic = t5,
            allTopics = listOf(t1Done, t2Done, t3Done, t4Done, t5),
            pastAttempts = emptyList()
        )
        assertEquals(5, plan5.conceptOrdinal)
        assertEquals(13, plan5.questionCount)

        // Once all concepts are mastered/provisional, 25-question Final Assessment is unlocked
        val planFinal = MasteryEngine.computeProgressiveQuizPlan(
            activeTopic = t3Done,
            allTopics = listOf(t1Done, t2Done, t3Done),
            pastAttempts = emptyList()
        )
        assertTrue(planFinal.allConceptsCompleted)
        assertEquals(3, planFinal.completedCount)
    }

    @Test
    fun `post-quiz report tracks deltas, improved vs slipped weak spots, and recurring error patterns`() {
        val pastAttempts = listOf(
            AssessmentAttempt(
                id = "prev_recent",
                topicId = "MIXED_TEST",
                topicTitle = "Mixed Concepts Test",
                assessmentType = AssessmentType.RETENTION_CHECK.name,
                accuracyPercent = 65L,
                misconceptions = listOf(
                    "[Forks & Pins: 40%] Missed knight fork geometry",
                    "[Endgame Opposition: 90%]"
                ),
                aiGeneratedLabel = "Mixed Test • 2 concepts"
            ),
            AssessmentAttempt(
                id = "prev_older",
                topicId = "t1",
                topicTitle = "Forks & Pins",
                assessmentType = AssessmentType.TOPIC_CHECK.name,
                accuracyPercent = 50L,
                misconceptions = listOf("Missed knight fork geometry"),
                aiGeneratedLabel = "Concept Quiz • 5Q (#1)"
            )
        )

        val questions = listOf(
            PracticeQuestion(0, QuestionFormat.MULTIPLE_CHOICE, "Q1", listOf("A", "B"), "A", "", "", "Forks & Pins"),
            PracticeQuestion(1, QuestionFormat.MULTIPLE_CHOICE, "Q2", listOf("A", "B"), "A", "", "", "Forks & Pins"),
            PracticeQuestion(2, QuestionFormat.MULTIPLE_CHOICE, "Q3", listOf("A", "B"), "A", "", "", "Endgame Opposition"),
            PracticeQuestion(3, QuestionFormat.SHORT_ANSWER, "Q4", emptyList(), "King stays opposite", "", "", "Endgame Opposition")
        )
        val evaluated = EvaluatedQuizResult(
            score = 3.0,
            maxScore = 4.0,
            accuracyPercent = 75,
            evaluations = listOf(
                QuestionEvaluation(0, true, "A", "A", "Good"),
                QuestionEvaluation(1, true, "A", "A", "Good"),
                QuestionEvaluation(2, true, "A", "A", "Good"),
                QuestionEvaluation(3, false, "Push pawn", "King stays opposite", "Review opposition")
            ),
            misconceptions = listOf("Overlooks distant opposition squares"),
            feedbackSummary = "Good progress."
        )

        val report = MasteryEngine.buildPostQuizComparisonReport(
            quizKind = QuizModeKind.MIXED_TEST,
            quizTitle = "Mixed Concepts Test",
            questions = questions,
            evaluated = evaluated,
            pastAttempts = pastAttempts,
            subjectOrSkill = "Chess"
        )

        // Overall deltas: current 75% vs previous 65% (+10%), vs historical avg (65+50)/2=58% (+17%)
        assertEquals(65, report.previousQuizAccuracy)
        assertEquals(10, report.deltaFromPrevious)
        assertEquals(58, report.historicalAverageAccuracy)
        assertEquals(17, report.deltaFromAverage)
        assertEquals(listOf(50, 65, 75), report.recentAccuracyTrend)

        // Forks & Pins improved from 40% -> 100%; Endgame Opposition slipped from 90% -> 50%
        assertTrue(report.improvedSpots.any { it.contains("Forks & Pins") && it.contains("40% → 100%") })
        assertTrue(report.slippedSpots.any { it.contains("Endgame Opposition") && it.contains("90% → 50%") })

        // Weak area flagged for Endgame Opposition with actionable study steps
        val endgameWeak = report.weakAreas.firstOrNull { it.areaName == "Endgame Opposition" }
        assertTrue(endgameWeak != null)
        assertEquals(WeakSpotTrend.SLIPPED, endgameWeak!!.trend)
        assertTrue(endgameWeak.actionSteps.isNotEmpty())
    }

    @Test
    fun `stored misconceptions encoding stays bounded for firestore rules`() {
        val q = (0 until 12).map { i ->
            PracticeQuestion(i, QuestionFormat.TRUE_FALSE, "Q$i", listOf("True", "False"), "True", "", "", "Concept $i")
        }
        val ev = EvaluatedQuizResult(
            score = 6.0,
            maxScore = 12.0,
            accuracyPercent = 50,
            evaluations = q.map { QuestionEvaluation(it.index, it.index % 2 == 0, "True", "True", "") },
            misconceptions = listOf("Gap A", "Gap B"),
            feedbackSummary = "Needs work"
        )
        val report = MasteryEngine.buildPostQuizComparisonReport(
            quizKind = QuizModeKind.FINAL_ASSESSMENT,
            quizTitle = "Final",
            questions = q,
            evaluated = ev,
            pastAttempts = emptyList(),
            subjectOrSkill = "Physics"
        )
        val stored = MasteryEngine.buildStoredMisconceptions(ev, report.conceptBreakdowns)
        assertTrue(stored.size <= 10)
        val parsed = MasteryEngine.parseConceptBreakdownTags(stored)
        assertTrue(parsed.isNotEmpty())
    }

    @Test
    fun `streak milestones trigger on every 7 to 8 day cycle and report preserves remedial videos`() {
        assertFalse(MasteryEngine.evaluateStreakMilestone(0L).isMilestoneDay)
        assertEquals(7, MasteryEngine.evaluateStreakMilestone(0L).daysUntilNextMilestone)

        assertFalse(MasteryEngine.evaluateStreakMilestone(6L).isMilestoneDay)
        assertEquals(1, MasteryEngine.evaluateStreakMilestone(6L).daysUntilNextMilestone)

        val day7 = MasteryEngine.evaluateStreakMilestone(7L)
        assertTrue(day7.isMilestoneDay)
        assertEquals(1, day7.milestoneCycle)
        assertEquals(0, day7.daysUntilNextMilestone)

        val day8 = MasteryEngine.evaluateStreakMilestone(8L)
        assertTrue(day8.isMilestoneDay)
        assertEquals(1, day8.milestoneCycle)

        val day9 = MasteryEngine.evaluateStreakMilestone(9L)
        assertFalse(day9.isMilestoneDay)
        assertEquals(5, day9.daysUntilNextMilestone)

        assertTrue(MasteryEngine.evaluateStreakMilestone(14L).isMilestoneDay)
        assertTrue(MasteryEngine.evaluateStreakMilestone(15L).isMilestoneDay)

        val remedial = listOf(
            CuratedVideoResource(
                title = "Opposition Explained Visually",
                channelOrSource = "Daniel Naroditsky",
                searchQueryOrUrl = "Daniel Naroditsky endgame opposition chess",
                watchForNote = "Watch how critical squares shift with pawn rank",
                isRemedial = true
            )
        )
        val report = MasteryEngine.buildPostQuizComparisonReport(
            quizKind = QuizModeKind.CONCEPT_QUIZ,
            quizTitle = "Endgame Opposition",
            questions = listOf(
                PracticeQuestion(0, QuestionFormat.MULTIPLE_CHOICE, "Q1", listOf("A", "B"), "A", "", "", "Endgame Opposition")
            ),
            evaluated = EvaluatedQuizResult(
                score = 0.0,
                maxScore = 1.0,
                accuracyPercent = 0,
                evaluations = listOf(QuestionEvaluation(0, false, "B", "A", "Review opposition")),
                misconceptions = listOf("Missed opposition"),
                feedbackSummary = "Review opposition."
            ),
            pastAttempts = emptyList(),
            subjectOrSkill = "Chess",
            remedialVideos = remedial
        )
        assertEquals(1, report.remedialVideos.size)
        assertTrue(report.remedialVideos.first().isRemedial)
    }
}
