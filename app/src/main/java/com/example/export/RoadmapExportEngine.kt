package com.example.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.domain.MasteryEngine
import com.example.model.GeneratedRoadmap
import com.example.model.LearningJourney
import com.example.model.LessonContent
import com.example.model.MasteryState
import com.example.model.RoadmapTopic
import com.example.model.TeachingMode
import com.example.model.TutorMessage
import com.example.viewmodel.LessonUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ExportFormat(
    val extension: String,
    val mimeType: String,
    val label: String,
    val shortLabel: String
) {
    PDF(
        extension = "pdf",
        mimeType = "application/pdf",
        label = "PDF Document (.pdf)",
        shortLabel = "PDF"
    ),
    MARKDOWN(
        extension = "md",
        mimeType = "text/markdown",
        label = "Markdown File (.md)",
        shortLabel = "Markdown"
    )
}

data class ExportOptions(
    val includeSteps: Boolean = true,
    val includeLessons: Boolean = true,
    val includeTutorGuidance: Boolean = true
) {
    fun hasAnyEnabled(): Boolean = includeSteps || includeLessons || includeTutorGuidance
}

data class ExportStepItem(
    val stepNumber: Int,
    val chapterIndex: Int,
    val chapterTitle: String,
    val title: String,
    val summary: String,
    val objectives: List<String>,
    val prerequisiteTitles: List<String>,
    val estimatedMinutes: Int,
    val masteryState: MasteryState,
    val accuracyPercent: Int = 0,
    val attemptsCount: Int = 0,
    val retentionPercent: Int = 0,
    val nextReviewLabel: String = "",
    val lastMisconception: String = ""
)

data class ExportLessonItem(
    val topicTitle: String,
    val chapterTitle: String,
    val modeLabel: String,
    val content: LessonContent
)

data class ExportGuidanceMessage(
    val isFromUser: Boolean,
    val topicTitle: String,
    val teachingModeLabel: String,
    val content: String,
    val timestampLabel: String
)

data class RoadmapExportBundle(
    val title: String,
    val subjectOrExam: String,
    val modeLabel: String,
    val level: String,
    val goalSummary: String,
    val masteryPercent: Int,
    val masteredTopics: Int,
    val totalTopics: Int,
    val steps: List<ExportStepItem>,
    val lessons: List<ExportLessonItem>,
    val guidanceMessages: List<ExportGuidanceMessage>,
    val generatedTimestampMs: Long = System.currentTimeMillis()
)

object RoadmapExportEngine {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f
    private const val TOP_CONTENT_Y = 58f
    private const val BOTTOM_CONTENT_LIMIT = 790f
    private const val CONTENT_WIDTH = (PAGE_WIDTH - MARGIN * 2).toInt()

