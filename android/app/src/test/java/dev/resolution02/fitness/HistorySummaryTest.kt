package dev.resolution02.fitness

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class HistorySummaryTest {
    private val today = LocalDate.of(2026, 12, 27)
    private val walk = Task("walk", 1, 5, 5, 0)
    private val squat = Task("squat", 2, 8, 12, 120)
    private fun session(offset: Long, vararg tasks: Task, phase: Phase = Phase.Planned) =
        Workout(today.plusDays(offset), Split.Full, Experience.Beginner, Goal.Fitness,
            Location.Home, setOf(Gear.None), 45, tasks.toList(), phase)
    private fun logged(amount: Int) = Attempt(amount, null, null, Effort.Good, true, 42)

    @Test fun noActivityFromSchedulesSkippedOrUnloggedSessions() {
        val stats = HistorySummary(listOf(session(-4, walk), session(-3, walk, phase = Phase.Skipped),
            session(-2, squat, phase = Phase.Stopped), session(0, walk, phase = Phase.Active),
            session(1, walk.copy(checked = true))), today)
        assertTrue(stats.days.isEmpty())
        assertEquals(0, stats.completed)
        assertEquals("0", stats.minutesLabel)
    }

    @Test fun checklistOnlyNeverClaimsPlannedMinutes() {
        val stats = HistorySummary(listOf(session(0, walk.copy(checked = true), squat),
            session(-1, walk.copy(checked = true), squat.copy(checked = true))), today)
        assertEquals(1, stats.completed)
        assertEquals(2, stats.days.size)
        assertEquals("—", stats.minutesLabel)
    }

    @Test fun actualTimedEntriesAndDistinctDatesAcrossMonths() {
        val checked = session(-5, squat.copy(checked = true))
        val stats = HistorySummary(listOf(checked, checked,
            session(-40, walk.copy(logs = listOf(logged(7))), phase = Phase.Completed),
            session(-2, squat.copy(logs = listOf(logged(12))), phase = Phase.Partial),
            session(0, walk.copy(logs = listOf(logged(3))), squat, phase = Phase.Stopped)), today)
        assertEquals(2, stats.completed)
        assertEquals(4, stats.days.size)
        assertEquals("10", stats.minutesLabel)
    }
}
