package com.example.domain

import com.example.model.JourneyMode
import com.example.model.LearningJourney
import com.example.model.MasteryState
import com.example.model.RoadmapTopic
import kotlin.math.abs

enum class CourseDomainCategory(val displayName: String) {
    CODING_TECH("Coding & Tech"),
    MATH_QUANT("Mathematics & Logic"),
    SCIENCE_ENGINEERING("Science & Engineering"),
    MIND_STRATEGY("Mind & Strategy"),
    CREATIVE_EXPRESSION("Creative & Expression"),
    COMMUNICATION_CAREER("Communication & Career"),
    HANDS_ON_LIFESTYLE("Hands-On & Lifestyle"),
    EXAM_MASTERY("Exam Strategy"),
    GENERAL_MASTERY("Universal Mastery")
}

data class CourseQuoteItem(
    val id: String,
    val category: CourseDomainCategory,
    val courseContextLabel: String,
    val quote: String,
    val attribution: String,
    val confidenceBooster: String
)

private data class QuoteTemplate(
    val quote: String,
    val attribution: String,
    val boosterTemplate: String
)

object CourseConfidenceEngine {

    fun classifyCourseDomain(
        subjectOrExam: String,
        title: String = "",
        mode: JourneyMode = JourneyMode.MASTERY
    ): CourseDomainCategory {
        val text = "$subjectOrExam $title".lowercase()

        return when {
            containsAny(
                text,
                "python", "kotlin", "java", "javascript", "typescript", "rust", "c++", "c#",
                "golang", "swift", "sql", "coding", "programming", "algorithm", "data structure",
                "software", "web dev", "android", "compose", "react", "machine learning", "deep learning",
                "system design", "computer science", "devops", "linux", "git"
            ) -> CourseDomainCategory.CODING_TECH

            containsAny(
                text,
                "math", "calculus", "algebra", "geometry", "trigonometry", "linear",
                "statistics", "probability", "discrete", "number theory", "differential",
                "arithmetic", "combinatorics"
            ) -> CourseDomainCategory.MATH_QUANT

            containsAny(
                text,
                "physics", "chemistry", "biology", "organic", "mechanics", "quantum",
                "thermodynamics", "electromagnet", "anatomy", "astronomy", "electronics",
                "circuit", "engineering", "biochem", "ecology"
            ) -> CourseDomainCategory.SCIENCE_ENGINEERING

            containsAny(
                text,
                "chess", "rubik", "cube", "psychology", "gaming", "esports", "strategy",
                "poker", "go game", "speedread", "reading", "memory", "cognitive", "puzzles"
            ) -> CourseDomainCategory.MIND_STRATEGY

            containsAny(
                text,
                "draw", "drawing", "paint", "painting", "sketch", "illustrat", "music",
                "guitar", "piano", "violin", "drums", "singing", "vocal", "handwriting",
                "calligraphy", "writing", "publish", "novel", "poetry", "research paper",
                "academic writing", "design", "photography"
            ) -> CourseDomainCategory.CREATIVE_EXPRESSION

            containsAny(
                text,
                "public speaking", "speech", "debate", "teaching", "mentor", "interview",
                "conducting interviews", "preparing for interviews", "presentation", "negotiation",
                "leadership", "communication", "storytelling", "persuasion"
            ) -> CourseDomainCategory.COMMUNICATION_CAREER

            containsAny(
                text,
                "cook", "cooking", "baking", "culinary", "yoga", "meditation", "mindfulness",
                "sport", "tennis", "basketball", "football", "soccer", "running", "swimming",
                "fitness", "garden", "gardening", "horticulture", "botany", "woodwork", "craft"
            ) -> CourseDomainCategory.HANDS_ON_LIFESTYLE

            mode == JourneyMode.EXAM || containsAny(
                text,
                "exam", "jee", "neet", "upsc", "sat", "act", "gre", "gmat", "lsat",
                "mcat", "ielts", "toefl", "gate", "cat ", "board", "certification", "aws"
            ) -> CourseDomainCategory.EXAM_MASTERY

            else -> CourseDomainCategory.GENERAL_MASTERY
        }
    }