    fun fromWorkspace(
        journey: LearningJourney,
        topics: List<RoadmapTopic>,
        messages: List<TutorMessage>,
        activeTopic: RoadmapTopic? = null,
        lessonState: LessonUiState = LessonUiState.Idle,
        nowMs: Long = System.currentTimeMillis(),
        lessonParser: (String, String) -> LessonContent? = ::parseLessonJsonSafely
    ): RoadmapExportBundle {
        val sortedTopics = topics.sortedWith(
            compareBy<RoadmapTopic> { it.chapterIndex }.thenBy { it.orderIndex }
        )

        val steps = sortedTopics.mapIndexed { idx, topic ->
            val reviewLabel = if (topic.nextReviewAtMs > 0L) {
                MasteryEngine.formatNextReviewLabel(topic.nextReviewAtMs, nowMs)
            } else {
                ""
            }
            val predictedRetention = if (topic.masteryEnum != MasteryState.NOT_STARTED) {
                MasteryEngine.predictRetentionPercent(topic, nowMs)
            } else {
                0
            }
            ExportStepItem(
                stepNumber = idx + 1,
                chapterIndex = topic.chapterIndex.toInt(),
                chapterTitle = topic.chapterTitle.ifBlank { "Chapter ${topic.chapterIndex + 1}" },
                title = topic.title,
                summary = topic.summary,
                objectives = topic.objectives,
                prerequisiteTitles = topic.prerequisiteTitles,
                estimatedMinutes = topic.estimatedMinutes.toInt().coerceAtLeast(5),
                masteryState = topic.masteryEnum,
                accuracyPercent = topic.accuracyPercent.toInt(),
                attemptsCount = topic.attemptsCount.toInt(),
                retentionPercent = predictedRetention,
                nextReviewLabel = reviewLabel,
                lastMisconception = topic.lastMisconception
            )
        }

        val activeReady = lessonState as? LessonUiState.Ready
        val lessons = buildList {
            sortedTopics.forEach { topic ->
                val isCurrentlyLoadedActive = activeTopic != null &&
                    activeTopic.id == topic.id &&
                    activeReady != null
                when {
                    isCurrentlyLoadedActive -> {
                        add(
                            ExportLessonItem(
                                topicTitle = topic.title,
                                chapterTitle = topic.chapterTitle.ifBlank { "Chapter ${topic.chapterIndex + 1}" },
                                modeLabel = activeReady.modeUsed.label,
                                content = activeReady.lesson
                            )
                        )
                    }
                    topic.cachedLessonJson.isNotBlank() -> {
                        val parsed = lessonParser(topic.cachedLessonJson, topic.title)
                        if (parsed != null) {
                            add(
                                ExportLessonItem(
                                    topicTitle = topic.title,
                                    chapterTitle = topic.chapterTitle.ifBlank { "Chapter ${topic.chapterIndex + 1}" },
                                    modeLabel = "Cached AI Lesson",
                                    content = parsed
                                )
                            )
                        }
                    }
                }
            }
            // Include active ready lesson even if topic isn't in the snapshot list yet
            if (activeReady != null && activeTopic == null && isEmpty()) {
                add(
                    ExportLessonItem(
                        topicTitle = activeReady.lesson.title.ifBlank { journey.title },
                        chapterTitle = journey.subjectOrExam.ifBlank { "Study Guide" },
                        modeLabel = activeReady.modeUsed.label,
                        content = activeReady.lesson
                    )
                )
            }
        }

        val timeFmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
        val guidanceMessages = messages
            .filter { it.content.isNotBlank() }
            .map { msg ->
                val ts = msg.createdAt?.toDate()?.let { timeFmt.format(it) } ?: "Session note"
                ExportGuidanceMessage(
                    isFromUser = msg.isFromUser,
                    topicTitle = msg.topicTitle.ifBlank { "Whole Roadmap" },
                    teachingModeLabel = TeachingMode.fromRaw(msg.teachingMode).label,
                    content = msg.content.trim(),
                    timestampLabel = ts
                )
            }

        val masteredCount = if (journey.masteredTopics > 0 || sortedTopics.isEmpty()) {
            journey.masteredTopics.toInt()
        } else {
            sortedTopics.count { it.masteryEnum == MasteryState.MASTERED }
        }

        return RoadmapExportBundle(
            title = journey.title.ifBlank { journey.subjectOrExam.ifBlank { "Mastery Roadmap" } },
            subjectOrExam = journey.subjectOrExam.ifBlank { journey.title },
            modeLabel = journey.modeEnum.label,
            level = journey.currentLevel.ifBlank { "Adaptive" },
            goalSummary = journey.goalSummary,
            masteryPercent = journey.masteryPercent.toInt(),
            masteredTopics = masteredCount,
            totalTopics = sortedTopics.size.coerceAtLeast(journey.totalTopics.toInt()),
            steps = steps,
            lessons = lessons,
            guidanceMessages = guidanceMessages,
            generatedTimestampMs = nowMs
        )
    }

    fun fromGeneratedRoadmap(
        subjectName: String,
        level: String,
        roadmap: GeneratedRoadmap,
        nowMs: Long = System.currentTimeMillis()
    ): RoadmapExportBundle {
        val cleanSubject = subjectName.trim().ifBlank { "Subject" }
        val steps = roadmap.topics.mapIndexed { idx, spec ->
            ExportStepItem(
                stepNumber = idx + 1,
                chapterIndex = spec.chapterIndex,
                chapterTitle = spec.chapterTitle.ifBlank { "Chapter ${spec.chapterIndex + 1}" },
                title = spec.title,
                summary = spec.summary,
                objectives = spec.objectives,
                prerequisiteTitles = spec.prerequisiteTitles,
                estimatedMinutes = spec.estimatedMinutes.coerceAtLeast(5),
                masteryState = spec.initialMasteryState
            )
        }
        return RoadmapExportBundle(
            title = roadmap.journeyTitle.ifBlank { "$cleanSubject Mastery Roadmap" },
            subjectOrExam = cleanSubject,
            modeLabel = "AI Generated Roadmap",
            level = level.ifBlank { "Beginner" },
            goalSummary = roadmap.goalSummary,
            masteryPercent = 0,
            masteredTopics = 0,
            totalTopics = steps.size,
            steps = steps,
            lessons = emptyList(),
            guidanceMessages = emptyList(),
            generatedTimestampMs = nowMs
        )
    }

    fun buildSuggestedFileName(title: String, format: ExportFormat): String {
        val sanitized = title
            .trim()
            .replace(Regex("[^A-Za-z0-9]+"), "_")
            .trim('_')
            .take(42)
            .ifBlank { "MasterAI" }
        val base = if (sanitized.endsWith("Roadmap", ignoreCase = true)) {
            sanitized
        } else {
            "${sanitized}_Roadmap"
        }
        return "$base.${format.extension}"
    }

