package com.example

import com.example.model.JourneyMode
import com.example.model.LearningJourney
import com.example.model.MasteryState
import com.example.model.SkillCatalog
import com.example.model.SkillCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SkillCatalogTest {

    @Test
    fun catalog_containsAll20SkillsAcross4Categories() {
        assertEquals(20, SkillCatalog.allSkills.size)
        assertEquals(5, SkillCatalog.skillsForCategory(SkillCategory.MIND_STRATEGY).size)
        assertEquals(6, SkillCatalog.skillsForCategory(SkillCategory.CREATIVE_EXPRESSION).size)
        assertEquals(4, SkillCatalog.skillsForCategory(SkillCategory.COMMUNICATION_CAREER).size)
        assertEquals(5, SkillCatalog.skillsForCategory(SkillCategory.HANDS_ON_LIFESTYLE).size)

        val expectedIds = setOf(
            // Mind & Strategy
            "chess", "psychology", "gaming", "rubiks_cube", "reading",
            // Creative & Expression
            "drawing", "painting", "musical_instruments", "handwriting",
            "writing_publishing_books", "reading_writing_research_papers",
            // Communication & Career
            "public_speaking", "teaching", "preparing_for_interviews", "conducting_interviews",
            // Hands-On & Lifestyle
            "coding_multi_language", "cooking", "yoga", "sports", "gardening"
        )
        assertEquals(expectedIds, SkillCatalog.allSkills.map { it.id }.toSet())
    }

    @Test
    fun everySkill_hasBeginnerIntermediateAdvancedMilestonesAndPracticeRoutines() {
        SkillCatalog.allSkills.forEach { skill ->
            assertTrue("${skill.id} missing beginner milestones", skill.beginnerMilestones.isNotEmpty())
            assertTrue("${skill.id} missing intermediate milestones", skill.intermediateMilestones.isNotEmpty())
            assertTrue("${skill.id} missing advanced milestones", skill.advancedMilestones.isNotEmpty())

            assertTrue("${skill.id} beginner chapterIndex should be 0", skill.beginnerMilestones.all { it.chapterIndex == 0 })
            assertTrue("${skill.id} intermediate chapterIndex should be 1", skill.intermediateMilestones.all { it.chapterIndex == 1 })
            assertTrue("${skill.id} advanced chapterIndex should be 2", skill.advancedMilestones.all { it.chapterIndex == 2 })

            val allMilestones = skill.beginnerMilestones + skill.intermediateMilestones + skill.advancedMilestones
            allMilestones.forEach { spec ->
                assertTrue("${skill.id} milestone title blank", spec.title.isNotBlank())
                assertTrue("${skill.id} milestone objectives empty", spec.objectives.isNotEmpty())
                assertTrue("${skill.id} milestone minutes <= 0", spec.estimatedMinutes > 0)
            }

            assertTrue("${skill.id} should have at least 3 routines", skill.practiceRoutines.size >= 3)
            val stages = skill.practiceRoutines.map { it.focusStage }.toSet()
            assertTrue("${skill.id} routines should cover Beginner", "Beginner" in stages)
            assertTrue("${skill.id} routines should cover Intermediate", "Intermediate" in stages)
            assertTrue("${skill.id} routines should cover Advanced", "Advanced" in stages)
            skill.practiceRoutines.forEach { routine ->
                assertTrue("${skill.id} routine steps empty", routine.drillSteps.isNotEmpty())
                assertTrue("${skill.id} routine duration <= 0", routine.durationMinutes > 0)
            }
        }
    }

    @Test
    fun variants_presentForMultiTrackSkills() {
        val coding = SkillCatalog.findById("coding_multi_language")
        assertNotNull(coding)
        assertTrue(coding!!.variants.containsAll(listOf("Python", "Kotlin", "Rust", "TypeScript", "Go", "C++", "SQL")))

        val instruments = SkillCatalog.findById("musical_instruments")
        assertNotNull(instruments)
        assertTrue(instruments!!.variants.containsAll(listOf("Guitar", "Piano", "Violin")))

        val sports = SkillCatalog.findById("sports")
        assertNotNull(sports)
        assertTrue(sports!!.variants.containsAll(listOf("Running", "Tennis", "Basketball")))
    }

    @Test
    fun buildCuratedRoadmap_calibratesMasteryStatesByStartingLevel() {
        val chess = SkillCatalog.findById("chess")!!
        val beginner = SkillCatalog.buildCuratedRoadmap(chess, selectedVariant = null, startingLevel = "Beginner")
        assertEquals("Chess Mastery Path", beginner.journeyTitle)
        assertTrue(beginner.topics.all { it.initialMasteryState == MasteryState.NOT_STARTED })

        val intermediate = SkillCatalog.buildCuratedRoadmap(chess, selectedVariant = null, startingLevel = "Intermediate")
        assertTrue(intermediate.topics.filter { it.chapterIndex == 0 }.all { it.initialMasteryState == MasteryState.PROVISIONAL_MASTERY })
        assertTrue(intermediate.topics.filter { it.chapterIndex == 1 }.all { it.initialMasteryState == MasteryState.LEARNING })
        assertTrue(intermediate.topics.filter { it.chapterIndex == 2 }.all { it.initialMasteryState == MasteryState.NOT_STARTED })

        val advanced = SkillCatalog.buildCuratedRoadmap(chess, selectedVariant = null, startingLevel = "Advanced")
        assertTrue(advanced.topics.filter { it.chapterIndex == 0 }.all { it.initialMasteryState == MasteryState.MASTERED })
        assertTrue(advanced.topics.filter { it.chapterIndex == 1 }.all { it.initialMasteryState == MasteryState.PROVISIONAL_MASTERY })
        assertTrue(advanced.topics.filter { it.chapterIndex == 2 }.all { it.initialMasteryState == MasteryState.LEARNING })

        val coding = SkillCatalog.findById("coding_multi_language")!!
        val rustPath = SkillCatalog.buildCuratedRoadmap(coding, selectedVariant = "Rust", startingLevel = "Beginner")
        assertEquals("Rust Coding Mastery Path", rustPath.journeyTitle)
        assertTrue(rustPath.goalSummary.contains("Rust"))
    }

    @Test
    fun searchSkills_and_findSkillForJourney_resolveVariantsAndAliases() {
        val pythonResults = SkillCatalog.searchSkills("Python")
        assertEquals(listOf("coding_multi_language"), pythonResults.map { it.id })

        val speedcubingResults = SkillCatalog.searchSkills("speedcubing")
        assertEquals(listOf("rubiks_cube"), speedcubingResults.map { it.id })

        val creativeMatches = SkillCatalog.searchSkills("", SkillCategory.CREATIVE_EXPRESSION)
        assertEquals(6, creativeMatches.size)

        val guitarJourney = LearningJourney(
            id = "j1",
            mode = JourneyMode.MASTERY.name,
            title = "Musical Instruments (Guitar) Mastery Path",
            subjectOrExam = "Musical Instruments (Guitar)"
        )
        assertEquals("musical_instruments", SkillCatalog.findSkillForJourney(guitarJourney)?.id)

        val kotlinJourney = LearningJourney(
            id = "j2",
            mode = JourneyMode.MASTERY.name,
            title = "Kotlin Coding Mastery Path",
            subjectOrExam = "Kotlin Coding"
        )
        assertEquals("coding_multi_language", SkillCatalog.findSkillForJourney(kotlinJourney)?.id)
    }
}