    fun quotesForCourse(
        journey: LearningJourney?,
        activeTopic: RoadmapTopic? = null
    ): List<CourseQuoteItem> {
        val courseName = journey?.subjectOrExam?.takeIf { it.isNotBlank() }
            ?: journey?.title?.takeIf { it.isNotBlank() }
            ?: "your current course"
        val mode = journey?.modeEnum ?: JourneyMode.MASTERY
        val category = classifyCourseDomain(
            subjectOrExam = journey?.subjectOrExam.orEmpty(),
            title = journey?.title.orEmpty(),
            mode = mode
        )
        val topicTitle = activeTopic?.title?.takeIf { it.isNotBlank() }
        val contextLabel = if (topicTitle != null) {
            "$courseName • $topicTitle"
        } else {
            courseName
        }

        val templates = templatesForCategory(category)
        val masteryAdjustment = buildMasteryTailoredNote(
            courseName = courseName,
            topicTitle = topicTitle,
            masteryState = activeTopic?.masteryEnum,
            masteryPercent = journey?.masteryPercent ?: 0L
        )

        // Deterministic offset per course so switching courses immediately surfaces a distinct quote feel.
        val seed = abs((journey?.id.orEmpty() + "|" + courseName).hashCode())
        val rotated = templates.indices.map { offset ->
            templates[(offset + seed) % templates.size]
        }

        return rotated.mapIndexed { idx, template ->
            val resolvedBooster = template.boosterTemplate
                .replace("{COURSE}", courseName)
                .replace("{FOCUS}", topicTitle ?: courseName)
            val fullBooster = if (idx % 2 == 0 && masteryAdjustment.isNotBlank()) {
                "$resolvedBooster $masteryAdjustment"
            } else {
                resolvedBooster
            }
            CourseQuoteItem(
                id = "${category.name}_${journey?.id ?: "default"}_$idx",
                category = category,
                courseContextLabel = contextLabel,
                quote = template.quote,
                attribution = template.attribution,
                confidenceBooster = fullBooster
            )
        }
    }

    fun quoteAtIndex(
        journey: LearningJourney?,
        activeTopic: RoadmapTopic?,
        index: Int
    ): CourseQuoteItem {
        val list = quotesForCourse(journey, activeTopic)
        val safeIdx = ((index % list.size) + list.size) % list.size
        return list[safeIdx]
    }

    fun nextQuoteIndex(currentIndex: Int, totalCount: Int): Int {
        if (totalCount <= 1) return 0
        return (currentIndex + 1) % totalCount
    }

    private fun buildMasteryTailoredNote(
        courseName: String,
        topicTitle: String?,
        masteryState: MasteryState?,
        masteryPercent: Long
    ): String {
        val target = topicTitle ?: courseName
        return when (masteryState) {
            MasteryState.NEEDS_REVISION ->
                "Re-visiting $target is where fuzzy intuition sharpens into mastery."
            MasteryState.LEARNING,
            MasteryState.PRACTISING ->
                "Every focused rep on $target moves $courseName forward."
            MasteryState.PROVISIONAL_MASTERY ->
                "One more clean recall check will lock $target in long-term memory."
            MasteryState.MASTERED ->
                "At $masteryPercent% overall mastery, you're building real fluency across $courseName."
            MasteryState.NOT_STARTED ->
                "Starting $target with curiosity is half the win."
            null ->
                if (masteryPercent > 0L) {
                    "You're already $masteryPercent% through $courseName—keep the momentum going."
                } else {
                    "Clear foundations in $courseName compound fast."
                }
        }
    }

    private fun containsAny(haystack: String, vararg needles: String): Boolean {
        return needles.any { haystack.contains(it) }
    }