    fun buildMarkdown(
        bundle: RoadmapExportBundle,
        options: ExportOptions = ExportOptions()
    ): String {
        val sb = StringBuilder()
        val exportedDate = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            .format(Date(bundle.generatedTimestampMs))
        val totalMinutes = bundle.steps.sumOf { it.estimatedMinutes }

        sb.appendLine("# ${bundle.title}")
        sb.appendLine()
        sb.appendLine("> Offline Study Reference generated on $exportedDate")
        sb.appendLine()
        sb.appendLine("| Detail | Value |")
        sb.appendLine("| --- | --- |")
        sb.appendLine("| **Subject / Exam** | ${escapeMarkdownTableCell(bundle.subjectOrExam)} |")
        sb.appendLine("| **Track Mode** | ${escapeMarkdownTableCell(bundle.modeLabel)} |")
        sb.appendLine("| **Starting Level** | ${escapeMarkdownTableCell(bundle.level)} |")
        sb.appendLine("| **Progress** | ${bundle.masteryPercent}% (${bundle.masteredTopics}/${bundle.totalTopics} topics mastered) |")
        sb.appendLine("| **Estimated Study Time** | ~$totalMinutes minutes |")
        sb.appendLine()

        if (bundle.goalSummary.isNotBlank()) {
            sb.appendLine("## Goal & Overview")
            sb.appendLine()
            sb.appendLine(bundle.goalSummary.trim())
            sb.appendLine()
        }

        if (options.includeSteps && bundle.steps.isNotEmpty()) {
            sb.appendLine("## Learning Roadmap (${bundle.steps.size} Steps)")
            sb.appendLine()

            val grouped = bundle.steps.groupBy { it.chapterIndex to it.chapterTitle }
            grouped.forEach { (chapterKey, chapterSteps) ->
                sb.appendLine("### Chapter ${chapterKey.first + 1}: ${chapterKey.second}")
                sb.appendLine()
                chapterSteps.forEach { step ->
                    val checked = if (
                        step.masteryState == MasteryState.MASTERED ||
                        step.masteryState == MasteryState.PROVISIONAL_MASTERY
                    ) {
                        "x"
                    } else {
                        " "
                    }
                    val stepLabel = "Step ${step.stepNumber.toString().padStart(2, '0')}"
                    sb.appendLine("- [$checked] **$stepLabel: ${step.title}**")
                    val metaParts = buildList {
                        add("Status: ${step.masteryState.label}")
                        add("Est. ${step.estimatedMinutes} min")
                        if (step.attemptsCount > 0) {
                            add("Last Score: ${step.accuracyPercent}%")
                        }
                        if (step.retentionPercent > 0) {
                            add("Predicted Recall: ${step.retentionPercent}%")
                        }
                        if (step.nextReviewLabel.isNotBlank()) {
                            add("Next Review: ${step.nextReviewLabel}")
                        }
                    }
                    sb.appendLine("  - *${metaParts.joinToString(" • ")}*")
                    if (step.summary.isNotBlank()) {
                        sb.appendLine("  - ${step.summary.trim()}")
                    }
                    if (step.prerequisiteTitles.isNotEmpty()) {
                        sb.appendLine("  - **Prerequisites:** ${step.prerequisiteTitles.joinToString(", ")}")
                    }
                    if (step.objectives.isNotEmpty()) {
                        sb.appendLine("  - **Mastery Objectives:**")
                        step.objectives.forEach { obj ->
                            sb.appendLine("    - $obj")
                        }
                    }
                    if (step.lastMisconception.isNotBlank()) {
                        sb.appendLine("  - **Focus Area / Flagged Gap:** ${step.lastMisconception.trim()}")
                    }
                }
                sb.appendLine()
            }
        }

        if (options.includeLessons && bundle.lessons.isNotEmpty()) {
            sb.appendLine("## AI Lessons & Study Guides (${bundle.lessons.size})")
            sb.appendLine()
            bundle.lessons.forEach { item ->
                val lesson = item.content
                sb.appendLine("### ${item.topicTitle}")
                sb.appendLine("*Chapter: ${item.chapterTitle} • Mode: ${item.modeLabel}*")
                sb.appendLine()

                if (lesson.objectives.isNotEmpty()) {
                    sb.appendLine("**Objectives:**")
                    lesson.objectives.forEach { sb.appendLine("- $it") }
                    sb.appendLine()
                }
                if (lesson.prerequisites.isNotEmpty()) {
                    sb.appendLine("**Prerequisites:** ${lesson.prerequisites.joinToString(", ")}")
                    sb.appendLine()
                }
                if (lesson.introduction.isNotBlank()) {
                    sb.appendLine("**Introduction**")
                    sb.appendLine()
                    sb.appendLine(lesson.introduction.trim())
                    sb.appendLine()
                }
                if (lesson.firstPrinciples.isNotBlank()) {
                    sb.appendLine("**First Principles**")
                    sb.appendLine()
                    sb.appendLine(lesson.firstPrinciples.trim())
                    sb.appendLine()
                }
                if (lesson.stepByStepExample.isNotBlank()) {
                    sb.appendLine("**Step-by-Step Worked Example**")
                    sb.appendLine()
                    sb.appendLine(lesson.stepByStepExample.trim())
                    sb.appendLine()
                }
                if (lesson.realWorldApplication.isNotBlank()) {
                    sb.appendLine("**Real-World Application**")
                    sb.appendLine()
                    sb.appendLine(lesson.realWorldApplication.trim())
                    sb.appendLine()
                }
                if (lesson.commonMistakes.isNotEmpty()) {
                    sb.appendLine("**Common Mistakes to Avoid**")
                    lesson.commonMistakes.forEach { sb.appendLine("- $it") }
                    sb.appendLine()
                }
                if (lesson.summary.isNotBlank()) {
                    sb.appendLine("**Key Takeaways**")
                    sb.appendLine()
                    sb.appendLine(lesson.summary.trim())
                    sb.appendLine()
                }
                sb.appendLine("---")
                sb.appendLine()
            }
        }

        if (options.includeTutorGuidance && bundle.guidanceMessages.isNotEmpty()) {
            sb.appendLine("## AI Coach & Tutor Guidance (${bundle.guidanceMessages.size} Messages)")
            sb.appendLine()
            bundle.guidanceMessages.forEach { msg ->
                val speaker = if (msg.isFromUser) {
                    "**Learner Question**"
                } else {
                    "**AI Tutor (${msg.teachingModeLabel})**"
                }
                sb.appendLine("### $speaker • ${msg.topicTitle}")
                sb.appendLine("*${msg.timestampLabel}*")
                sb.appendLine()
                sb.appendLine(msg.content)
                sb.appendLine()
            }
        }

        sb.appendLine("---")
        sb.appendLine("*Exported from Master AI for offline reference.*")
        return sb.toString()
    }

