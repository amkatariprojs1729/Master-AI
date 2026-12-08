package com.example.data

import android.util.Log
import com.example.model.AssessmentType
import com.example.model.ConceptPerformanceBreakdown
import com.example.model.CuratedVideoResource
import com.example.model.DiagnosticQuestion
import com.example.model.EvaluatedQuizResult
import com.example.model.GeneratedRoadmap
import com.example.model.GeneratedTopicSpec
import com.example.model.JourneyMode
import com.example.model.LearningJourney
import com.example.model.LessonContent
import com.example.model.MasteryState
import com.example.model.MilestoneRewardContent
import com.example.model.MilestoneRewardType
import com.example.model.MockExamPaper
import com.example.model.PracticeQuestion
import com.example.model.PracticeRoutineTemplate
import com.example.model.QuestionEvaluation
import com.example.model.QuestionFormat
import com.example.model.RoadmapTopic
import com.example.model.TeachingMode
import com.example.model.TutorMessage
import com.example.model.WeakAreaRemediation
import com.example.model.WeakSpotTrend
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.net.ConnectException
import java.net.UnknownHostException
import kotlin.math.roundToInt

class MasterAiEngine {

    companion object {
        private const val TAG = "MasterAiEngine"
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private const val CHAT_PRIMARY_TIMEOUT_MS = 30_000L
        private const val CHAT_FALLBACK_TIMEOUT_MS = 40_000L

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )

