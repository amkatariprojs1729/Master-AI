package com.example.model

enum class SkillCategory(
    val id: String,
    val label: String,
    val shortLabel: String,
    val description: String
) {
    MIND_STRATEGY(
        id = "mind_strategy",
        label = "Mind & Strategy",
        shortLabel = "Mind",
        description = "Chess, psychology, gaming, Rubik's cube, and deep reading"
    ),
    CREATIVE_EXPRESSION(
        id = "creative_expression",
        label = "Creative & Expression",
        shortLabel = "Creative",
        description = "Drawing, painting, music, handwriting, books, and research papers"
    ),
    COMMUNICATION_CAREER(
        id = "communication_career",
        label = "Communication & Career",
        shortLabel = "Career",
        description = "Public speaking, teaching, and both sides of interviewing"
    ),
    HANDS_ON_LIFESTYLE(
        id = "hands_on_lifestyle",
        label = "Hands-On & Lifestyle",
        shortLabel = "Hands-On",
        description = "Multi-language coding, cooking, yoga, sports, and gardening"
    );

    companion object {
        fun fromId(id: String?): SkillCategory? =
            entries.firstOrNull { it.id == id }
    }
}

data class PracticeRoutineTemplate(
    val id: String,
    val title: String,
    val cadence: String,
    val focusStage: String,
    val durationMinutes: Int,
    val drillSteps: List<String>,
    val targetOutcome: String
)

data class SkillTemplate(
    val id: String,
    val name: String,
    val category: SkillCategory,
    val tagline: String,
    val defaultGoal: String,
    val searchAliases: List<String> = emptyList(),
    val variantLabel: String = "",
    val variants: List<String> = emptyList(),
    val beginnerMilestones: List<GeneratedTopicSpec>,
    val intermediateMilestones: List<GeneratedTopicSpec>,
    val advancedMilestones: List<GeneratedTopicSpec>,
    val practiceRoutines: List<PracticeRoutineTemplate>
) {
    val totalMilestones: Int
        get() = beginnerMilestones.size + intermediateMilestones.size + advancedMilestones.size
}
