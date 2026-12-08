package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import com.example.export.ExportFormat
import com.example.export.ExportOptions
import com.example.export.RoadmapExportEngine
import com.example.model.GeneratedRoadmap
import com.example.model.GeneratedTopicSpec
import com.example.model.JourneyMode
import com.example.model.LearningJourney
import com.example.model.LessonContent
import com.example.model.MasteryState
import com.example.model.RoadmapTopic
import com.example.model.TeachingMode
import com.example.model.TutorMessage
import com.example.viewmodel.LessonUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.OutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoadmapExportEngineTest {

    @Test
    fun `buildSuggestedFileName sanitizes special characters and avoids double suffix`() {
        assertEquals(
            "Linear_Algebra_Part_1_Roadmap.pdf",
            RoadmapExportEngine.buildSuggestedFileName("Linear Algebra: Part 1!", ExportFormat.PDF)
        )
        assertEquals(
            "Organic_Chemistry_Roadmap.md",
            RoadmapExportEngine.buildSuggestedFileName("Organic Chemistry Roadmap", ExportFormat.MARKDOWN)
        )
        assertEquals(
            "MasterAI_Roadmap.md",
            RoadmapExportEngine.buildSuggestedFileName("!!!", ExportFormat.MARKDOWN)
        )
    }

    @Test
    fun `fromWorkspace maps sorted steps, active and cached lessons, and guidance messages`() {
        val journey = LearningJourney(
            id = "j1",
            userId = "u1",
            mode = JourneyMode.MASTERY.name,
            title = "Systems Programming",
            subjectOrExam = "Operating Systems",
            currentLevel = "Intermediate",
            goalSummary = "Master processes, virtual memory, and concurrency.",
            masteryPercent = 50L,
            totalTopics = 2L,
            masteredTopics = 1L
        )
        val topic1 = RoadmapTopic(
            id = "t1",
            journeyId = "j1",
            chapterIndex = 0L,
            chapterTitle = "Foundations",
            orderIndex = 0L,
            title = "Processes and Threads",
            summary = "Kernel execution units and context switching.",
            objectives = listOf("Compare process vs thread overhead"),
            prerequisiteTitles = listOf("C Memory Basics"),
            estimatedMinutes = 30L,
            masteryState = MasteryState.MASTERED.name,
            accuracyPercent = 92L,
            attemptsCount = 2L,
            retentionScore = 0.94
        )
        val cachedJson = """
            {
              "title": "Virtual Memory",
              "objectives": ["Trace two-level page tables"],
              "prerequisites": ["Processes and Threads"],
              "introduction": "Virtual memory isolates address spaces.",
              "firstPrinciples": "MMU translates virtual pages via TLB.",
              "stepByStepExample": "Split 32-bit address into directory, table, offset.",
              "realWorldApplication": "Enables copy-on-write fork() in POSIX.",
              "commonMistakes": ["Confusing TLB miss with page fault"],
              "summary": "Pages decouple logical layout from physical RAM."
            }
        """.trimIndent()
        val topic2 = RoadmapTopic(
            id = "t2",
            journeyId = "j1",
            chapterIndex = 1L,
            chapterTitle = "Memory",
            orderIndex = 1L,
            title = "Virtual Memory",
            summary = "Paging and TLB translation.",
            objectives = listOf("Explain TLB hits and page faults"),
            estimatedMinutes = 40L,
            masteryState = MasteryState.NEEDS_REVISION.name,
            lastMisconception = "Mixed up TLB miss vs hard page fault",
            cachedLessonJson = cachedJson
        )
        val activeLesson = LessonContent(
            title = "Processes and Threads",
            objectives = listOf("Compare process vs thread overhead"),
            prerequisites = listOf("C Memory Basics"),
            introduction = "Every running program gets a process control block.",
            firstPrinciples = "Threads share virtual address space within one process.",
            stepByStepExample = "Save registers, switch page table pointer only for processes.",
            realWorldApplication = "Web servers pool worker threads.",
            commonMistakes = listOf("Assuming threads share stack memory safely"),
            summary = "Threads trade memory isolation for fast sharing."
        )
        val messages = listOf(
            TutorMessage(
                id = "m1",
                journeyId = "j1",
                topicId = "t2",
                topicTitle = "Virtual Memory",
                role = "USER",
                teachingMode = TeachingMode.DEEP_LEARNING.name,
                content = "When does a TLB miss trigger a disk read?"
            ),
            TutorMessage(
                id = "m2",
                journeyId = "j1",
                topicId = "t2",
                topicTitle = "Virtual Memory",
                role = "MODEL",
                teachingMode = TeachingMode.SOCRATIC.name,
                content = "Only if the page table entry marks the page as not present in RAM."
            )
        )

        val bundle = RoadmapExportEngine.fromWorkspace(
            journey = journey,
            topics = listOf(topic2, topic1),
            messages = messages,
            activeTopic = topic1,
            lessonState = LessonUiState.Ready(activeLesson, TeachingMode.DEEP_LEARNING),
            nowMs = 1_730_000_000_000L
        )

        assertEquals("Processes and Threads", bundle.steps[0].title)
        assertEquals("Virtual Memory", bundle.steps[1].title)
        assertEquals(2, bundle.lessons.size)
        assertEquals(TeachingMode.DEEP_LEARNING.label, bundle.lessons[0].modeLabel)
        assertEquals("Cached AI Lesson", bundle.lessons[1].modeLabel)
        assertEquals(2, bundle.guidanceMessages.size)

        val markdown = RoadmapExportEngine.buildMarkdown(bundle)
        assertTrue(markdown.contains("# Systems Programming"))
        assertTrue(markdown.contains("- [x] **Step 01: Processes and Threads**"))
        assertTrue(markdown.contains("- [ ] **Step 02: Virtual Memory**"))
        assertTrue(markdown.contains("Mixed up TLB miss vs hard page fault"))
        assertTrue(markdown.contains("## AI Lessons & Study Guides (2)"))
        assertTrue(markdown.contains("MMU translates virtual pages via TLB."))
        assertTrue(markdown.contains("## AI Coach & Tutor Guidance (2 Messages)"))
        assertTrue(markdown.contains("Only if the page table entry marks the page as not present in RAM."))
    }

    @Test
    fun `buildMarkdown respects ExportOptions section filters`() {
        val roadmap = GeneratedRoadmap(
            journeyTitle = "Rust Ownership Mastery",
            goalSummary = "Build memory-safe systems programs without garbage collection.",
            topics = listOf(
                GeneratedTopicSpec(
                    chapterIndex = 0,
                    chapterTitle = "Core Rules",
                    title = "Move Semantics and Borrowing",
                    summary = "Single mutable reference or multiple immutable references.",
                    objectives = listOf("Prevent dangling references at compile time"),
                    prerequisiteTitles = listOf("Stack vs Heap"),
                    estimatedMinutes = 35
                )
            )
        )
        val bundle = RoadmapExportEngine.fromGeneratedRoadmap("Rust", "Beginner", roadmap)

        val stepsOnly = RoadmapExportEngine.buildMarkdown(
            bundle = bundle,
            options = ExportOptions(includeSteps = true, includeLessons = false, includeTutorGuidance = false)
        )
        assertTrue(stepsOnly.contains("## Learning Roadmap (1 Steps)"))
        assertTrue(stepsOnly.contains("Move Semantics and Borrowing"))
        assertFalse(stepsOnly.contains("## AI Lessons & Study Guides"))
        assertFalse(stepsOnly.contains("## AI Coach & Tutor Guidance"))

        val withoutSteps = RoadmapExportEngine.buildMarkdown(
            bundle = bundle,
            options = ExportOptions(includeSteps = false, includeLessons = true, includeTutorGuidance = true)
        )
        assertFalse(withoutSteps.contains("## Learning Roadmap"))
        assertTrue(withoutSteps.contains("# Rust Ownership Mastery"))
    }

    @Test
    fun `writePdfWithSink paginates multi-step study guide and closes cleanly`() {
        val roadmap = GeneratedRoadmap(
            journeyTitle = "Distributed Consensus Roadmap",
            goalSummary = "Understand Raft, Paxos, and replicated state machines.",
            topics = (1..12).map { idx ->
                GeneratedTopicSpec(
                    chapterIndex = (idx - 1) / 4,
                    chapterTitle = "Module ${(idx - 1) / 4 + 1}",
                    title = "Consensus Step $idx: Leader Election & Log Replication",
                    summary = "Detailed study notes covering term numbers, majority quorums, and commit indices across unreliable networks.",
                    objectives = listOf(
                        "Verify log matching invariant for step $idx",
                        "Explain split-vote recovery using randomized timers"
                    ),
                    prerequisiteTitles = if (idx > 1) listOf("Consensus Step ${idx - 1}") else emptyList(),
                    estimatedMinutes = 30
                )
            }
        )
        val bundle = RoadmapExportEngine.fromGeneratedRoadmap("Distributed Systems", "Advanced", roadmap)
        val out = ByteArrayOutputStream()

        val startedPages = mutableListOf<Triple<Int, Int, Int>>()
        var finishedCount = 0
        var writtenBytes = false
        var closed = false

        val fakeSink = object : RoadmapExportEngine.PdfDocumentSink {
            override fun startPage(width: Int, height: Int, pageNumber: Int): Canvas {
                startedPages += Triple(width, height, pageNumber)
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                return Canvas(bitmap)
            }

            override fun finishPage() {
                finishedCount += 1
            }

            override fun writeTo(outputStream: OutputStream) {
                outputStream.write("%PDF-1.4\n".toByteArray(Charsets.US_ASCII))
                writtenBytes = true
            }

            override fun close() {
                closed = true
            }
        }

        RoadmapExportEngine.writePdfWithSink(bundle, ExportOptions(), out, fakeSink)

        assertTrue("Expected multiple A4 pages for 12 detailed steps", startedPages.size >= 2)
        assertEquals(startedPages.size, finishedCount)
        assertTrue(startedPages.all { (w, h, _) -> w == 595 && h == 842 })
        assertEquals((1..startedPages.size).toList(), startedPages.map { it.third })
        assertTrue(writtenBytes)
        assertTrue(closed)
        assertEquals("%PDF-", String(out.toByteArray().copyOfRange(0, 5), Charsets.US_ASCII))
    }
}
