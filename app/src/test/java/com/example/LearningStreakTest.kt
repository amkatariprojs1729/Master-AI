package com.example

import com.example.domain.MasteryEngine
import com.example.model.LearnerProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.GregorianCalendar
import java.util.TimeZone

class LearningStreakTest {

    private fun utcMs(year: Int, month: Int, day: Int, hour: Int = 10): Long {
        return GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
            set(year, month - 1, day, hour, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun firstStudyActivityStartsStreakAtOne() {
        val utc = TimeZone.getTimeZone("UTC")
        val now = utcMs(2026, 11, 29)
        val result = MasteryEngine.evaluateStreakUpdate(
            currentStreak = 0L,
            lastStudyDate = "",
            nowMs = now,
            timeZone = utc
        )

        assertEquals(1L, result.newStreakDays)
        assertEquals("2026-11-29", result.newLastStudyDate)
        assertTrue(result.didAdvanceDay)
        assertFalse(result.wasReset)
    }

    @Test
    fun sameDayCompletionIsIdempotent() {
        val utc = TimeZone.getTimeZone("UTC")
        val now = utcMs(2026, 11, 29, 21)
        val result = MasteryEngine.evaluateStreakUpdate(
            currentStreak = 4L,
            lastStudyDate = "2026-11-29",
            nowMs = now,
            timeZone = utc
        )

        assertEquals(4L, result.newStreakDays)
        assertEquals("2026-11-29", result.newLastStudyDate)
        assertFalse(result.didAdvanceDay)
        assertFalse(result.wasReset)
    }

    @Test
    fun consecutiveDayIncrementsAcrossMonthAndYearBoundaries() {
        val utc = TimeZone.getTimeZone("UTC")

        val decFirst = MasteryEngine.evaluateStreakUpdate(
            currentStreak = 5L,
            lastStudyDate = "2026-11-30",
            nowMs = utcMs(2026, 12, 1),
            timeZone = utc
        )
        assertEquals(6L, decFirst.newStreakDays)
        assertEquals("2026-12-01", decFirst.newLastStudyDate)
        assertTrue(decFirst.didAdvanceDay)

        val janFirst = MasteryEngine.evaluateStreakUpdate(
            currentStreak = 6L,
            lastStudyDate = "2026-12-31",
            nowMs = utcMs(2027, 1, 1),
            timeZone = utc
        )
        assertEquals(7L, janFirst.newStreakDays)
        assertEquals("2027-01-01", janFirst.newLastStudyDate)
        assertTrue(janFirst.didAdvanceDay)
    }

    @Test
    fun dstSpringForwardStillCountsConsecutiveDay() {
        val ny = TimeZone.getTimeZone("America/New_York")
        val march8Morning = GregorianCalendar(ny).apply {
            set(2026, java.util.Calendar.MARCH, 8, 9, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis

        val result = MasteryEngine.evaluateStreakUpdate(
            currentStreak = 2L,
            lastStudyDate = "2026-03-07",
            nowMs = march8Morning,
            timeZone = ny
        )

        assertEquals(3L, result.newStreakDays)
        assertEquals("2026-03-08", result.newLastStudyDate)
        assertTrue(result.didAdvanceDay)
    }

    @Test
    fun missedDayResetsStreakToOne() {
        val utc = TimeZone.getTimeZone("UTC")
        val now = utcMs(2026, 11, 29)
        val result = MasteryEngine.evaluateStreakUpdate(
            currentStreak = 8L,
            lastStudyDate = "2026-11-27",
            nowMs = now,
            timeZone = utc
        )

        assertEquals(1L, result.newStreakDays)
        assertEquals("2026-11-29", result.newLastStudyDate)
        assertTrue(result.didAdvanceDay)
        assertTrue(result.wasReset)
    }

    @Test
    fun dashboardSummaryMarksTrailingStreakDaysWithoutFabricatingPast() {
        val utc = TimeZone.getTimeZone("UTC")
        val today = utcMs(2026, 11, 29)

        val activeYesterday = LearnerProfile(
            userId = "u1",
            streakDays = 3L,
            lastStudyDate = "2026-11-28"
        )
        val summaryYesterday = MasteryEngine.computeDashboardStreakSummary(
            profile = activeYesterday,
            nowMs = today,
            timeZone = utc
        )
        assertEquals(3L, summaryYesterday.activeStreakDays)
        assertFalse(summaryYesterday.studiedToday)
        assertTrue(summaryYesterday.isAtRiskToday)
        assertEquals(7, summaryYesterday.weekSlots.size)
        // Only Nov 26, 27, 28 should be marked completed
        val completedDates = summaryYesterday.weekSlots.filter { it.isCompleted }.map { it.dateString }
        assertEquals(listOf("2026-11-26", "2026-11-27", "2026-11-28"), completedDates)

        val expiredProfile = LearnerProfile(
            userId = "u1",
            streakDays = 5L,
            lastStudyDate = "2026-11-26"
        )
        val summaryExpired = MasteryEngine.computeDashboardStreakSummary(
            profile = expiredProfile,
            nowMs = today,
            timeZone = utc
        )
        assertEquals(0L, summaryExpired.activeStreakDays)
        assertFalse(summaryExpired.isAtRiskToday)
        assertTrue(summaryExpired.weekSlots.none { it.isCompleted })
    }
}
