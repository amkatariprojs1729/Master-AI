package com.example

import com.example.data.YouTubeVideoResolver
import com.example.domain.CourseConfidenceEngine
import com.example.domain.CourseDomainCategory
import com.example.model.JourneyMode
import com.example.model.LearningJourney
import com.example.model.MasteryState
import com.example.model.RoadmapTopic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseQuotesAndYouTubeTest {

    @Test
    fun courseConfidenceEngine_classifiesDomainsAndTailorsToCourseAndTopic() {
        val pythonJourney = LearningJourney(
            id = "j_py",
            title = "Python Mastery",
            subjectOrExam = "Python",
            mode = JourneyMode.MASTERY.name,
            masteryPercent = 40
        )
        val pythonTopic = RoadmapTopic(
            id = "t_dec",
            journeyId = "j_py",
            title = "Decorators & Closures",
            masteryState = MasteryState.NEEDS_REVISION.name
        )

        val chessJourney = LearningJourney(
            id = "j_ch",
            title = "Chess Endgame Mastery",
            subjectOrExam = "Chess",
            mode = JourneyMode.MASTERY.name,
            masteryPercent = 65
        )
        val chessTopic = RoadmapTopic(
            id = "t_rook",
            journeyId = "j_ch",
            title = "Lucena Position",
            masteryState = MasteryState.PRACTISING.name
        )

        val pythonQuotes = CourseConfidenceEngine.quotesForCourse(pythonJourney, pythonTopic)
        val chessQuotes = CourseConfidenceEngine.quotesForCourse(chessJourney, chessTopic)

        assertTrue(pythonQuotes.isNotEmpty())
        assertTrue(chessQuotes.isNotEmpty())
        assertEquals(CourseDomainCategory.CODING_TECH, pythonQuotes.first().category)
        assertEquals(CourseDomainCategory.MIND_STRATEGY, chessQuotes.first().category)
        assertTrue(pythonQuotes.first().courseContextLabel.contains("Python"))
        assertTrue(pythonQuotes.first().courseContextLabel.contains("Decorators & Closures"))
        assertTrue(chessQuotes.first().courseContextLabel.contains("Chess"))
        assertTrue(chessQuotes.first().confidenceBooster.contains("Chess"))
        assertNotEquals(pythonQuotes.first().quote, chessQuotes.first().quote)
    }

    @Test
    fun courseConfidenceEngine_nextQuoteIndexCyclesWithoutRepeatingImmediately() {
        val journey = LearningJourney(
            id = "j_calc",
            title = "Calculus II",
            subjectOrExam = "Calculus",
            mode = JourneyMode.MASTERY.name
        )
        val quotes = CourseConfidenceEngine.quotesForCourse(journey, null)
        assertTrue(quotes.size >= 5)

        val idx0 = 0
        val idx1 = CourseConfidenceEngine.nextQuoteIndex(idx0, quotes.size)
        val idx2 = CourseConfidenceEngine.nextQuoteIndex(idx1, quotes.size)

        assertEquals(1, idx1)
        assertEquals(2, idx2)
        assertNotEquals(quotes[idx0].quote, quotes[idx1].quote)
    }

    @Test
    fun youtubeResolver_parsesStandardWatchShortAndEmbedLinks() {
        val watch = YouTubeVideoResolver.parseYouTubeLink("https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=90s")
        assertNotNull(watch)
        assertEquals("dQw4w9WgXcQ", watch?.videoId)
        assertEquals(90, watch?.startSeconds)

        val short = YouTubeVideoResolver.parseYouTubeLink("https://youtu.be/M7lc1UVf-VE?t=1m15s")
        assertNotNull(short)
        assertEquals("M7lc1UVf-VE", short?.videoId)
        assertEquals(75, short?.startSeconds)

        val mobile = YouTubeVideoResolver.parseYouTubeLink("https://m.youtube.com/watch?v=aqz-KE-bpKQ")
        assertNotNull(mobile)
        assertEquals("aqz-KE-bpKQ", mobile?.videoId)

        val shorts = YouTubeVideoResolver.parseYouTubeLink("https://www.youtube.com/shorts/9bZkp7q19f0")
        assertNotNull(shorts)
        assertEquals("9bZkp7q19f0", shorts?.videoId)

        val live = YouTubeVideoResolver.parseYouTubeLink("youtube.com/live/jfKfPfyJRdk")
        assertNotNull(live)
        assertEquals("jfKfPfyJRdk", live?.videoId)

        val embed = YouTubeVideoResolver.parseYouTubeLink("https://www.youtube-nocookie.com/embed/ysz5S6PUM-U")
        assertNotNull(embed)
        assertEquals("ysz5S6PUM-U", embed?.videoId)
    }

    @Test
    fun youtubeResolver_rejectsUnsafeAndNonYouTubeUrls() {
        assertNull(YouTubeVideoResolver.parseYouTubeLink("javascript:alert(1)"))
        assertNull(YouTubeVideoResolver.parseYouTubeLink("file:///etc/passwd"))
        assertNull(YouTubeVideoResolver.parseYouTubeLink("https://evil.example.com/watch?v=dQw4w9WgXcQ"))
        assertNull(YouTubeVideoResolver.parseYouTubeLink("https://www.youtube.com/watch?v=tooshort"))
        assertNull(YouTubeVideoResolver.parseYouTubeLink("not a link"))

        assertFalse(YouTubeVideoResolver.isAllowedNavigationUrl("javascript:alert(1)"))
        assertFalse(YouTubeVideoResolver.isAllowedNavigationUrl("https://evil.example.com"))
        assertTrue(YouTubeVideoResolver.isAllowedNavigationUrl("https://www.youtube.com/embed/dQw4w9WgXcQ"))
        assertTrue(YouTubeVideoResolver.isAllowedNavigationUrl("https://m.youtube.com/results?search_query=calculus"))
    }

    @Test
    fun youtubeResolver_extractsVideoIdFromSearchHtmlPayload() {
        val sampleHtml = """{"contents":{"videoRenderer":{"videoId":"aircAruvnKk","title":{"runs":[{"text":"3Blue1Brown"}]}}}}"""
        val id = YouTubeVideoResolver.extractFirstVideoIdFromHtml(sampleHtml)
        assertEquals("aircAruvnKk", id)
    }
}
