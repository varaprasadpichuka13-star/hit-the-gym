package dev.resolution02.fitness

import java.time.DayOfWeek
import java.time.DayOfWeek.*
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class WeeklyStructureTest {
    private val monday = LocalDate.of(2026, 12, 28)
    private val profile = Profile(step = Step.Home, age = 30, days = 4, experience = Experience.Beginner,
        goals = setOf(Goal.Strength), locations = setOf(Location.Gym))
    private val screen = Screening(Flag.entries.associateWith { false }, ActivityLevel.Trained,
        Gear.entries.toSet() - Gear.None, 60, days = setOf(MONDAY, TUESDAY, WEDNESDAY, FRIDAY))

    private fun targets(level: Experience, day: DayOfWeek) =
        gymProgram(level)!!.days.getValue(day).work.joinToString(" ") {
            "${it.id}:${it.sets}x${it.low}" + (if (it.high != it.low) "-${it.high}" else "") + (if (it.perSide) "/side" else "")
        }

    @Test fun beginnerPrescriptionsAndRecovery() {
        val level = Experience.Beginner
        assertEquals("chest:2x10 leg:2x12 row:2x10 bridge:2x12 calf:2x12", targets(level, MONDAY))
        assertEquals("tread:1x20 deadbug:2x10/side heel:2x10/side", targets(level, TUESDAY))
        assertEquals("squat:2x10 lat:2x10 wall:2x12 bridge:2x12 press:1x10", targets(level, WEDNESDAY))
        assertEquals("leg:2x10 chest:2x10 row:2x10 curl:2x12 calf:2x12", targets(level, FRIDAY))
        val days = gymProgram(level)!!.days
        assertNotNull(days.getValue(TUESDAY).pending)
        assertEquals(listOf("Active Recovery", "Light Cardio + Mobility", "Rest day"),
            listOf(THURSDAY, SATURDAY, SUNDAY).map { days.getValue(it).title })
        assertTrue(days.values.all { it.approvedTasks() == null })
    }

    @Test fun intermediatePrescriptionsAndRecovery() {
        val level = Experience.Intermediate
        assertEquals("floor:3x8-12 row:3x8-12 press:2x8-12 curl:2x10-12 triceps:2x10-12", targets(level, MONDAY))
        assertEquals("goblet:3x8-12 rdl:3x8-12 leg:2x10-12 calf:3x12-15", targets(level, TUESDAY))
        assertEquals("chest:3x8-12 bent:3x8-12 lat:3x8-12 lateral_raise:2x12-15 triceps:2x10-12", targets(level, THURSDAY))
        assertEquals("bulgarian_split_squat:3x8-10/side leg_curl:3x10-12 leg_extension:2x10-15 bridge:3x10-12 calf:2x12-15",
            targets(level, FRIDAY))
        val days = gymProgram(level)!!.days
        assertEquals("Recovery", days.getValue(WEDNESDAY).title)
        assertNotNull(days.getValue(SATURDAY).pending)
        assertNull(days.getValue(FRIDAY).work.first().rest)
    }

    @Test fun advancedAndEveryAvailabilityCombinationStayInactive() {
        val advanced = gymProgram(Experience.Advanced)!!
        assertEquals(listOf("Push", "Pull", "Legs A", "Recovery", "Upper Body", "Legs B", "Rest day"), advanced.days.values.map { it.title })
        assertTrue(advanced.days.values.all { it.work.isEmpty() })
        for (level in Experience.entries) for (mask in 1..127) {
            val days = DayOfWeek.entries.filter { mask and (1 shl it.ordinal) != 0 }.toSet()
            if (days.size !in 3..6) continue
            val p = profile.copy(days = days.size, experience = level)
            val journal = Journal(screen.copy(days = days))
            assertTrue(journal.screen.ready(p))
            assertFalse(journal.canActivate(p))
            assertNotNull(journal.activationIssue(p))
            assertThrows(IllegalArgumentException::class.java) { journal.generate(p, monday) }
        }
    }

    @Test fun timingIncludesTransitionsRestAndBothSidesWithoutPadding() {
        val blocks = GymBlocks(Task("walk", 1, 8, 8, 0), Task("walk", 1, 5, 5, 0), Task("walk", 1, 5, 5, 0))
        val lift = Task("leg", 3, 8, 12, 120, perSide = true)
        assertEquals(60 + 3 * 12 * 6 + 2 * 120, lift.estimatedMainSeconds)
        assertNull(blocks.fit(List(6) { lift }))
        val tasks = requireNotNull(blocks.fit(listOf(lift)))
        assertEquals(listOf(SessionBlock.WarmUp, null, SessionBlock.Conditioning, SessionBlock.CoolDown), tasks.map { it.block })
        assertEquals(27, workout(monday, Split.Lower, lift).copy(tasks = tasks, estimated = true).minutes)
    }

    @Test fun checksEveryEquipmentItemAndMatchingAvailabilityBeforeActivation() {
        val blocks = GymBlocks(Task("walk", 1, 8, 8, 0), null, Task("walk", 1, 5, 5, 0))
        val draft = ProgramDay("Test fixture", Split.Upper, listOf(Prescription("incline_dumbbell_press", 3, 8, 12, 120)), blocks = blocks)
        val fixture = GymProgram("test", screen.days.associateWith { draft }, approved = true)
        assertNull(fixture.blocker(profile, screen))
        assertNotNull(fixture.blocker(profile, screen.copy(gear = setOf(Gear.Bells))))
        assertNotNull(fixture.blocker(profile, screen.copy(minutes = 30)))
        assertNotNull(fixture.blocker(profile.copy(days = 3), screen))
        assertNotNull(fixture.blocker(profile.copy(locations = setOf(Location.Home)), screen))
        assertNull(fixture.copy(approved = false).workouts(profile, screen, monday).firstOrNull())
    }

    private fun workout(date: LocalDate, split: Split, task: Task) =
        Workout(date, split, Experience.Intermediate, Goal.Strength, Location.Gym, screen.gear, 60, listOf(task))

    @Test fun swapLifetimeAndCompletedHistoryPreserveWholeWorkouts() {
        val a = workout(monday, Split.Upper, Task("row", 3, 8, 12, 90))
        val b = workout(monday.plusDays(4), Split.Lower, Task("leg", 2, 10, 12, 120))
        val completed = a.copy(date = monday.minusDays(5), phase = Phase.Completed,
            tasks = listOf(a.current.copy(logs = List(3) { Attempt(12, 20.0, null, Effort.Good, true, it.toLong()) })))
        val original = Journal(sessions = listOf(completed), weekly = listOf(a, b))
        val once = original.swap(a.date, b.date, monday, SwapScope.ThisWeek)
        assertEquals(b.tasks, once.on(a.date)!!.tasks)
        assertEquals(a.tasks, once.on(b.date)!!.tasks)
        assertEquals(a.tasks, once.on(a.date.plusWeeks(1))!!.tasks)
        assertEquals(completed, once.on(completed.date))
        val recurring = original.swap(a.date, b.date, monday, SwapScope.EveryWeek)
        assertEquals(b.tasks, recurring.on(a.date.plusWeeks(1))!!.tasks)
        assertEquals(a.tasks, recurring.on(b.date.plusWeeks(1))!!.tasks)
        assertEquals(listOf(completed), recurring.sessions)
        assertNotNull(original.swapIssue(completed.date, a.date, monday, SwapScope.ThisWeek))
        val finishedToday = original.copy(sessions = listOf(completed.copy(date = a.date)))
        assertNotNull(finishedToday.swapIssue(a.date, b.date, monday, SwapScope.ThisWeek))
    }

    @Test fun swapsRejectAdjacentStressEvenAcrossWeeks() {
        val a = workout(monday, Split.Lower, Task("leg", 2, 10, 12, 120))
        val b = workout(monday.plusDays(2), Split.Upper, Task("row", 3, 8, 12, 90))
        val c = workout(monday.plusDays(6), Split.Upper, Task("floor", 2, 8, 12, 90))
        val journal = Journal(weekly = listOf(a, b, c))
        assertNotNull(journal.swapIssue(a.date, b.date, monday, SwapScope.ThisWeek))
        assertNotNull(journal.swapIssue(a.date, b.date, monday, SwapScope.EveryWeek))
    }
}
