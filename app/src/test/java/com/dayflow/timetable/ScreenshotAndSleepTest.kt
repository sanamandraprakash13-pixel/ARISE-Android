package com.dayflow.timetable

import com.dayflow.timetable.data.model.EnergyImpact
import com.dayflow.timetable.data.model.SleepSession
import com.dayflow.timetable.data.model.TaskCategory
import com.dayflow.timetable.domain.ScreenshotLogAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenshotAndSleepTest {

    @Test
    fun screenshotAnalyzer_extractsHealthWorkoutDetails() {
        val sampleOcr = """
            6:45 AM
            Morning Outdoor Run
            Strava
            5.2 km • 380 kcal
            00:34:15
        """.trimIndent()

        val result = ScreenshotLogAnalyzer.analyze(sampleOcr, fallbackNowMinutes = 600)
        assertEquals("Morning Outdoor Run", result.title)
        assertEquals(TaskCategory.HEALTH, result.category)
        assertEquals(34, result.durationMinutes)
        assertEquals(6 * 60 + 45, result.loggedAtMinutes)
        assertEquals(EnergyImpact.ENERGIZING, result.energyImpact)
        assertTrue(result.notes.contains("AI extracted"))
    }

    @Test
    fun screenshotAnalyzer_extractsWealthAndKnowledgeDetails() {
        val financeOcr = """
            Monthly SIP Investment
            Groww Portfolio
            15 min review at 8:15 PM
        """.trimIndent()
        val finance = ScreenshotLogAnalyzer.analyze(financeOcr, fallbackNowMinutes = 600)
        assertEquals(TaskCategory.WEALTH, finance.category)
        assertEquals(15, finance.durationMinutes)
        assertEquals(20 * 60 + 15, finance.loggedAtMinutes)

        val studyOcr = """
            Coursera Lecture: System Design
            1h 20m completed
            3:30 PM
        """.trimIndent()
        val study = ScreenshotLogAnalyzer.analyze(studyOcr, fallbackNowMinutes = 600)
        assertEquals(TaskCategory.KNOWLEDGE, study.category)
        assertEquals(80, study.durationMinutes)
        assertEquals(15 * 60 + 30, study.loggedAtMinutes)
    }

    @Test
    fun sleepSession_computesOvernightTargetAndLoggedDuration() {
        // 10:30 PM (1350) -> 6:30 AM (390) = 8 hours (480 mins)
        assertEquals(480, SleepSession.targetSleepDurationMinutes(22 * 60 + 30, 6 * 60 + 30))

        val start = 1_700_000_000_000L
        val end = start + (7 * 60 + 45) * 60_000L
        val session = SleepSession(
            id = 1,
            dateIso = "2026-12-30",
            sleepStartMillis = start,
            wakeEndMillis = end
        )
        assertEquals(465, session.durationMinutes())
        assertEquals("7h 45m", session.formattedDuration())
    }
}