    internal interface PdfDocumentSink {
        fun startPage(width: Int, height: Int, pageNumber: Int): Canvas
        fun finishPage()
        fun writeTo(outputStream: OutputStream)
        fun close()
    }

    private class AndroidPdfDocumentSink : PdfDocumentSink {
        private val pdfDocument = PdfDocument()
        private var activePage: PdfDocument.Page? = null

        override fun startPage(width: Int, height: Int, pageNumber: Int): Canvas {
            val info = PdfDocument.PageInfo.Builder(width, height, pageNumber).create()
            val page = pdfDocument.startPage(info)
            activePage = page
            return page.canvas
        }

        override fun finishPage() {
            activePage?.let { pdfDocument.finishPage(it) }
            activePage = null
        }

        override fun writeTo(outputStream: OutputStream) {
            pdfDocument.writeTo(outputStream)
        }

        override fun close() {
            pdfDocument.close()
        }
    }

    fun writePdf(
        bundle: RoadmapExportBundle,
        options: ExportOptions,
        outputStream: OutputStream
    ) {
        writePdfWithSink(
            bundle = bundle,
            options = options,
            outputStream = outputStream,
            sink = AndroidPdfDocumentSink()
        )
    }

    internal fun writePdfWithSink(
        bundle: RoadmapExportBundle,
        options: ExportOptions,
        outputStream: OutputStream,
        sink: PdfDocumentSink
    ) {
        try {
            val writer = PdfPageWriter(sink, bundle.title)
            val exportedDate = SimpleDateFormat("MMM d, yyyy 'at' HH:mm", Locale.getDefault())
                .format(Date(bundle.generatedTimestampMs))
            val totalMinutes = bundle.steps.sumOf { it.estimatedMinutes }

            // Header Banner Card on Page 1
            writer.drawHeaderCard(
                kicker = "MASTER AI • OFFLINE STUDY GUIDE",
                title = bundle.title,
                subtitle = "${bundle.subjectOrExam} • ${bundle.modeLabel} • Level: ${bundle.level}",
                statsLine = "${bundle.masteryPercent}% Mastery (${bundle.masteredTopics}/${bundle.totalTopics} topics) • ~$totalMinutes min • $exportedDate"
            )

            if (bundle.goalSummary.isNotBlank()) {
                writer.drawSectionHeading("Goal & Overview")
                writer.drawParagraphs(bundle.goalSummary.trim(), writer.bodyPaint, spacingAfter = 10f)
            }

            if (options.includeSteps && bundle.steps.isNotEmpty()) {
                writer.drawSectionHeading("Learning Roadmap (${bundle.steps.size} Steps)")
                val grouped = bundle.steps.groupBy { it.chapterIndex to it.chapterTitle }
                grouped.forEach { (chapterKey, chapterSteps) ->
                    writer.drawChapterHeading("CHAPTER ${chapterKey.first + 1} • ${chapterKey.second.uppercase()}")
                    chapterSteps.forEach { step ->
                        writer.drawStepBlock(step)
                    }
                }
            }

            if (options.includeLessons && bundle.lessons.isNotEmpty()) {
                writer.drawSectionHeading("AI Lessons & Study Guides (${bundle.lessons.size})")
                bundle.lessons.forEach { lessonItem ->
                    writer.drawLessonBlock(lessonItem)
                }
            }

            if (options.includeTutorGuidance && bundle.guidanceMessages.isNotEmpty()) {
                writer.drawSectionHeading("AI Coach & Tutor Guidance (${bundle.guidanceMessages.size} Messages)")
                bundle.guidanceMessages.forEach { msg ->
                    writer.drawGuidanceMessageBlock(msg)
                }
            }

            writer.finish()
            sink.writeTo(outputStream)
            outputStream.flush()
        } finally {
            sink.close()
        }
    }