    private fun templatesForCategory(category: CourseDomainCategory): List<QuoteTemplate> {
        return when (category) {
            CourseDomainCategory.CODING_TECH -> listOf(
                QuoteTemplate(
                    quote = "First, solve the problem. Then, write the code.",
                    attribution = "John Johnson",
                    boosterTemplate = "Trace {FOCUS} in plain English before touching syntax—your {COURSE} intuition is getting sharper."
                ),
                QuoteTemplate(
                    quote = "Make it work, make it right, make it fast.",
                    attribution = "Kent Beck",
                    boosterTemplate = "Working prototypes beat silent perfectionism. Ship one small test case in {FOCUS} today."
                ),
                QuoteTemplate(
                    quote = "Programs must be written for people to read, and only incidentally for machines to execute.",
                    attribution = "Harold Abelson",
                    boosterTemplate = "When {COURSE} feels dense, simplify variable names and walk through {FOCUS} line by line."
                ),
                QuoteTemplate(
                    quote = "Simplicity is prerequisite for reliability.",
                    attribution = "Edsger W. Dijkstra",
                    boosterTemplate = "Breaking {FOCUS} down into clean, testable pieces is how senior engineers conquer {COURSE}."
                ),
                QuoteTemplate(
                    quote = "Every great developer you know got there by solving problems they were unqualified to solve until they actually did it.",
                    attribution = "Patrick McKenzie",
                    boosterTemplate = "Bugs in {FOCUS} aren't setbacks—they are live feedback loops making your {COURSE} mental model bulletproof."
                ),
                QuoteTemplate(
                    quote = "Talk is cheap. Show me the code.",
                    attribution = "Linus Torvalds",
                    boosterTemplate = "Turn {FOCUS} into one tiny hands-on snippet right now and watch {COURSE} click."
                )
            )

            CourseDomainCategory.MATH_QUANT -> listOf(
                QuoteTemplate(
                    quote = "Pure mathematics is, in its way, the poetry of logical ideas.",
                    attribution = "Albert Einstein",
                    boosterTemplate = "Slow down and ask why each step in {FOCUS} is true—conceptual clarity unlocks all of {COURSE}."
                ),
                QuoteTemplate(
                    quote = "It is not that I'm so smart, it's just that I stay with problems longer.",
                    attribution = "Albert Einstein",
                    boosterTemplate = "Staring at a tough {FOCUS} problem for two extra minutes is where mathematical breakthroughs happen in {COURSE}."
                ),
                QuoteTemplate(
                    quote = "In mathematics you don't understand things. You just get used to them.",
                    attribution = "John von Neumann",
                    boosterTemplate = "Familiarity builds confidence: work two clean examples in {FOCUS} and {COURSE} will start feeling natural."
                ),
                QuoteTemplate(
                    quote = "The essence of mathematics lies in its freedom.",
                    attribution = "Georg Cantor",
                    boosterTemplate = "Test edge cases and draw quick sketches for {FOCUS}; seeing the structure makes {COURSE} click."
                ),
                QuoteTemplate(
                    quote = "What we know is not much. What we do not know is immense.",
                    attribution = "Pierre-Simon Laplace",
                    boosterTemplate = "You don't need to memorize every formula in {COURSE}—master the core principle behind {FOCUS}."
                ),
                QuoteTemplate(
                    quote = "Do not worry about your difficulties in mathematics. I can assure you mine are still greater.",
                    attribution = "Albert Einstein",
                    boosterTemplate = "Struggling with {FOCUS} simply means you're stretching into real {COURSE} depth."
                )
            )

            CourseDomainCategory.SCIENCE_ENGINEERING -> listOf(
                QuoteTemplate(
                    quote = "Somewhere, something incredible is waiting to be known.",
                    attribution = "Carl Sagan",
                    boosterTemplate = "Approach {FOCUS} like an experiment: predict what should happen first, then verify it in {COURSE}."
                ),
                QuoteTemplate(
                    quote = "Nothing in life is to be feared, it is only to be understood.",
                    attribution = "Marie Curie",
                    boosterTemplate = "Complex mechanisms in {COURSE} shrink fast once you map the cause and effect in {FOCUS}."
                ),
                QuoteTemplate(
                    quote = "Study hard what interests you the most in the most undisciplined, irreverent and original manner possible.",
                    attribution = "Richard Feynman",
                    boosterTemplate = "Try explaining {FOCUS} in simple everyday words—if you can teach it simply, you own that piece of {COURSE}."
                ),
                QuoteTemplate(
                    quote = "Scientists have become the bearers of the torch of discovery in our quest for knowledge.",
                    attribution = "Stephen Hawking",
                    boosterTemplate = "Connect {FOCUS} to a real-world phenomenon you can picture; that anchor makes {COURSE} unforgettable."
                ),
                QuoteTemplate(
                    quote = "Science is organized knowledge. Wisdom is organized life.",
                    attribution = "Herbert Spencer",
                    boosterTemplate = "Notice the units, constraints, and boundary cases in {FOCUS}—strong habits win in {COURSE}."
                ),
                QuoteTemplate(
                    quote = "An experiment is a question which science poses to Nature, and a measurement is the recording of Nature's answer.",
                    attribution = "Max Planck",
                    boosterTemplate = "Test your intuition on {FOCUS} with a quick quiz check right after reading."
                )
            )

            CourseDomainCategory.MIND_STRATEGY -> listOf(
                QuoteTemplate(
                    quote = "Tactics is knowing what to do when there is something to do; strategy is knowing what to do when there is nothing to do.",
                    attribution = "Savielly Tartakower",
                    boosterTemplate = "Look one move deeper on {FOCUS} today—quiet pattern recognition compounds quickly in {COURSE}."
                ),
                QuoteTemplate(
                    quote = "Every master was once a disaster.",
                    attribution = "T. Harv Eker",
                    boosterTemplate = "Missed patterns in {FOCUS} are gold: spotting one mistake now protects dozens of future rounds in {COURSE}."
                ),
                QuoteTemplate(
                    quote = "You may learn much more from a game you lose than from a game you win.",
                    attribution = "José Raúl Capablanca",
                    boosterTemplate = "Reviewing where {FOCUS} slipped builds sharper foresight than effortless wins in {COURSE}."
                ),
                QuoteTemplate(
                    quote = "Speed comes from accuracy, smoothness, and lookahead—never panic.",
                    attribution = "Mastery Principle",
                    boosterTemplate = "Practice {FOCUS} smoothly at 70% speed first; fluidity naturally brings pace in {COURSE}."
                ),
                QuoteTemplate(
                    quote = "Knowledge is power only when organized into clear mental models.",
                    attribution = "Strategic Principle",
                    boosterTemplate = "Chunk {FOCUS} into recognizable cues so your brain spots the right response instantly in {COURSE}."
                ),
                QuoteTemplate(
                    quote = "In the middle of difficulty lies opportunity.",
                    attribution = "Albert Einstein",
                    boosterTemplate = "Complex positions in {COURSE} test your calm—trust your structured process on {FOCUS}."
                )
            )

            CourseDomainCategory.CREATIVE_EXPRESSION -> listOf(
                QuoteTemplate(
                    quote = "Inspiration exists, but it has to find you working.",
                    attribution = "Pablo Picasso",
                    boosterTemplate = "Do one imperfect 10-minute drill on {FOCUS}—momentum creates ideas faster than waiting in {COURSE}."
                ),
                QuoteTemplate(
                    quote = "Creativity takes courage.",
                    attribution = "Henri Matisse",
                    boosterTemplate = "Let your early drafts or studies in {FOCUS} be bold and messy; refinement comes next in {COURSE}."
                ),
                QuoteTemplate(
                    quote = "You can't use up creativity. The more you use, the more you have.",
                    attribution = "Maya Angelou",
                    boosterTemplate = "Finish one small creative study in {FOCUS} today to expand your expressive range in {COURSE}."
                ),
                QuoteTemplate(
                    quote = "Start where you are. Use what you have. Do what you can.",
                    attribution = "Arthur Ashe",
                    boosterTemplate = "Consistent short reps on {FOCUS} shape muscle memory and personal voice across {COURSE}."
                ),
                QuoteTemplate(
                    quote = "To practice any art, no matter how well or badly, is a way to make your soul grow.",
                    attribution = "Kurt Vonnegut",
                    boosterTemplate = "Focus on craft fundamentals inside {FOCUS}; technique gives your creativity room to soar in {COURSE}."
                ),
                QuoteTemplate(
                    quote = "Amateurs sit and wait for inspiration, the rest of us just get up and go to work.",
                    attribution = "Stephen King",
                    boosterTemplate = "Show up for one deliberate creative block on {FOCUS}—you are building real mastery in {COURSE}."
                )
            )

            CourseDomainCategory.COMMUNICATION_CAREER -> listOf(
                QuoteTemplate(
                    quote = "Well-timed silence hath more eloquence than speech.",
                    attribution = "Martin Farquhar Tupper",
                    boosterTemplate = "Slow your cadence and pause before key points in {FOCUS}—calm pacing commands attention in {COURSE}."
                ),
                QuoteTemplate(
                    quote = "They may forget what you said, but they will never forget how you made them feel.",
                    attribution = "Carl W. Buehner",
                    boosterTemplate = "Lead with clarity and genuine intent in {FOCUS}; people connect with conviction in {COURSE}."
                ),
                QuoteTemplate(
                    quote = "Before anything else, preparation is the key to success.",
                    attribution = "Alexander Graham Bell",
                    boosterTemplate = "Rehearse your {FOCUS} structure aloud once—hearing yourself builds poise fast in {COURSE}."
                ),
                QuoteTemplate(
                    quote = "The single biggest problem in communication is the illusion that it has taken place.",
                    attribution = "George Bernard Shaw",
                    boosterTemplate = "Anchor {FOCUS} around one crisp takeaway and one vivid example for {COURSE}."
                ),
                QuoteTemplate(
                    quote = "Courage is what it takes to stand up and speak; courage is also what it takes to sit down and listen.",
                    attribution = "Winston Churchill",
                    boosterTemplate = "Active listening sharpens your answers in {FOCUS} and elevates every conversation in {COURSE}."
                ),
                QuoteTemplate(
                    quote = "Confidence comes from hours of preparation meeting one clear story.",
                    attribution = "Mastery Principle",
                    boosterTemplate = "Practice one realistic prompt on {FOCUS} right now—you are sharper than you think in {COURSE}."
                )
            )

            CourseDomainCategory.HANDS_ON_LIFESTYLE -> listOf(
                QuoteTemplate(
                    quote = "We are what we repeatedly do. Excellence, then, is not an act, but a habit.",
                    attribution = "Will Durant",
                    boosterTemplate = "Stay mindful of technique in {FOCUS}; small, steady physical habits transform {COURSE}."
                ),
                QuoteTemplate(
                    quote = "To plant a garden is to believe in tomorrow.",
                    attribution = "Audrey Hepburn",
                    boosterTemplate = "Hands-on skills reward patience—enjoy mastering the tactile rhythm of {FOCUS} in {COURSE}."
                ),
                QuoteTemplate(
                    quote = "The secret of change is to focus all of your energy not on fighting the old, but on building the new.",
                    attribution = "Socrates (Attributed)",
                    boosterTemplate = "Dial in clean posture, timing, or prep on {FOCUS} before speeding up in {COURSE}."
                ),
                QuoteTemplate(
                    quote = "Practice does not make perfect. Only perfect practice makes perfect.",
                    attribution = "Vince Lombardi",
                    boosterTemplate = "One deliberate, attentive session on {FOCUS} beats three rushed ones in {COURSE}."
                ),
                QuoteTemplate(
                    quote = "Cooking, movement, and craft all begin with paying attention to what is right in front of you.",
                    attribution = "Mastery Principle",
                    boosterTemplate = "Observe sensory cues while practicing {FOCUS}; awareness turns {COURSE} into second nature."
                ),
                QuoteTemplate(
                    quote = "Success is the sum of small efforts, repeated day in and day out.",
                    attribution = "Robert Collier",
                    boosterTemplate = "Celebrate showing up for {FOCUS} today—your consistency is paying off in {COURSE}."
                )
            )

            CourseDomainCategory.EXAM_MASTERY -> listOf(
                QuoteTemplate(
                    quote = "Under pressure, you don't rise to the occasion; you sink to the level of your training.",
                    attribution = "Archilochus (Adapted)",
                    boosterTemplate = "Drilling {FOCUS} cleanly under calm focus today makes exam day feel routine in {COURSE}."
                ),
                QuoteTemplate(
                    quote = "Luck is what happens when preparation meets opportunity.",
                    attribution = "Seneca",
                    boosterTemplate = "Target high-yield patterns in {FOCUS} and review why wrong options fail—that adds fast marks in {COURSE}."
                ),
                QuoteTemplate(
                    quote = "Success is the sum of small efforts, repeated day in and day out.",
                    attribution = "Robert Collier",
                    boosterTemplate = "You don't have to conquer the whole {COURSE} syllabus tonight—just own {FOCUS} right now."
                ),
                QuoteTemplate(
                    quote = "It always seems impossible until it's done.",
                    attribution = "Nelson Mandela",
                    boosterTemplate = "Every diagnostic mistake you fix on {FOCUS} is one question already won on {COURSE} test day."
                ),
                QuoteTemplate(
                    quote = "Knowing is not enough; we must apply. Willing is not enough; we must do.",
                    attribution = "Johann Wolfgang von Goethe",
                    boosterTemplate = "Follow up your notes on {FOCUS} with active recall questions to lock in {COURSE} speed and accuracy."
                ),
                QuoteTemplate(
                    quote = "Discipline is choosing between what you want now and what you want most.",
                    attribution = "Abraham Lincoln (Attributed)",
                    boosterTemplate = "Stay locked into this block on {FOCUS}—consistent focus beats last-minute cramming in {COURSE}."
                )
            )

            CourseDomainCategory.GENERAL_MASTERY -> listOf(
                QuoteTemplate(
                    quote = "Tell me and I forget, teach me and I may remember, involve me and I learn.",
                    attribution = "Benjamin Franklin",
                    boosterTemplate = "Engage actively with {FOCUS}—explain a step out loud or try a quick check to solidify {COURSE}."
                ),
                QuoteTemplate(
                    quote = "Live as if you were to die tomorrow. Learn as if you were to live forever.",
                    attribution = "Mahatma Gandhi",
                    boosterTemplate = "Stay curious inside {FOCUS}; every question you ask deepens your hold on {COURSE}."
                ),
                QuoteTemplate(
                    quote = "The expert in anything was once a beginner.",
                    attribution = "Helen Hayes",
                    boosterTemplate = "Every fluent practitioner of {COURSE} once paused right where you are on {FOCUS}—keep stacking reps."
                ),
                QuoteTemplate(
                    quote = "Learning is not attained by chance; it must be sought for with ardor and attended to with diligence.",
                    attribution = "Abigail Adams",
                    boosterTemplate = "One focused block on {FOCUS} builds clarity that carries across all of {COURSE}."
                ),
                QuoteTemplate(
                    quote = "An investment in knowledge pays the best interest.",
                    attribution = "Benjamin Franklin",
                    boosterTemplate = "Every concept you clarify in {FOCUS} makes the next milestone in {COURSE} twice as easy."
                ),
                QuoteTemplate(
                    quote = "Small daily improvements over time lead to stunning results.",
                    attribution = "Robin Sharma",
                    boosterTemplate = "You're already making progress in {COURSE}—give {FOCUS} your full attention for the next few minutes."
                )
            )
        }
    }
}