        fun describeError(error: Throwable, fallback: String): String {
            if (error is TimeoutCancellationException || error is RequestTimeoutException) {
                return "AI request timed out. Please try again."
            }
            val causeChain = generateSequence(error) { it.cause }.toList()
            val combinedLower = causeChain.joinToString(" | ") {
                "${it::class.simpleName}: ${it.message.orEmpty()}"
            }.lowercase()

            if ("app check" in combinedLower || "appcheck" in combinedLower || "attestation" in combinedLower) {
                return "App Check attestation failed. Ensure Firebase AI Logic is configured and relaunch the app."
            }
            if (causeChain.any { it is UnknownHostException || it is ConnectException } ||
                "unable to resolve host" in combinedLower
            ) {
                return "Network error while contacting Gemini. Check your internet connection and try again."
            }
            val rawMsg = error.localizedMessage?.trim().orEmpty()
            val rootCauseMsg = causeChain.drop(1).firstNotNullOfOrNull {
                it.message?.trim()?.takeIf(String::isNotEmpty)
            }
            return when {
                rawMsg.isNotEmpty() && !rawMsg.equals("Something unexpected happened.", ignoreCase = true) -> rawMsg
                !rootCauseMsg.isNullOrEmpty() -> "$fallback ($rootCauseMsg)"
                rawMsg.isNotEmpty() -> rawMsg
                else -> fallback
            }
        }
    }

    private val diagnosticSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "questions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "question" to Schema.string("Clear diagnostic question testing foundational to intermediate knowledge"),
                            "options" to Schema.array(Schema.string(), description = "Exactly 4 concise answer choices"),
                            "correctOptionIndex" to Schema.integer("Zero-based index (0..3) of the correct option"),
                            "conceptTag" to Schema.string("Short name of the concept or prerequisite tested")
                        )
                    )
                )
            )
        )
    }

    private val roadmapSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "journeyTitle" to Schema.string("Concise inspiring title for the learning roadmap"),
                "goalSummary" to Schema.string("1-2 sentence synthesis of the learner's mastery or exam target"),
                "topics" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "chapterIndex" to Schema.integer("0-based chapter index"),
                            "chapterTitle" to Schema.string("Short chapter name"),
                            "title" to Schema.string("Specific topic name"),
                            "summary" to Schema.string("1-2 sentence explanation of why this topic matters"),
                            "objectives" to Schema.array(Schema.string(), description = "2-3 concrete learning objectives"),
                            "prerequisiteTitles" to Schema.array(Schema.string(), description = "Exact titles of earlier prerequisite topics, or empty if foundational"),
                            "estimatedMinutes" to Schema.integer("Estimated study time in minutes (15..90)"),
                            "initialMasteryState" to Schema.enumeration(
                                listOf("NOT_STARTED", "LEARNING", "PROVISIONAL_MASTERY"),
                                description = "Initial state calibrated from diagnostic if provided"
                            )
                        )
                    ),
                    description = "8 to 10 dependency-ordered topics across 3 progressive chapters"
                )
            )
        )
    }

    private val lessonSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(),
                "objectives" to Schema.array(Schema.string()),
                "prerequisites" to Schema.array(Schema.string()),
                "introduction" to Schema.string("Motivating opening framing the problem"),
                "firstPrinciples" to Schema.string("Deep clear first-principles explanation tailored to the requested teaching mode"),
                "stepByStepExample" to Schema.string("Concrete worked example or practice breakdown step by step"),
                "realWorldApplication" to Schema.string("How practitioners or exams apply this concept"),
                "commonMistakes" to Schema.array(Schema.string(), description = "2-3 common misconceptions and traps to avoid"),
                "summary" to Schema.string("Crisp key takeaways for quick recall"),
                "curatedVideos" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "title" to Schema.string("Educational video title"),
                            "channelOrSource" to Schema.string("Trusted educator, official docs channel, or verified tutorial source"),
                            "searchQuery" to Schema.string("Clean search query (video topic + channel/educator name) for reliable lookup"),
                            "watchForNote" to Schema.string("1-2 sentences describing what key insight or technique to watch for")
                        )
                    ),
                    description = "1 to 2 recommended high-quality educational videos with watch notes"
                )
            )
        )
    }

    private val remedialVideosSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "videos" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "title" to Schema.string("Targeted remedial video title"),
                            "channelOrSource" to Schema.string("Reliable educator or official channel"),
                            "searchQuery" to Schema.string("Clean search query targeting the exact sticking point and educator"),
                            "watchForNote" to Schema.string("How this alternative explanation clears up the sticking point")
                        )
                    ),
                    description = "1 to 2 targeted remedial videos from trusted sources"
                )
            )
        )
    }

    private val milestoneRewardSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string("Inspiring milestone reward title"),
                "introByCharacter" to Schema.string("2-sentence celebratory kickoff spoken in character by the coaching squad"),
                "sections" to Schema.array(
                    items = Schema.string(),
                    description = "3 to 4 structured, actionable reward sections tailored to the requested reward type"
                ),
                "bonusChallenge" to Schema.string("1 crisp stretch challenge or boss verification step")
            )
        )
    }

    private val assessmentSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "questions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "format" to Schema.enumeration(listOf("MULTIPLE_CHOICE", "TRUE_FALSE", "SHORT_ANSWER")),
                            "prompt" to Schema.string("Clear conceptual, diagnostic, or scenario-based question"),
                            "options" to Schema.array(Schema.string(), description = "4 options for MULTIPLE_CHOICE, [True, False] for TRUE_FALSE, or empty list for SHORT_ANSWER"),
                            "correctAnswer" to Schema.string("Exact correct option text or concise expected answer"),
                            "hint" to Schema.string("Socratic hint that guides without giving away the answer"),
                            "explanation" to Schema.string("Clear explanation of why the answer is right and common traps"),
                            "topicTag" to Schema.string("Exact concept or skill name")
                        )
                    )
                )
            )
        )
    }

    private val evaluationSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "evaluations" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "questionIndex" to Schema.integer(),
                            "correct" to Schema.boolean(),
                            "feedback" to Schema.string("Specific diagnostic feedback explaining the learner's reasoning")
                        )
                    )
                ),
                "misconceptions" to Schema.array(Schema.string(), description = "0-4 concise conceptual gaps or error patterns detected"),
                "feedbackSummary" to Schema.string("Actionable 2-sentence summary of strengths and what to revise next")
            )
        )
    }

    private val mockExamSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "examTitle" to Schema.string(),
                "durationMinutes" to Schema.integer("Recommended mock duration in minutes (10..60)"),
                "instructions" to Schema.string("Clear instructions noting this is AI-generated practice aligned to the syllabus"),
                "questions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "format" to Schema.enumeration(listOf("MULTIPLE_CHOICE", "TRUE_FALSE", "SHORT_ANSWER")),
                            "prompt" to Schema.string(),
                            "options" to Schema.array(Schema.string(), description = "4 options for MULTIPLE_CHOICE, [True, False] for TRUE_FALSE, or empty [] for SHORT_ANSWER numerical/descriptive items"),
                            "correctAnswer" to Schema.string("Exact choice, numerical value with steps, or concise model rubric answer"),
                            "hint" to Schema.string(),
                            "explanation" to Schema.string(),
                            "topicTag" to Schema.string("Exact syllabus topic title from the provided list")
                        )
                    )
                )
            )
        )
    }

    private val practiceRoutineSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string("Actionable name for the practice routine"),
                "cadence" to Schema.string("Recommended frequency and length, e.g. 'Daily • 20 min'"),
                "durationMinutes" to Schema.integer("Estimated session duration in minutes (10..60)"),
                "drillSteps" to Schema.array(
                    items = Schema.string(),
                    description = "3 to 4 concrete, measurable step-by-step practice drills"
                ),
                "targetOutcome" to Schema.string("Clear observable skill improvement after this routine")
            )
        )
    }

    private val remediationSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "weakAreas" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "areaName" to Schema.string("Exact weak concept or skill area name"),
                            "errorPattern" to Schema.string("Specific recurring error pattern or root misconception"),
                            "actionSteps" to Schema.array(
                                Schema.string(),
                                description = "2 to 3 concrete, actionable study or practice steps to fix this weak area"
                            )
                        )
                    )
                )
            )
        )
    }

    private fun isTransientAiFailure(e: Throwable): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun buildJsonModel(
        modelName: String,
        thinkingLevel: ThinkingLevel,
        schema: Schema,
        maxTokens: Int = 8192
    ): GenerativeModel {
        return Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig {
                    this.thinkingLevel = thinkingLevel
                }
            }
        )
    }

    private suspend fun collectStreamedText(
        model: GenerativeModel,
        prompt: String,
        timeoutMs: Long
    ): String {
        val sb = StringBuilder()
        withTimeout(timeoutMs) {
            model.generateContentStream(prompt).collect { chunk ->
                val part = chunk.text.orEmpty()
                if (part.isNotEmpty()) sb.append(part)
            }
        }
        return sb.toString().ifBlank { error("Empty streamed response from Gemini model.") }
    }

    private fun schemaHintFor(schema: Schema): String = when {
        schema === diagnosticSchema -> """{"questions":[{"question":"string","options":["A","B","C","D"],"correctOptionIndex":0,"conceptTag":"string"}]}"""
        schema === roadmapSchema -> """{"journeyTitle":"string","goalSummary":"string","topics":[{"chapterIndex":0,"chapterTitle":"string","title":"string","summary":"string","objectives":["string"],"prerequisiteTitles":["string"],"estimatedMinutes":30,"initialMasteryState":"NOT_STARTED|LEARNING|PROVISIONAL_MASTERY"}]}"""
        schema === lessonSchema -> """{"title":"string","objectives":["string"],"prerequisites":["string"],"introduction":"string","firstPrinciples":"string","stepByStepExample":"string","realWorldApplication":"string","commonMistakes":["string"],"summary":"string","curatedVideos":[{"title":"string","channelOrSource":"string","searchQuery":"string","watchForNote":"string"}]}"""
        schema === remedialVideosSchema -> """{"videos":[{"title":"string","channelOrSource":"string","searchQuery":"string","watchForNote":"string"}]}"""
        schema === milestoneRewardSchema -> """{"title":"string","introByCharacter":"string","sections":["string"],"bonusChallenge":"string"}"""
        schema === assessmentSchema -> """{"questions":[{"format":"MULTIPLE_CHOICE|TRUE_FALSE|SHORT_ANSWER","prompt":"string","options":["string"],"correctAnswer":"string","hint":"string","explanation":"string","topicTag":"string"}]}"""
        schema === evaluationSchema -> """{"evaluations":[{"questionIndex":0,"correct":true,"feedback":"string"}],"misconceptions":["string"],"feedbackSummary":"string"}"""
        schema === mockExamSchema -> """{"examTitle":"string","durationMinutes":15,"instructions":"string","questions":[{"format":"MULTIPLE_CHOICE|TRUE_FALSE|SHORT_ANSWER","prompt":"string","options":["string"],"correctAnswer":"string","hint":"string","explanation":"string","topicTag":"string"}]}"""
        schema === practiceRoutineSchema -> """{"title":"string","cadence":"string","durationMinutes":20,"drillSteps":["string"],"targetOutcome":"string"}"""
        schema === remediationSchema -> """{"weakAreas":[{"areaName":"string","errorPattern":"string","actionSteps":["string"]}]}"""
        else -> "{}"
    }

    private suspend fun generateGeminiStructuredJson(
        schema: Schema,
        prompt: String,
        maxTokens: Int
    ): String {
        val primary = buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, schema, maxTokens)
        try {
            return collectStreamedText(primary, prompt, PRIMARY_TIMEOUT_MS)
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                Log.e(
                    TAG,
                    "Primary model failed without fallback (${e::class.simpleName}): ${e.message} | cause=${e.cause}",
                    e
                )
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back to $FALLBACK_MODEL", e)
        }
        val fallback = buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, schema, maxTokens)
        return collectStreamedText(fallback, prompt, FALLBACK_TIMEOUT_MS)
    }

    private suspend fun generateStructuredJsonWithFailover(
        schema: Schema,
        prompt: String,
        maxTokens: Int = 8192,
        taskName: String = "generate"
    ): String {
        val config = AiProviderConfigStore.currentConfig
        val hint = schemaHintFor(schema)
        return when (config.providerType) {
            AiProviderType.GEMINI_FIREBASE -> {
                generateGeminiStructuredJson(schema, prompt, maxTokens)
            }
            AiProviderType.OPENAI -> {
                try {
                    AiProviderFactory.generateJsonViaOpenAi(
                        apiKey = config.openAiApiKey,
                        model = config.openAiModel,
                        prompt = prompt,
                        schemaHint = hint,
                        maxTokens = maxTokens
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (config.fallbackToGeminiOnError) {
                        Log.w(TAG, "OpenAI failed for $taskName; falling back to Gemini", e)
                        generateGeminiStructuredJson(schema, prompt, maxTokens)
                    } else {
                        throw e
                    }
                }
            }
            AiProviderType.FASTAPI_BACKEND -> {
                try {
                    AiProviderFactory.generateJsonViaFastApi(
                        rawBaseUrl = config.fastApiBaseUrl,
                        taskName = taskName,
                        prompt = prompt,
                        schemaHint = hint
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (config.fallbackToGeminiOnError) {
                        Log.w(TAG, "FastAPI failed for $taskName; falling back to Gemini", e)
                        generateGeminiStructuredJson(schema, prompt, maxTokens)
                    } else {
                        throw e
                    }
                }
            }
        }
    }

    suspend fun generateDiagnosticQuiz(
        subjectOrExam: String,
        mode: JourneyMode,
        level: String
    ): List<DiagnosticQuestion> {
        val prompt = """
            You are Master AI's diagnostic engine.
            Generate exactly 4 diagnostic multiple-choice questions for "$subjectOrExam" (${mode.label}, stated learner level: "$level").
            Cover foundational prerequisites up to intermediate application so we can detect missing foundations and existing strengths.
            Do not invent official past-paper claims; create original diagnostic items.
        """.trimIndent()
        val raw = generateStructuredJsonWithFailover(diagnosticSchema, prompt, taskName = "diagnostic")
        val json = JSONObject(raw)
        val arr = json.getJSONArray("questions")
        return (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val optsArr = obj.getJSONArray("options")
            val opts = (0 until optsArr.length()).map { optsArr.getString(it) }
            DiagnosticQuestion(
                id = i,
                question = obj.getString("question"),
                options = opts,
                correctOptionIndex = obj.optInt("correctOptionIndex", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0)),
                conceptTag = obj.optString("conceptTag", "Core Concept")
            )
        }
    }

    suspend fun generateRoadmap(
        subjectOrExam: String,
        mode: JourneyMode,
        level: String,
        goal: String,
        examDate: String,
        targetScore: String,
        dailyHours: Double,
        diagnosticSummary: String,
        syllabusText: String = ""
    ): GeneratedRoadmap {
        val examContext = if (mode == JourneyMode.EXAM) {
            "Exam target: $subjectOrExam | Exam date: $examDate | Target score/rank: $targetScore | Daily hours: $dailyHours. " +
                "Map the realistic core syllabus into structured chapters and topics. Never claim unofficial/invented exam dates or official papers."
        } else {
            "Subject/skill mastery: $subjectOrExam | Daily hours: $dailyHours."
        }
        val cleanSyllabus = syllabusText.trim().take(2400)
        val syllabusBlock = if (cleanSyllabus.isNotEmpty()) {
            """
            Exam Syllabus / Blueprint Provided by Learner (ANALYZE THIS CAREFULLY):
            ---
            $cleanSyllabus
            ---
            Syllabus Analyzer Instructions:
            - Extract all major units, high-weightage topics, and prerequisite dependencies from the syllabus above.
            - Sequence foundational chapters before applied, numerical, and descriptive mastery topics.
            """.trimIndent()
        } else {
            "Syllabus Blueprint: None pasted; infer the authentic core curriculum for $subjectOrExam."
        }
        val prompt = """
            You are Master AI's Subject Breakdown & Syllabus Analyzer Engine.
            Create a dependency-ordered learning roadmap for:
            $examContext
            Learner level: $level
            Learner goal: $goal
            Diagnostic evidence: ${diagnosticSummary.ifBlank { "No diagnostic taken; calibrate cleanly from stated level." }}
            $syllabusBlock

            Rules:
            - Produce 8 to 10 concrete milestones/topics grouped into 3 progressive chapters:
              - Chapter 0: Beginner Milestones & Foundations
              - Chapter 1: Intermediate Practice & Technique
              - Chapter 2: Advanced Craft & Real-World Mastery
            - Include actionable deliberate-practice objectives (drills, numerical problems, descriptive exercises, or projects).
            - Ensure prerequisiteTitles strictly reference earlier topics in the roadmap when dependencies exist.
            - If diagnostic evidence shows mastery of an early concept, mark it PROVISIONAL_MASTERY; if gaps exist, mark NOT_STARTED or LEARNING.
        """.trimIndent()
        val raw = generateStructuredJsonWithFailover(roadmapSchema, prompt, taskName = "roadmap")
        val json = JSONObject(raw)
        val topicsArr = json.getJSONArray("topics")
        val topics = (0 until topicsArr.length()).map { idx ->
            val obj = topicsArr.getJSONObject(idx)
            val objArr = obj.optJSONArray("objectives") ?: JSONArray()
            val preArr = obj.optJSONArray("prerequisiteTitles") ?: JSONArray()
            GeneratedTopicSpec(
                chapterIndex = obj.optInt("chapterIndex", idx / 3),
                chapterTitle = obj.optString("chapterTitle", "Chapter ${idx / 3 + 1}"),
                title = obj.getString("title"),
                summary = obj.optString("summary", ""),
                objectives = (0 until objArr.length()).map { objArr.getString(it) },
                prerequisiteTitles = (0 until preArr.length()).map { preArr.getString(it) },
                estimatedMinutes = obj.optInt("estimatedMinutes", 30),
                initialMasteryState = MasteryState.fromRaw(obj.optString("initialMasteryState"))
            )
        }
        return GeneratedRoadmap(
            journeyTitle = json.optString("journeyTitle", subjectOrExam),
            goalSummary = json.optString("goalSummary", goal),
            topics = topics
        )
    }

    suspend fun generateAdaptiveLesson(
        journey: LearningJourney,
        topic: RoadmapTopic,
        teachingMode: TeachingMode,
        learnerLevel: String
    ): Pair<LessonContent, String> {
        val prompt = """
            You are Sage Sol (Encouraging Mentor) in Master AI's Adaptive Coaching Squad operating in ${teachingMode.label} (${teachingMode.description}).
            Cover both academic subjects and non-academic activities with practical mastery clarity.
            Subject/Activity: ${journey.subjectOrExam} (${journey.modeEnum.label})
            Concept/Milestone: ${topic.title}
            Topic summary: ${topic.summary}
            Objectives: ${topic.objectives.joinToString("; ")}
            Prerequisites: ${topic.prerequisiteTitles.joinToString(", ").ifBlank { "None" }}
            Learner level: $learnerLevel
            Recent misconception to address if any: ${topic.lastMisconception.ifBlank { "None recorded" }}

            Requirements:
            - Explain one concept clearly and practically with concrete worked examples and zero fluff so the learner is ready for their progressive per-concept quiz immediately afterward.
            - Recommend 1 to 2 high-quality educational videos from reliable educators, official documentation channels, or verified tutorials (e.g., 3Blue1Brown, Khan Academy, MIT OCW, Grant Sanderson, Daniel Naroditsky, Proko, official docs) with a brief "watchForNote" explaining what to watch for.
            - Provide clean searchQuery strings rather than guessed watch URLs.
        """.trimIndent()
        val jsonText = generateStructuredJsonWithFailover(lessonSchema, prompt, taskName = "lesson")
        return parseLessonJson(jsonText, topic.title) to jsonText
    }

    fun parseLessonJson(jsonText: String, fallbackTitle: String = ""): LessonContent {
        val json = JSONObject(jsonText)
        val objArr = json.optJSONArray("objectives") ?: JSONArray()
        val preArr = json.optJSONArray("prerequisites") ?: JSONArray()
        val misArr = json.optJSONArray("commonMistakes") ?: JSONArray()
        val vidArr = json.optJSONArray("curatedVideos") ?: JSONArray()
        val curatedVideos = (0 until vidArr.length()).mapNotNull { i ->
            val v = vidArr.optJSONObject(i) ?: return@mapNotNull null
            val title = v.optString("title").trim()
            val channel = v.optString("channelOrSource", "Verified Educator").trim()
            val query = v.optString("searchQuery").ifBlank { v.optString("searchQueryOrUrl") }.trim()
            val watchNote = v.optString("watchForNote").trim()
            if (title.isEmpty()) return@mapNotNull null
            CuratedVideoResource(
                title = title,
                channelOrSource = channel.ifBlank { "Educational Channel" },
                searchQueryOrUrl = query.ifBlank { "$title $channel" },
                watchForNote = watchNote,
                isRemedial = false
            )
        }
        return LessonContent(
            title = json.optString("title", fallbackTitle),
            objectives = (0 until objArr.length()).map { objArr.getString(it) },
            prerequisites = (0 until preArr.length()).map { preArr.getString(it) },
            introduction = json.optString("introduction", ""),
            firstPrinciples = json.optString("firstPrinciples", ""),
            stepByStepExample = json.optString("stepByStepExample", ""),
            realWorldApplication = json.optString("realWorldApplication", ""),
            commonMistakes = (0 until misArr.length()).map { misArr.getString(it) },
            summary = json.optString("summary", ""),
            curatedVideos = curatedVideos
        )
    }

    fun streamTutorReply(
        journey: LearningJourney,
        topic: RoadmapTopic?,
        teachingMode: TeachingMode,
        history: List<TutorMessage>,
        userMessage: String,
        roadmapTopics: List<RoadmapTopic> = emptyList(),
        isRoadmapWideScope: Boolean = false
    ): Flow<String> = flow {
        val orderedRoadmap = roadmapTopics.sortedBy { it.orderIndex }
        val completedCount = orderedRoadmap.count {
            it.masteryEnum == MasteryState.MASTERED || it.masteryEnum == MasteryState.PROVISIONAL_MASTERY
        }
        val completedAttempts = orderedRoadmap.count {
            it.masteryEnum == MasteryState.MASTERED ||
                it.masteryEnum == MasteryState.PROVISIONAL_MASTERY ||
                it.masteryEnum == MasteryState.PRACTISING ||
                it.attemptsCount > 0L
        }
        val nextProgressiveCount = when (completedAttempts) {
            0 -> 5
            1 -> 7
            2 -> 10
            3 -> 12
            else -> (12 + (completedAttempts - 3)).coerceAtMost(15)
        }

        val roadmapDigest = if (orderedRoadmap.isNotEmpty()) {
            orderedRoadmap.mapIndexed { idx, item ->
                val prereqNote = if (item.prerequisiteTitles.isNotEmpty()) {
                    " | Prereqs: ${item.prerequisiteTitles.joinToString(", ")}"
                } else ""
                val gapNote = if (item.lastMisconception.isNotBlank()) {
                    " | Flagged gap: ${item.lastMisconception}"
                } else ""
                val activeMarker = if (topic != null && item.id == topic.id) " [ACTIVE]" else ""
                "Step ${idx + 1} (Ch.${item.chapterIndex + 1}: ${item.chapterTitle}): ${item.title}$activeMarker — " +
                    "Status: ${item.masteryEnum.label} (~${item.estimatedMinutes}m)$prereqNote$gapNote"
            }.joinToString("\n")
        } else {
            "No individual steps provided yet."
        }

        val scopeInstruction = if (isRoadmapWideScope || topic == null) {
            "Conversation Scope: FULL ROADMAP ADAPTIVE COACH. Help navigate the learning path, run mixed tests across covered concepts when requested, unlock the 25-question Final Assessment once all concepts are completed, and advise on weak spots."
        } else {
            "Conversation Scope: CONCEPT FOCUS on \"${topic.title}\" (${topic.masteryEnum.label}). Summary: ${topic.summary}. Objectives: ${topic.objectives.joinToString("; ").ifBlank { "General mastery" }}."
        }

        val systemText = """
            You are Master AI's 4-Character Interactive Coaching Squad covering academic subjects and non-academic skills:
            - Sage Sol (Encouraging Mentor): teaches one concept clearly with practical examples and 1–2 curated videos + what to watch for.
            - Pip Spark (Playful Quiz Master): runs progressive quizzes (5 → 7 → 10 → 12+), mixed tests, and the 25-question Final Assessment with zero spoilers.
            - Nova Lens (Detail-Oriented Analyst): delivers post-quiz Weak Areas, How to Improve drills + remedial videos, and side-by-side historical comparisons.
            - Kael Shield (Focus Warden): enforces distraction-free study blocks, guards focus lock integrity, and protects consecutive daily streaks & 7–8 day milestone rewards.

            Active Teaching Mode: ${teachingMode.label} — ${teachingMode.description}.
            Subject / Activity: ${journey.title} (${journey.subjectOrExam}, ${journey.modeEnum.label}, level: ${journey.currentLevel}).
            Overall Progress: $completedCount/${orderedRoadmap.size.coerceAtLeast(journey.totalTopics.toInt())} concepts completed | Mastery: ${journey.masteryPercent}% | Readiness: ${journey.readinessScore}%.
            ${if (journey.goalSummary.isNotBlank()) "Goal: ${journey.goalSummary}" else ""}
            $scopeInstruction

            Current Step-by-Step Roadmap:
            $roadmapDigest

            Coaching Rules:
            1. Speak warmly in character (prefix lines naturally with [Sage Sol], [Pip Spark], [Nova Lens], or [Kael Shield] when coaching).
            2. Per-Concept Progressive Quizzes: Start with 5 questions on Concept #1, then 7 → 10 → 12+ (next count: $nextProgressiveCount questions).
            3. Final Mastery Test: Unlock the 25-question Final Assessment once all concepts are complete.
            4. On-Demand Combined Tests & No Spoilers (CRITICAL): Present fresh questions cleanly and WAIT for the learner's attempts — never reveal answers in the same message.
            5. Curated & Remedial Videos: Whenever the learner struggles, recommend 1–2 specific trusted educational video topics + what to watch for from a different angle.
            6. Match the active teaching mode strictly and keep formatting crisp for mobile reading.
        """.trimIndent()

        val providerConfig = AiProviderConfigStore.currentConfig
        val historyPairs = history.takeLast(12).map { msg ->
            (if (msg.isFromUser) "USER" else "MODEL") to msg.content
        }

        if (providerConfig.providerType == AiProviderType.OPENAI) {
            var emittedAny = false
            try {
                AiProviderFactory.streamChatViaOpenAi(
                    apiKey = providerConfig.openAiApiKey,
                    model = providerConfig.openAiModel,
                    systemPrompt = systemText,
                    history = historyPairs,
                    userMessage = userMessage
                ).collect { partial ->
                    emittedAny = true
                    emit(partial)
                }
                return@flow
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!emittedAny && providerConfig.fallbackToGeminiOnError) {
                    Log.w(TAG, "OpenAI chat stream failed; falling back to Gemini", e)
                } else {
                    throw e
                }
            }
        } else if (providerConfig.providerType == AiProviderType.FASTAPI_BACKEND) {
            var emittedAny = false
            try {
                AiProviderFactory.streamChatViaFastApi(
                    rawBaseUrl = providerConfig.fastApiBaseUrl,
                    systemPrompt = systemText,
                    history = historyPairs,
                    userMessage = userMessage
                ).collect { partial ->
                    emittedAny = true
                    emit(partial)
                }
                return@flow
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!emittedAny && providerConfig.fallbackToGeminiOnError) {
                    Log.w(TAG, "FastAPI chat stream failed; falling back to Gemini", e)
                } else {
                    throw e
                }
            }
        }

        val recentHistory = history.takeLast(12).map { msg ->
            content(role = if (msg.isFromUser) "user" else "model") {
                text(msg.content)
            }
        }

        val streamModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = content { text(systemText) }
        )
        val chat = streamModel.startChat(history = recentHistory)
        val accumulated = StringBuilder()
        var succeeded = false
        var failoverNeeded = false

        try {
            withTimeout(CHAT_PRIMARY_TIMEOUT_MS) {
                chat.sendMessageStream(userMessage).collect { chunk ->
                    val part = chunk.text.orEmpty()
                    if (part.isNotEmpty()) {
                        accumulated.append(part)
                        emit(accumulated.toString())
                    }
                }
            }
            if (accumulated.isNotBlank()) {
                succeeded = true
            } else {
                failoverNeeded = true
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (accumulated.isBlank()) failoverNeeded = true
            else throw IllegalStateException("AI response timed out after 30 seconds. Please try again.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (accumulated.isBlank() && isTransientAiFailure(e)) {
                Log.w(TAG, "Chat primary hit transient failure; falling back to $FALLBACK_MODEL", e)
                failoverNeeded = true
            } else {
                Log.e(TAG, "Chat streaming failed (${e::class.simpleName}): ${e.message} | cause=${e.cause}", e)
                throw e
            }
        }

        if (!succeeded && failoverNeeded) {
            try {
                val fallbackModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                    modelName = FALLBACK_MODEL,
                    generationConfig = generationConfig {
                        thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
                    },
                    systemInstruction = content { text(systemText) }
                )
                val fallbackChat = fallbackModel.startChat(history = recentHistory)
                val fallbackAcc = StringBuilder()
                withTimeout(CHAT_FALLBACK_TIMEOUT_MS) {
                    fallbackChat.sendMessageStream(userMessage).collect { chunk ->
                        val part = chunk.text.orEmpty()
                        if (part.isNotEmpty()) {
                            fallbackAcc.append(part)
                            emit(fallbackAcc.toString())
                        }
                    }
                }
                if (fallbackAcc.isBlank()) error("AI Coach returned an empty response.")
            } catch (e: TimeoutCancellationException) {
                throw IllegalStateException("AI response timed out. Please try again.", e)
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    suspend fun generateTopicAssessment(
        journey: LearningJourney,
        topic: RoadmapTopic,
        assessmentType: AssessmentType,
        questionCountOverride: Int? = null
    ): List<PracticeQuestion> {
        val count = (questionCountOverride ?: if (assessmentType == AssessmentType.RETENTION_CHECK) 4 else 5)
            .coerceIn(3, 15)
        val prompt = """
            You are Master AI's Adaptive Assessment Coach covering both academic subjects and non-academic activities.
            Generate exactly $count progressive practice questions for the concept "${topic.title}" in "${journey.subjectOrExam}" (${journey.modeEnum.label}, learner level: ${journey.currentLevel}).
            Assessment type: ${assessmentType.label}.
            Concept summary: ${topic.summary}.
            Learning objectives: ${topic.objectives.joinToString("; ")}.
            Known misconception / weak area to probe if any: ${topic.lastMisconception.ifBlank { "None" }}.
            Requirements:
            - Return exactly $count questions.
            - Mix MULTIPLE_CHOICE, TRUE_FALSE, and 1 to 2 SHORT_ANSWER questions so real reasoning or practical application is verified.
            - For each question, set topicTag to "${topic.title}" (or a tight sub-concept tag prefixed with "${topic.title}: ").
            - Never reveal the answer inside the prompt or hint.
            - Provide clear, educational explanations for post-attempt grading.
        """.trimIndent()
        val raw = generateStructuredJsonWithFailover(assessmentSchema, prompt, taskName = "assessment")
        return parseQuestionsJson(raw, defaultTag = topic.title).take(count)
    }

    suspend fun generateMixedConceptsTest(
        journey: LearningJourney,
        selectedTopics: List<RoadmapTopic>,
        questionCount: Int = 10
    ): List<PracticeQuestion> {
        val safeTopics = selectedTopics.take(10)
        val safeCount = questionCount.coerceIn(5, 15)
        val topicDigest = safeTopics.joinToString("\n") { t ->
            "- ${t.title} (${t.masteryEnum.label}): ${t.summary.take(120)}${
                if (t.lastMisconception.isNotBlank()) " [Flagged gap: ${t.lastMisconception}]" else ""
            }"
        }
        val prompt = """
            You are Master AI's Adaptive Assessment Coach.
            Generate an On-Demand Mixed Combined Test of exactly $safeCount questions for "${journey.subjectOrExam.ifBlank { journey.title }}" (${journey.modeEnum.label}, level: ${journey.currentLevel}).
            Distribute questions evenly across ALL of these covered concepts/activities:
            $topicDigest

            Requirements:
            - Return exactly $safeCount questions.
            - Mix MULTIPLE_CHOICE, TRUE_FALSE, and at least 2 SHORT_ANSWER practical/conceptual prompts.
            - Set each question's topicTag to the EXACT concept title from the list above so per-concept accuracy can be compared against past quizzes.
            - Never spoil answers inside prompts or hints.
            - Include thorough post-attempt explanations.
        """.trimIndent()
        val raw = generateStructuredJsonWithFailover(assessmentSchema, prompt, taskName = "mixed_test")
        return parseQuestionsJson(raw, defaultTag = safeTopics.firstOrNull()?.title ?: "General")
            .take(safeCount)
    }

    suspend fun generateFinalComprehensiveAssessment(
        journey: LearningJourney,
        allTopics: List<RoadmapTopic>,
        totalQuestions: Int = 25
    ): List<PracticeQuestion> = coroutineScope {
        val safeTotal = totalQuestions.coerceIn(15, 25)
        val topics = allTopics.sortedBy { it.orderIndex }
        val batchSizes = when {
            safeTotal == 25 -> listOf(9, 8, 8)
            else -> {
                val third = safeTotal / 3
                val rem = safeTotal - (third * 3)
                listOf(third + if (rem > 0) 1 else 0, third + if (rem > 1) 1 else 0, third)
            }
        }
        val chunks = if (topics.size >= 3) {
            val step = (topics.size + 2) / 3
            listOf(
                topics.subList(0, step.coerceAtMost(topics.size)),
                topics.subList(step.coerceAtMost(topics.size), (step * 2).coerceAtMost(topics.size)).ifEmpty { topics },
                topics.subList((step * 2).coerceAtMost(topics.size), topics.size).ifEmpty { topics }
            )
        } else {
            listOf(topics, topics, topics)
        }

        val deferredBatches = batchSizes.mapIndexed { batchIdx, count ->
            async {
                val focusTopics = chunks[batchIdx]
                val focusDigest = focusTopics.joinToString("\n") { t ->
                    "- ${t.title}: ${t.summary.take(100)}${
                        if (t.lastMisconception.isNotBlank()) " [Prior weak spot: ${t.lastMisconception}]" else ""
                    }"
                }
                val batchLabel = when (batchIdx) {
                    0 -> "Part 1/3 (Foundations & Core Concepts)"
                    1 -> "Part 2/3 (Applied Practice & Technique)"
                    else -> "Part 3/3 (Synthesis, Edge Cases & Mastery)"
                }
                val prompt = """
                    You are Master AI's Adaptive Assessment Coach generating $batchLabel of a 25-question Comprehensive Final Assessment for "${journey.subjectOrExam.ifBlank { journey.title }}" (${journey.modeEnum.label}, level: ${journey.currentLevel}).
                    Generate exactly $count original, non-overlapping questions covering these roadmap concepts:
                    $focusDigest

                    Requirements:
                    - Return exactly $count questions.
                    - Mix MULTIPLE_CHOICE (~70%), TRUE_FALSE (~15%), and SHORT_ANSWER (~15%) across synthesis and scenario mastery.
                    - Set topicTag to the EXACT matching concept title from the list above.
                    - Never leak answers inside prompts or hints.
                    - Provide crisp post-attempt explanations.
                """.trimIndent()
                val raw = generateStructuredJsonWithFailover(assessmentSchema, prompt, taskName = "final_assessment")
                parseQuestionsJson(raw, defaultTag = focusTopics.firstOrNull()?.title ?: journey.title).take(count)
            }
        }

        val combined = deferredBatches.awaitAll().flatten()
        combined.take(safeTotal).mapIndexed { idx, q -> q.copy(index = idx) }
    }

    private fun parseQuestionsJson(raw: String, defaultTag: String): List<PracticeQuestion> {
        val json = JSONObject(raw)
        val arr = json.getJSONArray("questions")
        return (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val optsArr = obj.optJSONArray("options") ?: JSONArray()
            val fmt = when (obj.optString("format")) {
                "TRUE_FALSE" -> QuestionFormat.TRUE_FALSE
                "SHORT_ANSWER" -> QuestionFormat.SHORT_ANSWER
                else -> QuestionFormat.MULTIPLE_CHOICE
            }
            val opts = (0 until optsArr.length()).map { optsArr.getString(it) }
            PracticeQuestion(
                index = i,
                format = fmt,
                prompt = obj.getString("prompt"),
                options = if (fmt == QuestionFormat.TRUE_FALSE && opts.isEmpty()) listOf("True", "False") else opts,
                correctAnswer = obj.getString("correctAnswer"),
                hint = obj.optString("hint", "Break the problem down from first principles."),
                explanation = obj.optString("explanation", ""),
                topicTag = obj.optString("topicTag", defaultTag).ifBlank { defaultTag }
            )
        }
    }

    suspend fun evaluateAssessment(
        journey: LearningJourney,
        topic: RoadmapTopic,
        questions: List<PracticeQuestion>,
        answers: Map<Int, String>
    ): EvaluatedQuizResult = evaluateAssessment(
        journey = journey,
        assessmentTitle = topic.title,
        questions = questions,
        answers = answers
    )

    suspend fun evaluateAssessment(
        journey: LearningJourney,
        assessmentTitle: String,
        questions: List<PracticeQuestion>,
        answers: Map<Int, String>
    ): EvaluatedQuizResult {
        val objectiveResults = mutableMapOf<Int, QuestionEvaluation>()
        val shortAnswers = mutableListOf<PracticeQuestion>()

        questions.forEach { q ->
            val userAns = answers[q.index].orEmpty().trim()
            if (q.format != QuestionFormat.SHORT_ANSWER) {
                val isMatch = userAns.equals(q.correctAnswer.trim(), ignoreCase = true)
                objectiveResults[q.index] = QuestionEvaluation(
                    questionIndex = q.index,
                    correct = isMatch,
                    userAnswer = userAns.ifBlank { "No answer" },
                    expectedAnswer = q.correctAnswer,
                    feedback = q.explanation
                )
            } else {
                shortAnswers += q
            }
        }

        val transcript = questions.joinToString("\n") { q ->
            val ans = answers[q.index].orEmpty().ifBlank { "(blank)" }
            "Q${q.index} [${q.format} | ${q.topicTag}]: ${q.prompt}\nExpected: ${q.correctAnswer}\nLearner answer: $ans"
        }

        val prompt = """
            Evaluate this learner's quiz/test "$assessmentTitle" for "${journey.subjectOrExam.ifBlank { journey.title }}".
            For objective questions, respect exact expected answers. For SHORT_ANSWER questions, grade conceptually based on understanding and practical accuracy.
            Provide concise, encouraging, educational feedback for each evaluated question, flag specific recurring misconceptions/error patterns if errors occurred, and write an actionable 2-sentence summary.
            Transcript:
            $transcript
        """.trimIndent()

        val raw = generateStructuredJsonWithFailover(evaluationSchema, prompt, taskName = "evaluate")
        val json = JSONObject(raw)
        val evalArr = json.optJSONArray("evaluations") ?: JSONArray()
        val aiEvals = (0 until evalArr.length()).associate { i ->
            val o = evalArr.getJSONObject(i)
            o.getInt("questionIndex") to (o.getBoolean("correct") to o.optString("feedback", ""))
        }

        val finalEvaluations = questions.map { q ->
            val pre = objectiveResults[q.index]
            val aiPair = aiEvals[q.index]
            if (pre != null) {
                pre.copy(feedback = aiPair?.second?.ifBlank { pre.feedback } ?: pre.feedback)
            } else {
                val isCorrect = aiPair?.first ?: false
                QuestionEvaluation(
                    questionIndex = q.index,
                    correct = isCorrect,
                    userAnswer = answers[q.index].orEmpty().ifBlank { "No answer" },
                    expectedAnswer = q.correctAnswer,
                    feedback = aiPair?.second?.ifBlank { q.explanation } ?: q.explanation
                )
            }
        }

        val correctCount = finalEvaluations.count { it.correct }
        val maxScore = questions.size.coerceAtLeast(1).toDouble()
        val accuracy = ((correctCount.toDouble() / maxScore) * 100.0).roundToInt().coerceIn(0, 100)
        val misArr = json.optJSONArray("misconceptions") ?: JSONArray()
        val misconceptions = (0 until misArr.length()).map { misArr.getString(it) }

        return EvaluatedQuizResult(
            score = correctCount.toDouble(),
            maxScore = maxScore,
            accuracyPercent = accuracy,
            evaluations = finalEvaluations,
            misconceptions = misconceptions,
            feedbackSummary = json.optString("feedbackSummary", "Completed assessment with $accuracy% accuracy.")
        )
    }

    suspend fun generateWeakAreaRemediationPlan(
        journey: LearningJourney,
        weakBreakdowns: List<ConceptPerformanceBreakdown>,
        recurringPatterns: List<String>,
        questions: List<PracticeQuestion>,
        evaluations: List<QuestionEvaluation>
    ): List<WeakAreaRemediation> {
        if (weakBreakdowns.isEmpty()) return emptyList()
        val missedSummary = evaluations.filter { !it.correct }.take(12).joinToString("\n") { ev ->
            val q = questions.firstOrNull { it.index == ev.questionIndex }
            "- [${q?.topicTag ?: "Concept"}] Q: ${q?.prompt?.take(90)} | Answered: ${ev.userAnswer} | Expected: ${ev.expectedAnswer}"
        }
        val areasText = weakBreakdowns.joinToString("\n") { cb ->
            "- ${cb.conceptName}: ${cb.accuracyPercent}% (${cb.correct}/${cb.total}), prior=${cb.priorAccuracyPercent ?: "none"}, trend=${cb.trend?.label ?: "New"}"
        }
        val prompt = """
            You are Master AI's Adaptive Learning Coach diagnosing post-quiz weak areas for "${journey.subjectOrExam.ifBlank { journey.title }}" (${journey.modeEnum.label}).
            Weak concepts flagged:
            $areasText

            Recurring error patterns detected across history:
            ${recurringPatterns.joinToString("\n").ifBlank { "First flagged occurrence" }}

            Missed items sample:
            $missedSummary

            For EACH flagged weak concept above, diagnose the underlying error pattern and give 2 to 3 concrete, practical study or deliberate-practice steps tailored specifically to this academic subject or hands-on/creative/strategic activity.
        """.trimIndent()
        return try {
            val raw = generateStructuredJsonWithFailover(remediationSchema, prompt, maxTokens = 4096, taskName = "remediation")
            val json = JSONObject(raw)
            val arr = json.optJSONArray("weakAreas") ?: JSONArray()
            val byName = weakBreakdowns.associateBy { it.conceptName.lowercase() }
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.getJSONObject(i)
                val area = obj.optString("areaName").trim()
                if (area.isEmpty()) return@mapNotNull null
                val matched = byName[area.lowercase()]
                    ?: weakBreakdowns.firstOrNull {
                        it.conceptName.contains(area, ignoreCase = true) ||
                            area.contains(it.conceptName, ignoreCase = true)
                    }
                val stepsArr = obj.optJSONArray("actionSteps") ?: JSONArray()
                val steps = (0 until stepsArr.length()).map { stepsArr.getString(it).trim() }.filter { it.isNotEmpty() }
                val trend = matched?.trend ?: WeakSpotTrend.NEW_GAP
                WeakAreaRemediation(
                    areaName = matched?.conceptName ?: area,
                    accuracyPercent = matched?.accuracyPercent ?: 0,
                    errorPattern = obj.optString("errorPattern", "Conceptual or execution gap"),
                    trendLabel = trend.label,
                    trend = trend,
                    actionSteps = steps
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun generateMockExam(
        journey: LearningJourney,
        topics: List<RoadmapTopic>,
        questionCount: Int = 8,
        targetDurationMinutes: Int = 15,
        focusWeakOnly: Boolean = false,
        includeDescriptiveAndNumerical: Boolean = false
    ): MockExamPaper {
        val safeCount = questionCount.coerceIn(5, 25)
        val safeDuration = targetDurationMinutes.coerceIn(5, 60)
        val prioritizedTopics = if (focusWeakOnly) {
            topics.filter {
                it.masteryEnum == MasteryState.NEEDS_REVISION ||
                    it.masteryEnum == MasteryState.LEARNING ||
                    it.masteryEnum == MasteryState.PRACTISING ||
                    it.masteryEnum == MasteryState.NOT_STARTED
            }.ifEmpty { topics }
        } else {
            topics
        }

        if (safeCount >= 20) {
            val rawQuestions = generateFinalComprehensiveAssessment(
                journey = journey,
                allTopics = prioritizedTopics.ifEmpty { topics },
                totalQuestions = safeCount
            )
            val finalQuestions = if (includeDescriptiveAndNumerical) {
                rawQuestions
            } else {
                rawQuestions.map { q ->
                    if (q.format == QuestionFormat.SHORT_ANSWER) {
                        q.copy(
                            format = QuestionFormat.MULTIPLE_CHOICE,
                            options = listOf(q.correctAnswer, "Partially accurate", "Inverse principle", "None of the above")
                        )
                    } else q
                }
            }
            return MockExamPaper(
                examTitle = "${journey.subjectOrExam.ifBlank { journey.title }} • 25-Question Final Assessment",
                durationMinutes = safeDuration,
                instructions = if (includeDescriptiveAndNumerical) {
                    "Comprehensive 25-question AI-generated assessment mixing objective, numerical problem-solving, and descriptive items."
                } else {
                    "Comprehensive 25-question AI-generated objective assessment covering your full learning path."
                },
                questions = finalQuestions
            )
        }

        val topicTitles = prioritizedTopics.take(12).joinToString(", ") { it.title }
        val formatRule = if (includeDescriptiveAndNumerical) {
            """
            Mix THREE question formats:
            - MULTIPLE_CHOICE (~50%, 4 clear choices)
            - TRUE_FALSE (~15%, options ["True", "False"])
            - SHORT_ANSWER (~35%, numerical problem-solving calculations or descriptive reasoning prompts; set options to [])
            """.trimIndent()
        } else {
            "Include MULTIPLE_CHOICE and TRUE_FALSE questions only so timing and negative marking are deterministic."
        }
        val prompt = """
            You are Master AI's Examination Preparation Engine.
            Create a $safeCount-question timed AI-generated practice mock exam for "${journey.subjectOrExam.ifBlank { journey.title }}" (${journey.modeEnum.label}).
            Target duration: $safeDuration minutes.
            Target level/score: ${journey.targetScoreLabel.ifBlank { journey.currentLevel }}.
            Negative marking ratio: ${journey.negativeMarkingRatio}.
            Map every question's topicTag to one of these syllabus topics: [$topicTitles].
            $formatRule
            Provide a concise explanation for every answer.
            Clearly state in instructions that these are AI-generated practice questions (not official past papers).
        """.trimIndent()
        val raw = generateStructuredJsonWithFailover(mockExamSchema, prompt, taskName = "mock_exam")
        val json = JSONObject(raw)
        val arr = json.getJSONArray("questions")
        val questions = (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val optsArr = obj.optJSONArray("options") ?: JSONArray()
            val fmt = when (obj.optString("format").uppercase()) {
                "TRUE_FALSE" -> QuestionFormat.TRUE_FALSE
                "SHORT_ANSWER" -> if (includeDescriptiveAndNumerical) QuestionFormat.SHORT_ANSWER else QuestionFormat.MULTIPLE_CHOICE
                else -> QuestionFormat.MULTIPLE_CHOICE
            }
            val opts = (0 until optsArr.length()).map { optsArr.getString(it) }
            PracticeQuestion(
                index = i,
                format = fmt,
                prompt = obj.getString("prompt"),
                options = when (fmt) {
                    QuestionFormat.TRUE_FALSE -> if (opts.isEmpty()) listOf("True", "False") else opts
                    QuestionFormat.SHORT_ANSWER -> emptyList()
                    QuestionFormat.MULTIPLE_CHOICE -> opts
                },
                correctAnswer = obj.getString("correctAnswer"),
                hint = obj.optString("hint", ""),
                explanation = obj.optString("explanation", ""),
                topicTag = obj.optString("topicTag", prioritizedTopics.firstOrNull()?.title ?: "General")
            )
        }
        return MockExamPaper(
            examTitle = json.optString("examTitle", "${journey.subjectOrExam.ifBlank { journey.title }} Practice Mock"),
            durationMinutes = safeDuration,
            instructions = json.optString("instructions", "AI-generated practice mock aligned to your syllabus."),
            questions = questions
        )
    }

    suspend fun generateSkillPracticeRoutine(
        journey: LearningJourney,
        focusTopic: RoadmapTopic?,
        stageLabel: String
    ): PracticeRoutineTemplate {
        val subject = journey.subjectOrExam.ifBlank { journey.title }
        val topicContext = if (focusTopic != null) {
            "Current Milestone: ${focusTopic.title} (${focusTopic.summary}). Objectives: ${focusTopic.objectives.joinToString("; ")}"
        } else {
            "Goal: ${journey.goalSummary}"
        }
        val prompt = """
            You are Master AI's Deliberate Practice Coach.
            Design a concrete, practical practice routine for "$subject" at the "$stageLabel" stage (learner level: ${journey.currentLevel}).
            $topicContext
            Provide 3 to 4 specific, timed or measurable drill steps that the learner can execute right away and check off.
        """.trimIndent()
        val raw = generateStructuredJsonWithFailover(practiceRoutineSchema, prompt, taskName = "practice_routine")
        val json = JSONObject(raw)
        val drillsArr = json.optJSONArray("drillSteps") ?: JSONArray()
        val drills = (0 until drillsArr.length())
            .map { drillsArr.getString(it).trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty {
                listOf(
                    "Spend 5 minutes warming up core mechanics for ${focusTopic?.title ?: subject}",
                    "Execute 10 minutes of focused slow deliberate practice on your weakest transition",
                    "Test performance for 5 minutes and log one concrete adjustment"
                )
            }
        val duration = json.optInt("durationMinutes", 20).coerceIn(10, 60)
        return PracticeRoutineTemplate(
            id = "ai_${System.currentTimeMillis()}",
            title = json.optString("title", "AI ${stageLabel} Practice Session").ifBlank { "AI Practice Session" },
            cadence = json.optString("cadence", "Session • $duration min"),
            focusStage = stageLabel,
            durationMinutes = duration,
            drillSteps = drills,
            targetOutcome = json.optString("targetOutcome", "Measurable improvement on ${focusTopic?.title ?: subject}")
        )
    }

    suspend fun generateRemedialVideos(
        journey: LearningJourney,
        topicTitle: String,
        weakConcepts: List<String>,
        errorPatterns: List<String>
    ): List<CuratedVideoResource> {
        val subject = journey.subjectOrExam.ifBlank { journey.title }
        val prompt = """
            You are Sage Sol & Nova Lens recommending targeted remedial educational videos for a learner struggling on "$topicTitle" inside "$subject" (${journey.modeEnum.label}, level: ${journey.currentLevel}).
            Sticking points: ${weakConcepts.joinToString(", ").ifBlank { topicTitle }}
            Error patterns observed: ${errorPatterns.joinToString("; ").ifBlank { "Needs an intuitive fresh angle" }}

            Recommend 1 to 2 reliable educational videos from trusted educators, official docs channels, or verified tutorials that explain this exact sticking point from a clearer, different angle.
            Include specific "watchForNote" instructions and clean "searchQuery" terms.
        """.trimIndent()
        return try {
            val raw = generateStructuredJsonWithFailover(remedialVideosSchema, prompt, maxTokens = 2048, taskName = "remedial_videos")
            val json = JSONObject(raw)
            val arr = json.optJSONArray("videos") ?: JSONArray()
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val title = obj.optString("title").trim()
                if (title.isEmpty()) return@mapNotNull null
                val channel = obj.optString("channelOrSource", "Trusted Educator").trim()
                val query = obj.optString("searchQuery").trim()
                CuratedVideoResource(
                    title = title,
                    channelOrSource = channel.ifBlank { "Trusted Educator" },
                    searchQueryOrUrl = query.ifBlank { "$title $channel" },
                    watchForNote = obj.optString("watchForNote").trim(),
                    isRemedial = true
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun generateMilestoneReward(
        rewardType: MilestoneRewardType,
        streakDay: Long,
        journey: LearningJourney?,
        weakAreas: List<String> = emptyList(),
        customAdvancedTopic: String = ""
    ): MilestoneRewardContent {
        val subject = journey?.subjectOrExam?.ifBlank { journey.title } ?: "General Mastery"
        val level = journey?.currentLevel ?: "Intermediate"
        val weakNote = weakAreas.take(4).joinToString(", ").ifBlank { "None flagged yet" }
        val customTarget = customAdvancedTopic.trim().ifBlank { "advanced edge cases & mastery in $subject" }

        val typeBrief = when (rewardType) {
            MilestoneRewardType.MINI_PROJECT ->
                "Design a concrete, real-world mini-project (with clear goal, materials/setup, 4–5 execution milestones, and self-review criteria) for $subject."
            MilestoneRewardType.BOSS_CHALLENGE ->
                "Design an elite 'Boss-Level' multi-stage mastery challenge combining core mechanics and edge-case traps in $subject (include stage objectives and victory criteria)."
            MilestoneRewardType.CHEAT_SHEET ->
                "Generate a dense, ultra-practical personalized cheat sheet for $subject covering core mental models, common pitfalls (especially: $weakNote), and quick decision heuristics."
            MilestoneRewardType.ADVANCED_DEEP_DIVE ->
                "Provide an advanced deep dive into \"$customTarget\" tailored for a $level learner of $subject, including intuition, nuances, and 1–2 follow-up practice exercises."
        }

        val prompt = """
            You are Master AI's 4-Character Coaching Squad celebrating a $streakDay-day learning streak!
            Reward Unlocked: ${rewardType.label}
            Subject / Skill: $subject (Level: $level)
            Recent weak spots to reinforce: $weakNote
            Task: $typeBrief

            Output 3 to 4 meaty, well-structured sections (with clear headings inside each section string) plus an exciting bonusChallenge.
        """.trimIndent()
        val raw = generateStructuredJsonWithFailover(milestoneRewardSchema, prompt, maxTokens = 4096, taskName = "milestone_reward")
        val json = JSONObject(raw)
        val secArr = json.optJSONArray("sections") ?: JSONArray()
        val sections = (0 until secArr.length())
            .map { secArr.getString(it).trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty {
                listOf("Milestone unlocked for Day $streakDay on $subject! Focus on deliberate practice and test your limits.")
            }
        return MilestoneRewardContent(
            type = rewardType,
            title = json.optString("title", "${rewardType.label} • Day $streakDay"),
            introByCharacter = json.optString(
                "introByCharacter",
                "Sage Sol, Pip Spark, Nova Lens, and Kael Shield salute your $streakDay-day streak! Here is your custom reward."
            ),
            sections = sections,
            bonusChallenge = json.optString("bonusChallenge", "Complete this reward inside a single Focus Block and log your progress."),
            streakDayUnlocked = streakDay
        )
    }
}
