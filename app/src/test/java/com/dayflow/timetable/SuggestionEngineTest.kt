package com.dayflow.timetable

import com.dayflow.timetable.data.model.ActivityLog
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
                startMinutes = 9 * 60,
                endMinutes = 11 * 60,
                categoryName = TaskCategory.CAREER.name
            ),
            ScheduleTask(
                id = 2,
                dateIso = "2026-12-30",
                title = "Morning Brisk Walk",
                startMinutes = 7 * 60 + 30,
                endMinutes = 8 * 60,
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
            nowMinutes = 10 * 60,
            refreshSeed = 0,
            count = 3
        )

        assertEquals(3, suggestions.size)
        assertFalse(suggestions.any { it.title.contains("Walk", ignoreCase = true) })
        assertFalse(suggestions.any { it.id == "mindful_breathing" })
        assertEquals(3, suggestions.map { it.id }.toSet().size)
    }

    @Test
    fun suggestActivities_placesSlotsOutsideBusyBlocks() {
        val scheduled = listOf(
            ScheduleTask(
                id = 1,
                dateIso = "2026-12-30",
                title = "Morning Block",
                startMinutes = 9 * 60,
                endMinutes = 12 * 60,
                categoryName = TaskCategory.CAREER.name
            )
        )

        val suggestions = SuggestionEngine.suggestActivities(
            scheduledTasks = scheduled,
            activityLogs = emptyList(),
            nowMinutes = 9 * 60,
            count = 3
        )

        assertEquals(3, suggestions.size)
        suggestions.forEach { s ->
            assertTrue(
                "Expected suggested start (${s.suggestedStartMinutes}) >= 12:00",
                s.suggestedStartMinutes >= 12 * 60
            )
            assertTrue(s.suggestedEndMinutes > s.suggestedStartMinutes)
        }
    }

    @Test
    fun formatMinutes_formats12HourTimeCorrectly() {
        assertEquals("12:00 AM", ScheduleTask.formatMinutes(0))
        assertEquals("9:05 AM", ScheduleTask.formatMinutes(9 * 60 + 5))
        assertEquals("12:30 PM", ScheduleTask.formatMinutes(12 * 60 + 30))
        assertEquals("5:45 PM", ScheduleTask.formatMinutes(17 * 60 + 45))
    }

    @Test
    fun suggestActivities_filtersBySelectedCategories() {
        val wealthOnly = SuggestionEngine.suggestActivities(
            scheduledTasks = emptyList(),
            activityLogs = emptyList(),
            nowMinutes = 10 * 60,
            selectedCategories = setOf(TaskCategory.WEALTH),
            count = 3
        )
        assertEquals(3, wealthOnly.size)
        assertTrue(wealthOnly.all { it.category == TaskCategory.WEALTH })

        val healthAndSpirituality = SuggestionEngine.suggestActivities(
            scheduledTasks = emptyList(),
            activityLogs = emptyList(),
            nowMinutes = 10 * 60,
            selectedCategories = setOf(TaskCategory.HEALTH, TaskCategory.SPIRITUALITY),
            count = 3
        )
        assertEquals(3, healthAndSpirituality.size)
        assertTrue(
            healthAndSpirituality.all {
                it.category == TaskCategory.HEALTH || it.category == TaskCategory.SPIRITUALITY
            }
        )
    }
}
