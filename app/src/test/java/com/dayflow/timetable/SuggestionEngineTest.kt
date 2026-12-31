package com.dayflow.timetable

import com.dayflow.timetable.data.model.ActivityLog
import com.dayflow.timetable.data.model.CircadianPhase
import com.dayflow.timetable.data.model.ScheduleTask
import com.dayflow.timetable.data.model.TaskCategory
import com.dayflow.timetable.domain.SuggestionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggestionEngineTest {

    @Test
    fun taskCategory_hasExactlySevenLifeAspects() {
        val names = TaskCategory.entries.map { it.displayName }
        assertEquals(
            listOf("Health", "Knowledge", "Career", "Wealth", "Relationship", "Spirituality", "Lifestyle"),
            names
        )
    }

    @Test
    fun suggestActivities_returnsExactlyThreeUnscheduledActivities() {
        val scheduled = listOf(
            ScheduleTask(
                id = 1,
                dateIso = "2026-12-30",
                title = "Deep Career Focus",
                orderIndex = 0,
                durationMinutes = 90,
                circadianPhaseName = CircadianPhase.MORNING_PEAK.name,
                categoryName = TaskCategory.CAREER.name
            ),
            ScheduleTask(
                id = 2,
                dateIso = "2026-12-30",
                title = "Morning Brisk Walk",
                orderIndex = 1,
                durationMinutes = 20,
                circadianPhaseName = CircadianPhase.WAKE_UP.name,
                categoryName = TaskCategory.HEALTH.name
            )
        )
        val logs = listOf(
            ActivityLog(
                id = 1,
                dateIso = "2026-12-30",
                title = "Quick Meditation",
                categoryName = TaskCategory.SPIRITUALITY.name,
                durationMinutes = 10,
                loggedAtMinutes = 8 * 60 + 15
            )
        )

        val suggestions = SuggestionEngine.suggestActivities(
            scheduledTasks = scheduled,
            activityLogs = logs,
            refreshSeed = 0,
            count = 3
        )

        assertEquals(3, suggestions.size)
        assertFalse(suggestions.any { it.title.contains("Walk", ignoreCase = true) })
        assertFalse(suggestions.any { it.id == "mindful_breathing" })
        assertEquals(3, suggestions.map { it.id }.toSet().size)
    }

    @Test
    fun suggestActivities_linksToAppropriateCircadianPredecessor() {
        val wakeTask = ScheduleTask(
            id = 10,
            dateIso = "2026-12-30",
            title = "Morning Sunlight",
            orderIndex = 0,
            durationMinutes = 15,
            circadianPhaseName = CircadianPhase.WAKE_UP.name,
            categoryName = TaskCategory.HEALTH.name
        )
        val peakTask = ScheduleTask(
            id = 20,
            dateIso = "2026-12-30",
            title = "Deep Career Focus",
            orderIndex = 1,
            durationMinutes = 90,
            circadianPhaseName = CircadianPhase.MORNING_PEAK.name,
            categoryName = TaskCategory.CAREER.name
        )

        val wealthSuggestions = SuggestionEngine.suggestActivities(
            scheduledTasks = listOf(wakeTask, peakTask),
            activityLogs = emptyList(),
            selectedCategories = setOf(TaskCategory.WEALTH),
            count = 3
        )

        assertEquals(3, wealthSuggestions.size)
        assertTrue(wealthSuggestions.all { it.category == TaskCategory.WEALTH })
        // Midday/Afternoon wealth tasks should chain after Deep Career Focus (id = 20)
        assertTrue(wealthSuggestions.all { it.suggestedAfterTaskId == 20L })
    }

    @Test
    fun suggestActivities_filtersBySelectedCategories() {
        val healthAndSpirituality = SuggestionEngine.suggestActivities(
            scheduledTasks = emptyList(),
            activityLogs = emptyList(),
            selectedCategories = setOf(TaskCategory.HEALTH, TaskCategory.SPIRITUALITY),
            count = 3
        )
        assertEquals(3, healthAndSpirituality.size)
        assertTrue(
            healthAndSpirituality.all {
                it.category == TaskCategory.HEALTH || it.category == TaskCategory.SPIRITUALITY
            }
        )
        assertTrue(healthAndSpirituality.all { it.suggestedAfterTaskId == null && it.suggestedAfterLabel == "After: Wake Up" })
    }

    @Test
    fun formatDuration_formatsMinutesAndHoursCleanly() {
        assertEquals("15m", ScheduleTask.formatDuration(15))
        assertEquals("1h", ScheduleTask.formatDuration(60))
        assertEquals("1h 30m", ScheduleTask.formatDuration(90))
    }
}
