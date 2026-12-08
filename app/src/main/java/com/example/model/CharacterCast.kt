package com.example.model

import androidx.annotation.DrawableRes
import com.example.R

data class CoachCharacterProfile(
    val id: CoachCharacterId,
    val name: String,
    val roleTitle: String,
    val emojiBadge: String,
    @DrawableRes val avatarRes: Int,
    val introLine: String
)

object CharacterCast {

    val mentorSol = CoachCharacterProfile(
        id = CoachCharacterId.MENTOR_SOL,
        name = "Sage Sol",
        roleTitle = "Encouraging Mentor",
        emojiBadge = "🦉",
        avatarRes = R.drawable.img_char_mentor_sol,
        introLine = "I break down one concept at a time with first-principles clarity and hand-picked videos."
    )

    val quizMasterPip = CoachCharacterProfile(
        id = CoachCharacterId.QUIZ_MASTER_PIP,
        name = "Pip Spark",
        roleTitle = "Playful Quiz Master",
        emojiBadge = "🦊",
        avatarRes = R.drawable.img_char_quiz_pip,
        introLine = "I run no-spoiler progressive quizzes (5 → 7 → 10 → 12+), mixed tests, and 25-question finals!"
    )

    val analystNova = CoachCharacterProfile(
        id = CoachCharacterId.ANALYST_NOVA,
        name = "Nova Lens",
        roleTitle = "Detail-Oriented Analyst",
        emojiBadge = "🐱",
        avatarRes = R.drawable.img_char_analyst_nova,
        introLine = "I compare every quiz against your history, spot weak patterns, and map targeted drills."
    )

    val focusWardenKael = CoachCharacterProfile(
        id = CoachCharacterId.FOCUS_WARDEN_KAEL,
        name = "Kael Shield",
        roleTitle = "Focus Warden",
        emojiBadge = "🛡️",
        avatarRes = R.drawable.img_char_warden_kael,
        introLine = "I guard your study & quiz focus blocks, enforce app lock, and protect your daily streak."
    )

    val allCharacters = listOf(mentorSol, quizMasterPip, analystNova, focusWardenKael)

    fun mentorLessonLine(topicTitle: String): String =
        "Let's focus cleanly on \"$topicTitle\". Read the breakdown, watch a curated video for another angle, then take your quiz!"

    fun quizStartLine(quizKind: QuizModeKind, questionCount: Int, conceptOrdinal: Int): String = when (quizKind) {
        QuizModeKind.CONCEPT_QUIZ ->
            "Concept #$conceptOrdinal Quiz is live ($questionCount questions)! No spoilers—lock in your attempts one by one."
        QuizModeKind.RETENTION_DRILL ->
            "Quick Retention Check ($questionCount questions) ready! Let's see how firmly this concept stuck."
        QuizModeKind.MIXED_TEST ->
            "Mixed Concepts Arena ($questionCount questions) unlocked! Switching gears across your covered concepts."
        QuizModeKind.FINAL_ASSESSMENT ->
            "The 25-Question Final Mastery Test begins! Pace yourself and show full command of your roadmap."
    }

    fun quizHintInCharacter(hintText: String): String =
        "Pip whispers a clue: \"$hintText\" — You've got this!"

    fun analystReportLine(accuracyPercent: Int, deltaFromPrev: Int?): String = when {
        accuracyPercent >= 85 && (deltaFromPrev ?: 0) >= 0 ->
            "Sharp execution ($accuracyPercent%). Your recall momentum is climbing cleanly—check the comparisons below."
        accuracyPercent < 75 ->
            "Score landed at $accuracyPercent%. I flagged the exact weak spots and pulled remedial videos to patch them right away."
        deltaFromPrev != null && deltaFromPrev < 0 ->
            "Accuracy shifted ${deltaFromPrev}% from your last check. Let's inspect which concept slipped and stabilize it."
        else ->
            "Solid $accuracyPercent% run! Review the side-by-side breakdown below before advancing."
    }

    fun wardenDistractionLine(streakDays: Long, distractionCount: Int): String {
        val streakText = if (streakDays > 0) "your $streakDays-day streak" else "your active focus block"
        return "Hold on! I logged distraction #$distractionCount because you left the study window. Protect $streakText and finish this block before switching apps."
    }

    fun wardenEarlyExitLine(streakDays: Long): String {
        val streakText = if (streakDays > 0) "your $streakDays-day streak" else "this session's integrity"
        return "Whoa there—leaving mid-session breaks your focus block! Stay locked in to protect $streakText and earn your full report."
    }
}
