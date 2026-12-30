package com.dayflow.timetable

import com.dayflow.timetable.data.model.ScheduleTask
import com.dayflow.timetable.data.model.TaskCategory
import com.dayflow.timetable.domain.StreakEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class StreakEngineTest {

    @Test
    fun computeStreaks_tracksDayStreakAndIndividualTaskStreaksSeparately() {
        val today = LocalDate.of(2026, 12, 30)
        val tasks = mutableListOf<ScheduleTask>()
        var idCounter = 1L

        // 5 consecutive days of "Morning Meditation" completed (Fib 5 badge!)
        // On day -3, "Workout" was missed, so Day Streak is 3 (today, -1, -2 -> Fib 3 badge!)
        // while "Morning Meditation" task streak is 5 (Fib 5 badge!) and "Workout" task streak is 3 (Fib 3 badge!)
        for (offset in 0L..4L) {
            val date = today.minusDays(offset).toString()
            tasks.add(
                ScheduleTask(
                    id = idCounter++,
                    dateIso = date,
                    title = "Morning Meditation",
                    startMinutes = 6 * 60 + 30,
                    endMinutes = 6 * 60 + 50,
                    categoryName = TaskCategory.SPIRITUALITY.name,
                    isCompleted = true
                )
            )
            tasks.add(
                ScheduleTask(
                    id = idCounter++,
                    dateIso = date,
                    title = "Workout",
                    startMinutes = 7 * 60,
                    endMinutes = 7 * 60 + 45,
                    categoryName = TaskCategory.HEALTH.name,
                    isCompleted = offset != 3L
                )
            )
        }

        val summary = StreakEngine.computeStreaks(tasks, today)

        // Day streak: days 0, 1, 2 are 100% completed -> streak = 3 (Fib 3: Triad)
        assertEquals(3, summary.dayStreak.currentStreak)
        assertEquals(3, summary.dayStreak.bestStreak)
        assertEquals(3, summary.dayStreak.currentBadge?.milestone)
        assertEquals("Triad", summary.dayStreak.currentBadge?.title)
        assertEquals(5, summary.dayStreak.nextBadge.milestone)
        assertEquals(listOf(1, 2, 3), summary.dayStreak.unlockedBadges.map { it.milestone })

        // Task streaks separately
        val meditation = summary.taskStreaks.first { it.displayTitle == "Morning Meditation" }
        assertEquals(5, meditation.currentStreak)
        assertEquals(5, meditation.bestStreak)
        assertEquals(5, meditation.currentBadge?.milestone)
        assertEquals("High Five", meditation.currentBadge?.title)
        assertEquals(8, meditation.nextBadge.milestone)

        val workout = summary.taskStreaks.first { it.displayTitle == "Workout" }
        assertEquals(3, workout.currentStreak)
        assertEquals(3, workout.bestStreak)
        assertEquals(3, workout.currentBadge?.milestone)
        assertEquals(5, workout.nextBadge.milestone)
    }

    @Test
    fun fibonacciBadges_progressThroughFibonacciSequence() {
        assertNull(StreakEngine.badgeForStreak(0))
        assertEquals(1, StreakEngine.badgeForStreak(1)?.milestone)
        assertEquals(2, StreakEngine.badgeForStreak(2)?.milestone)
        assertEquals(3, StreakEngine.badgeForStreak(4)?.milestone)
        assertEquals(5, StreakEngine.badgeForStreak(7)?.milestone)
        assertEquals(8, StreakEngine.badgeForStreak(8)?.milestone)
        assertEquals(13, StreakEngine.badgeForStreak(20)?.milestone)
        assertEquals(21, StreakEngine.badgeForStreak(21)?.milestone)
        assertEquals(34, StreakEngine.nextBadgeForStreak(21).milestone)
    }
}