    suspend fun writeExportToUri(
        context: Context,
        uri: Uri,
        bundle: RoadmapExportBundle,
        options: ExportOptions,
        format: ExportFormat
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val stream = context.contentResolver.openOutputStream(uri)
                ?: error("Unable to open destination file for writing.")
            stream.use { output ->
                when (format) {
                    ExportFormat.MARKDOWN -> {
                        val markdown = buildMarkdown(bundle, options)
                        output.write(markdown.toByteArray(Charsets.UTF_8))
                        output.flush()
                    }
                    ExportFormat.PDF -> {
                        writePdf(bundle, options, output)
                    }
                }
            }
        }
    }

    suspend fun createShareableExportFile(
        context: Context,
        bundle: RoadmapExportBundle,
        options: ExportOptions,
        format: ExportFormat
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            // Keep cache tidy by pruning older temp exports
            exportDir.listFiles()?.forEach { old ->
                if (System.currentTimeMillis() - old.lastModified() > 24 * 60 * 60 * 1000L) {
                    old.delete()
                }
            }
            val fileName = buildSuggestedFileName(bundle.title, format)
            val target = File(exportDir, fileName)
            FileOutputStream(target).use { output ->
                when (format) {
                    ExportFormat.MARKDOWN -> {
                        val markdown = buildMarkdown(bundle, options)
                        output.write(markdown.toByteArray(Charsets.UTF_8))
                        output.flush()
                    }
                    ExportFormat.PDF -> {
                        writePdf(bundle, options, output)
                    }
                }
            }
            target
        }
    }

    private fun parseLessonJsonSafely(jsonText: String, fallbackTitle: String): LessonContent? {
        return try {
            val json = JSONObject(jsonText)
            val objArr = json.optJSONArray("objectives") ?: JSONArray()
            val preArr = json.optJSONArray("prerequisites") ?: JSONArray()
            val misArr = json.optJSONArray("commonMistakes") ?: JSONArray()
            LessonContent(
                title = json.optString("title", fallbackTitle),
                objectives = (0 until objArr.length()).map { objArr.getString(it) },
                prerequisites = (0 until preArr.length()).map { preArr.getString(it) },
                introduction = json.optString("introduction", ""),
                firstPrinciples = json.optString("firstPrinciples", ""),
                stepByStepExample = json.optString("stepByStepExample", ""),
                realWorldApplication = json.optString("realWorldApplication", ""),
                commonMistakes = (0 until misArr.length()).map { misArr.getString(it) },
                summary = json.optString("summary", "")
            )
        } catch (_: Throwable) {
            null
        }
    }

    private fun escapeMarkdownTableCell(raw: String): String {
        return raw.replace("|", "\\|").replace("\n", " ").trim()
    }

    private class PdfPageWriter(
        private val sink: PdfDocumentSink,
        private val documentTitle: String
    ) {
        private val forestGreen = Color.rgb(27, 94, 60)
        private val inkCharcoal = Color.rgb(31, 36, 33)
        private val slateMuted = Color.rgb(82, 92, 85)
        private val softGreenFill = Color.rgb(239, 246, 241)
        private val softCreamFill = Color.rgb(248, 247, 243)
        private val dividerGray = Color.rgb(214, 224, 217)
        private val userBubbleFill = Color.rgb(236, 243, 250)
        private val userAccent = Color.rgb(34, 87, 138)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkCharcoal
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val kickerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = forestGreen
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = forestGreen
            textSize = 13.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val chapterPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = forestGreen
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subheadingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkCharcoal
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkCharcoal
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateMuted
            textSize = 9.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val boldMutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateMuted
            textSize = 9.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val tutorLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = forestGreen
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val userLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = userAccent
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = dividerGray
        }
        private val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
            color = forestGreen
        }
        private val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slateMuted
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        private var pageNumber = 1
        private var canvas: Canvas = startNewPage(pageNumber, drawRunningHeader = false)
        private var y: Float = 38f

        fun drawHeaderCard(
            kicker: String,
            title: String,
            subtitle: String,
            statsLine: String
        ) {
            val innerWidth = CONTENT_WIDTH - 28
            val kickerLayout = createLayout(kicker, kickerPaint, innerWidth)
            val titleLayout = createLayout(title, titlePaint, innerWidth)
            val subtitleLayout = createLayout(subtitle, mutedPaint, innerWidth)
            val statsLayout = createLayout(statsLine, boldMutedPaint, innerWidth)

            val boxHeight = 14f + kickerLayout.height + 4f +
                titleLayout.height + 6f +
                subtitleLayout.height + 4f +
                statsLayout.height + 14f

            ensureSpace(boxHeight + 12f)
            val rect = RectF(MARGIN, y, MARGIN + CONTENT_WIDTH, y + boxHeight)
            fillPaint.color = softGreenFill
            canvas.drawRoundRect(rect, 10f, 10f, fillPaint)
            strokePaint.color = dividerGray
            canvas.drawRoundRect(rect, 10f, 10f, strokePaint)

            var cursorY = y + 14f
            drawLayoutAt(kickerLayout, MARGIN + 14f, cursorY)
            cursorY += kickerLayout.height + 4f
            drawLayoutAt(titleLayout, MARGIN + 14f, cursorY)
            cursorY += titleLayout.height + 6f
            drawLayoutAt(subtitleLayout, MARGIN + 14f, cursorY)
            cursorY += subtitleLayout.height + 4f
            drawLayoutAt(statsLayout, MARGIN + 14f, cursorY)

            y += boxHeight + 16f
        }

        fun drawSectionHeading(title: String) {
            val layout = createLayout(title, sectionPaint, CONTENT_WIDTH)
            ensureSpace(layout.height + 36f)
            y += 4f
            drawLayoutAt(layout, MARGIN, y)
            y += layout.height + 5f
            canvas.drawLine(MARGIN, y, MARGIN + CONTENT_WIDTH, y, rulePaint)
            y += 10f
        }

        fun drawChapterHeading(title: String) {
            val layout = createLayout(title, chapterPaint, CONTENT_WIDTH)
            ensureSpace(layout.height + 28f)
            y += 4f
            drawLayoutAt(layout, MARGIN, y)
            y += layout.height + 6f
        }

        fun drawStepBlock(step: ExportStepItem) {
            val innerWidth = CONTENT_WIDTH - 24
            val stepPrefix = "STEP ${step.stepNumber.toString().padStart(2, '0')} • ${step.masteryState.label.uppercase()} • ${step.estimatedMinutes}m"
            val metaLine = buildList {
                if (step.attemptsCount > 0) add("Last Score: ${step.accuracyPercent}%")
                if (step.retentionPercent > 0) add("Predicted Recall: ${step.retentionPercent}%")
                if (step.nextReviewLabel.isNotBlank()) add("Next Review: ${step.nextReviewLabel}")
            }.joinToString(" • ")

            val badgeLayout = createLayout(stepPrefix, chapterPaint, innerWidth)
            val headingLayout = createLayout(step.title, subheadingPaint, innerWidth)
            val metaLayout = if (metaLine.isNotBlank()) createLayout(metaLine, mutedPaint, innerWidth) else null
            val summaryLayout = if (step.summary.isNotBlank()) createLayout(step.summary.trim(), bodyPaint, innerWidth) else null
            val prereqLayout = if (step.prerequisiteTitles.isNotEmpty()) {
                createLayout("Prerequisites: ${step.prerequisiteTitles.joinToString(", ")}", mutedPaint, innerWidth)
            } else {
                null
            }
            val objectivesText = step.objectives.joinToString("\n") { "• $it" }
            val objectivesLayout = if (objectivesText.isNotBlank()) {
                createLayout("Objectives:\n$objectivesText", bodyPaint, innerWidth)
            } else {
                null
            }
            val gapLayout = if (step.lastMisconception.isNotBlank()) {
                createLayout("Focus Gap: ${step.lastMisconception.trim()}", boldMutedPaint, innerWidth)
            } else {
                null
            }

            var blockHeight = 10f + badgeLayout.height + 3f + headingLayout.height + 10f
            if (metaLayout != null) blockHeight += metaLayout.height + 4f
            if (summaryLayout != null) blockHeight += summaryLayout.height + 5f
            if (prereqLayout != null) blockHeight += prereqLayout.height + 4f
            if (objectivesLayout != null) blockHeight += objectivesLayout.height + 4f
            if (gapLayout != null) blockHeight += gapLayout.height + 4f

            // If block fits on one page, draw inside tinted card; otherwise render sequentially
            if (blockHeight <= BOTTOM_CONTENT_LIMIT - TOP_CONTENT_Y) {
                ensureSpace(blockHeight + 8f)
                val rect = RectF(MARGIN, y, MARGIN + CONTENT_WIDTH, y + blockHeight)
                fillPaint.color = softCreamFill
                canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
                strokePaint.color = dividerGray
                canvas.drawRoundRect(rect, 8f, 8f, strokePaint)

                var cursorY = y + 10f
                val textX = MARGIN + 12f
                drawLayoutAt(badgeLayout, textX, cursorY)
                cursorY += badgeLayout.height + 3f
                drawLayoutAt(headingLayout, textX, cursorY)
                cursorY += headingLayout.height + 4f
                if (metaLayout != null) {
                    drawLayoutAt(metaLayout, textX, cursorY)
                    cursorY += metaLayout.height + 4f
                }
                if (summaryLayout != null) {
                    drawLayoutAt(summaryLayout, textX, cursorY)
                    cursorY += summaryLayout.height + 5f
                }
                if (prereqLayout != null) {
                    drawLayoutAt(prereqLayout, textX, cursorY)
                    cursorY += prereqLayout.height + 4f
                }
                if (objectivesLayout != null) {
                    drawLayoutAt(objectivesLayout, textX, cursorY)
                    cursorY += objectivesLayout.height + 4f
                }
                if (gapLayout != null) {
                    drawLayoutAt(gapLayout, textX, cursorY)
                }
                y += blockHeight + 8f
            } else {
                drawParagraphs(stepPrefix, chapterPaint, spacingAfter = 2f)
                drawParagraphs(step.title, subheadingPaint, spacingAfter = 4f)
                if (metaLine.isNotBlank()) drawParagraphs(metaLine, mutedPaint, spacingAfter = 4f)
                if (step.summary.isNotBlank()) drawParagraphs(step.summary.trim(), bodyPaint, spacingAfter = 5f)
                if (step.prerequisiteTitles.isNotEmpty()) {
                    drawParagraphs("Prerequisites: ${step.prerequisiteTitles.joinToString(", ")}", mutedPaint, spacingAfter = 4f)
                }
                if (objectivesText.isNotBlank()) {
                    drawParagraphs("Objectives:\n$objectivesText", bodyPaint, spacingAfter = 4f)
                }
                if (step.lastMisconception.isNotBlank()) {
                    drawParagraphs("Focus Gap: ${step.lastMisconception.trim()}", boldMutedPaint, spacingAfter = 8f)
                }
            }
        }

        fun drawLessonBlock(item: ExportLessonItem) {
            val lesson = item.content
            drawParagraphs(item.topicTitle, subheadingPaint, spacingAfter = 2f)
            drawParagraphs("${item.chapterTitle} • ${item.modeLabel}", mutedPaint, spacingAfter = 6f)

            if (lesson.objectives.isNotEmpty()) {
                drawParagraphs("Objectives:", boldMutedPaint, spacingAfter = 2f)
                drawParagraphs(lesson.objectives.joinToString("\n") { "• $it" }, bodyPaint, spacingAfter = 6f)
            }
            if (lesson.prerequisites.isNotEmpty()) {
                drawParagraphs("Prerequisites: ${lesson.prerequisites.joinToString(", ")}", mutedPaint, spacingAfter = 6f)
            }
            if (lesson.introduction.isNotBlank()) {
                drawParagraphs("Introduction", boldMutedPaint, spacingAfter = 2f)
                drawParagraphs(lesson.introduction.trim(), bodyPaint, spacingAfter = 6f)
            }
            if (lesson.firstPrinciples.isNotBlank()) {
                drawParagraphs("First Principles", boldMutedPaint, spacingAfter = 2f)
                drawParagraphs(lesson.firstPrinciples.trim(), bodyPaint, spacingAfter = 6f)
            }
            if (lesson.stepByStepExample.isNotBlank()) {
                drawParagraphs("Step-by-Step Worked Example", boldMutedPaint, spacingAfter = 2f)
                drawParagraphs(lesson.stepByStepExample.trim(), bodyPaint, spacingAfter = 6f)
            }
            if (lesson.realWorldApplication.isNotBlank()) {
                drawParagraphs("Real-World Application", boldMutedPaint, spacingAfter = 2f)
                drawParagraphs(lesson.realWorldApplication.trim(), bodyPaint, spacingAfter = 6f)
            }
            if (lesson.commonMistakes.isNotEmpty()) {
                drawParagraphs("Common Mistakes to Avoid:", boldMutedPaint, spacingAfter = 2f)
                drawParagraphs(lesson.commonMistakes.joinToString("\n") { "• $it" }, bodyPaint, spacingAfter = 6f)
            }
            if (lesson.summary.isNotBlank()) {
                drawParagraphs("Key Takeaways", boldMutedPaint, spacingAfter = 2f)
                drawParagraphs(lesson.summary.trim(), bodyPaint, spacingAfter = 8f)
            }

            ensureSpace(12f)
            strokePaint.color = dividerGray
            canvas.drawLine(MARGIN, y, MARGIN + CONTENT_WIDTH, y, strokePaint)
            y += 12f
        }

        fun drawGuidanceMessageBlock(msg: ExportGuidanceMessage) {
            val roleText = if (msg.isFromUser) {
                "LEARNER QUESTION • ${msg.topicTitle}"
            } else {
                "AI TUTOR (${msg.teachingModeLabel}) • ${msg.topicTitle}"
            }
            val labelPaint = if (msg.isFromUser) userLabelPaint else tutorLabelPaint
            val bgColor = if (msg.isFromUser) userBubbleFill else softGreenFill
            val innerWidth = CONTENT_WIDTH - 24

            val roleLayout = createLayout(roleText, labelPaint, innerWidth)
            val timeLayout = createLayout(msg.timestampLabel, mutedPaint, innerWidth)
            val bodyLayout = createLayout(msg.content, bodyPaint, innerWidth)
            val boxHeight = 10f + roleLayout.height + 2f + timeLayout.height + 6f + bodyLayout.height + 10f

            if (boxHeight <= BOTTOM_CONTENT_LIMIT - TOP_CONTENT_Y) {
                ensureSpace(boxHeight + 8f)
                val rect = RectF(MARGIN, y, MARGIN + CONTENT_WIDTH, y + boxHeight)
                fillPaint.color = bgColor
                canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
                strokePaint.color = dividerGray
                canvas.drawRoundRect(rect, 8f, 8f, strokePaint)

                var cursorY = y + 10f
                val textX = MARGIN + 12f
                drawLayoutAt(roleLayout, textX, cursorY)
                cursorY += roleLayout.height + 2f
                drawLayoutAt(timeLayout, textX, cursorY)
                cursorY += timeLayout.height + 6f
                drawLayoutAt(bodyLayout, textX, cursorY)

                y += boxHeight + 8f
            } else {
                drawParagraphs(roleText, labelPaint, spacingAfter = 2f)
                drawParagraphs(msg.timestampLabel, mutedPaint, spacingAfter = 4f)
                drawParagraphs(msg.content, bodyPaint, spacingAfter = 10f)
            }
        }

        fun drawParagraphs(
            text: String,
            paint: TextPaint,
            spacingAfter: Float = 6f
        ) {
            val normalized = text.replace("\r\n", "\n")
            val chunks = normalized.split("\n")
            chunks.forEachIndexed { idx, chunk ->
                val lineText = chunk.ifBlank { " " }
                val layout = createLayout(lineText, paint, CONTENT_WIDTH)
                if (layout.height <= BOTTOM_CONTENT_LIMIT - TOP_CONTENT_Y) {
                    ensureSpace(layout.height.toFloat() + 2f)
                    drawLayoutAt(layout, MARGIN, y)
                    y += layout.height + if (idx == chunks.lastIndex) spacingAfter else 3f
                } else {
                    // Long un-broken paragraph: break per StaticLayout line so nothing ever clips
                    for (lineIdx in 0 until layout.lineCount) {
                        val lineStart = layout.getLineStart(lineIdx)
                        val lineEnd = layout.getLineEnd(lineIdx)
                        val singleLine = lineText.substring(lineStart, lineEnd).trimEnd()
                        val singleLayout = createLayout(singleLine.ifBlank { " " }, paint, CONTENT_WIDTH)
                        ensureSpace(singleLayout.height.toFloat() + 2f)
                        drawLayoutAt(singleLayout, MARGIN, y)
                        y += singleLayout.height + 1f
                    }
                    if (idx == chunks.lastIndex) y += spacingAfter
                }
            }
        }

        fun finish() {
            drawFooter()
            sink.finishPage()
        }

        private fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > BOTTOM_CONTENT_LIMIT) {
                drawFooter()
                sink.finishPage()
                pageNumber += 1
                canvas = startNewPage(pageNumber, drawRunningHeader = true)
                y = TOP_CONTENT_Y
            }
        }

        private fun startNewPage(number: Int, drawRunningHeader: Boolean): Canvas {
            val c = sink.startPage(PAGE_WIDTH, PAGE_HEIGHT, number)
            if (drawRunningHeader) {
                c.drawText("MASTER AI • ${documentTitle.take(55)}", MARGIN, 28f, footerPaint)
                strokePaint.color = dividerGray
                c.drawLine(MARGIN, 36f, MARGIN + CONTENT_WIDTH, 36f, strokePaint)
            }
            return c
        }

        private fun drawFooter() {
            strokePaint.color = dividerGray
            canvas.drawLine(MARGIN, 804f, MARGIN + CONTENT_WIDTH, 804f, strokePaint)
            canvas.drawText("Master AI Offline Reference", MARGIN, 820f, footerPaint)
            val pageText = "Page $pageNumber"
            val textWidth = footerPaint.measureText(pageText)
            canvas.drawText(pageText, MARGIN + CONTENT_WIDTH - textWidth, 820f, footerPaint)
        }

        private fun createLayout(text: String, paint: TextPaint, width: Int): StaticLayout {
            return StaticLayout.Builder
                .obtain(text, 0, text.length, paint, width.coerceAtLeast(60))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2f, 1.0f)
                .setIncludePad(false)
                .build()
        }

        private fun drawLayoutAt(layout: StaticLayout, x: Float, topY: Float) {
            canvas.save()
            canvas.translate(x, topY)
            layout.draw(canvas)
            canvas.restore()
        }
    }
}
