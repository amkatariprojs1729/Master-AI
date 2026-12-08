package com.example.model

object SkillCatalog {

    val allSkills: List<SkillTemplate> =
        MindAndCreativeSkills.mindAndStrategySkills +
            MindAndCreativeSkills.creativeAndExpressionSkills +
            CommunicationAndLifestyleSkills.communicationAndCareerSkills +
            CommunicationAndLifestyleSkills.handsOnAndLifestyleSkills

    fun skillsForCategory(category: SkillCategory?): List<SkillTemplate> {
        return if (category == null) allSkills else allSkills.filter { it.category == category }
    }

    fun searchSkills(query: String, category: SkillCategory? = null): List<SkillTemplate> {
        val base = skillsForCategory(category)
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return base
        return base.filter { skill ->
            skill.name.contains(trimmed, ignoreCase = true) ||
                skill.tagline.contains(trimmed, ignoreCase = true) ||
                skill.category.label.contains(trimmed, ignoreCase = true) ||
                skill.searchAliases.any { it.contains(trimmed, ignoreCase = true) } ||
                skill.variants.any { it.contains(trimmed, ignoreCase = true) }
        }
    }

    fun findById(id: String): SkillTemplate? = allSkills.firstOrNull { it.id == id }

    fun findSkillForJourney(journey: LearningJourney?): SkillTemplate? {
        if (journey == null) return null
        val haystack = "${journey.subjectOrExam} ${journey.title} ${journey.goalSummary}".lowercase()
        // Check exact or primary skill name matches first
        val directMatch = allSkills.firstOrNull { skill ->
            haystack.contains(skill.name.lowercase()) ||
                skill.name.lowercase().split("&", "(", ")")
                    .map { it.trim() }
                    .filter { it.length >= 4 }
                    .any { token -> haystack.contains(token) }
        }
        if (directMatch != null) return directMatch

        // Fallback to variant & alias matching (e.g., Python, Kotlin, Guitar, Piano, Tennis)
        return allSkills.firstOrNull { skill ->
            skill.variants.any { variant ->
                val v = variant.lowercase()
                v.length >= 2 && Regex("\\b${Regex.escape(v)}\\b").containsMatchIn(haystack)
            } || skill.searchAliases.any { alias ->
                haystack.contains(alias.lowercase())
            }
        }
    }

    fun buildCuratedRoadmap(
        skill: SkillTemplate,
        selectedVariant: String? = null,
        startingLevel: String = "Beginner"
    ): GeneratedRoadmap {
        val cleanVariant = selectedVariant?.trim()?.takeIf { it.isNotEmpty() }
        val normalizedName = when {
            cleanVariant != null && skill.id == "coding_multi_language" -> "$cleanVariant Coding"
            cleanVariant != null -> "${skill.name} ($cleanVariant)"
            else -> skill.name
        }

        val combinedSpecs = (
            skill.beginnerMilestones +
                skill.intermediateMilestones +
                skill.advancedMilestones
            ).map { spec ->
            val initialState = when {
                startingLevel.equals("Advanced", ignoreCase = true) -> when (spec.chapterIndex) {
                    0 -> MasteryState.MASTERED
                    1 -> MasteryState.PROVISIONAL_MASTERY
                    else -> MasteryState.LEARNING
                }
                startingLevel.equals("Intermediate", ignoreCase = true) -> when (spec.chapterIndex) {
                    0 -> MasteryState.PROVISIONAL_MASTERY
                    1 -> MasteryState.LEARNING
                    else -> MasteryState.NOT_STARTED
                }
                else -> MasteryState.NOT_STARTED
            }
            spec.copy(initialMasteryState = initialState)
        }

        val goalText = if (cleanVariant != null) {
            "${skill.defaultGoal} — focused track for $cleanVariant."
        } else {
            skill.defaultGoal
        }

        return GeneratedRoadmap(
            journeyTitle = "$normalizedName Mastery Path",
            goalSummary = goalText,
            topics = combinedSpecs
        )
    }
}
