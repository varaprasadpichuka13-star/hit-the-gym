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

    private fun verify(level: Experience, count: Int, vararg expected: String) {
        val program = gymProgram(level)!!
        assertEquals(count, program.gymDays.size)
        assertEquals(DayOfWeek.entries.toSet(), program.days.keys)
        val p = profile.copy(experience = level, days = count)
        val journal = Journal(screen.copy(days = program.gymDays))
        assertFalse(journal.canActivate(p))
        assertTrue(journal.activationIssue(p)!!.contains("review"))
        assertEquals(expected.toList(), DayOfWeek.entries.map { weekday ->
            val day = program.days.getValue(weekday)
            assertNull(day.approvedTasks())
            assertEquals(day.session, day.work.isNotEmpty())
            val diary = journal.manualDay(p, monday.with(weekday))
            assertEquals(day.session, diary != null)
            (listOf(day.title) + day.work.map {
                assertSame(library.getValue(it.id), it.exercise)
                val range = if (it.low == it.high) "${it.low}" else "${it.low}-${it.high}"
                val unit = when (it.task.unitLabel) {
                    "reps per leg" -> "/leg"
                    "reps per side" -> "/side"
                    "sec" -> "s"
                    else -> ""
                }
                "${it.id}:${it.sets}x$range$unit@${it.rest}"
            }).joinToString(" ")
        })
        for (gear in program.days.values.flatMap { it.work }.flatMap { it.exercise.requiredGear }.toSet()) {
            val missing = journal.screen.copy(gear = screen.gear - gear)
            assertTrue(program.blocker(p, missing)!!.contains(gear.label))
        }
    }

    @Test fun beginnerPrescriptionsAndRecovery() {
        verify(Experience.Beginner, 3,
            "Full Body A leg:3x10@90 chest:3x10@90 lat:3x10@90 rdl:2x10@90 lateral_raise:2x12@60 curl:2x12@60 deadbug:2x8/side@60",
            "Recovery",
            "Full Body B goblet:3x10@90 incline_dumbbell_press:3x10@90 row:3x10@90 bridge:2x12@60 press:2x10@90 triceps:2x12@60 plank:2x20s@60",
            "Recovery",
            "Full Body C leg:3x12@90 floor:3x10@90 lat:3x10@90 leg_curl:2x12@60 lateral_raise:2x12@60 calf:2x15@60 deadbug:2x8/side@60",
            "Recovery", "Recovery")
    }

    @Test fun intermediatePrescriptionsAndRecovery() {
        verify(Experience.Intermediate, 4,
            "Upper Body A chest:3x8-12@120 row:3x8-12@120 lat:2x8-12@90 press:3x8-12@120 curl:2x10-12@60 triceps:2x10-12@60",
            "Lower Body A goblet:3x8-12@120 rdl:3x8-12@120 leg:3x10-12@120 calf:3x12-15@60 deadbug:2x10/side@60",
            "Recovery",
            "Upper Body B incline_dumbbell_press:3x8-12@120 chest_supported_row:3x8-12@120 lat:3x8-12@90 lateral_raise:3x12-15@60 curl:2x10-12@60 triceps:2x10-12@60",
            "Lower Body B bulgarian_split_squat:3x8-10/leg@120 leg_curl:3x10-12@90 leg_extension:2x10-15@90 bridge:3x10-12@90 calf:3x12-15@60 plank:2x30s@60",
            "Recovery", "Recovery")
    }

    @Test fun advancedPrescriptionsAndRecovery() {
        verify(Experience.Advanced, 5,
            "Push barbell_bench_press:3x5-8@180 incline_dumbbell_press:3x8-12@120 press:2x8-12@120 lateral_raise:3x12-15@60 triceps:3x10-15@60",
            "Pull pull_up:3x6-10@120 chest_supported_row:3x8-12@120 row:2x10-12@90 rear_delt_fly:3x12-15@60 curl:3x10-12@60",
            "Legs barbell_back_squat:3x5-8@180 leg:2x10-12@120 leg_curl:3x10-12@90 calf:3x12-15@60 plank:3x30-45s@60",
            "Recovery",
            "Upper Body chest:3x8-12@120 chest_supported_row:3x8-12@120 lat:3x8-12@90 lateral_raise:2x12-15@60 curl:2x10-12@60 triceps:2x10-15@60",
            "Lower Body rdl:3x6-10@180 bulgarian_split_squat:2x8-12/leg@120 leg_extension:3x10-15@90 leg_curl:2x10-12@90 calf:3x12-15@60 cable_crunch:2x12-15@60",
            "Recovery")
    }

    @Test fun progressionRequiresTimeAndRecoveryAndLeavesSnapshotsAlone() {
        val plan = gymProgram(Experience.Beginner)!!
        for (day in plan.gymDays) {
            for (week in 1..2) assertTrue(plan.dayFor(day, week, true).work.all { it.sets == 2 })
            assertTrue(plan.dayFor(day, 3, false).work.all { it.sets == 2 })
            assertEquals(listOf(3,3,3,2,2,2,2), plan.dayFor(day, 3, true).work.map { it.sets })
        }
        fun Journal.log(date: LocalDate) = applyConfirmed(profile, Proposal(revision, date,
            TrainerAction.ManualSet(0, TrainerAction.Record(10, 15.0, null, Effort.Good, true), true), date),
            date, Tick(1234, 10))
        fun choose(week: Int) = Journal(screen).applyConfirmed(profile, Proposal(0, monday,
            TrainerAction.SetBeginnerWeek(week), monday), monday, Tick(1234, 10))
        assertEquals(1, Journal(screen).beginnerWeek(monday.plusWeeks(10)))
        assertEquals(2, choose(2).beginnerWeek(monday.plusDays(6)))
        assertEquals(3, choose(2).beginnerWeek(monday.plusDays(7)))
        assertEquals(3, choose(3).manualDay(profile, monday, true)!!.current.sets)
        assertEquals(2, choose(3).manualDay(profile, monday, false)!!.current.sets)
        assertThrows(IllegalArgumentException::class.java) { choose(4) }
        val first = choose(1).log(monday)
        assertEquals(2, first.manualDay(profile, monday.plusWeeks(1), true)!!.current.sets)
        val date = monday.plusWeeks(2)
        assertEquals(2, first.manualDay(profile, date)!!.current.sets)
        val third = first.log(date)
        assertEquals(3, third.manualDay(profile, date)!!.current.sets)
        assertEquals(first.sessions.single(), third.on(monday))
        assertEquals(2, third.on(monday)!!.current.sets)
    }

    @Test fun everyAvailabilityCombinationStaysInactive() {
        for (level in Experience.entries) for (mask in 1..127) {
            val days = DayOfWeek.entries.filter { mask and (1 shl it.ordinal) != 0 }.toSet()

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

    @Test fun timingRequiresAllBlocksAndFitsTheCorrectStrengthWindow() {
        val warm = Task("walk", 1, 10, 10, 0)
        val cool = Task("walk", 1, 5, 5, 0)
        val advanced = GymBlocks(warm, null, cool, SessionTiming.Advanced)
        val standard = GymBlocks(warm.copy(low = 8, high = 8), cool, cool)
        val work = List(5) { Task("leg", 3, 10, 10, 180) }
        assertEquals(2550, work.sumOf(Task::estimatedMainSeconds))
        assertNull(standard.fit(work))
        assertEquals(7, advanced.fit(work)!!.size)
        assertNull(advanced.fit(work + work.first()))
        assertThrows(IllegalArgumentException::class.java) { GymBlocks(standard.warmUp, null, cool) }
        assertThrows(IllegalArgumentException::class.java) { GymBlocks(warm, cool, cool, SessionTiming.Advanced) }
    }

    @Test fun checksEveryEquipmentItemAndMatchingAvailabilityBeforeActivation() {
        val blocks = GymBlocks(Task("walk", 1, 8, 8, 0), Task("walk", 1, 5, 5, 0), Task("walk", 1, 5, 5, 0))
        val draft = ProgramDay("Test fixture", Split.Upper, listOf(Prescription("incline_dumbbell_press", 3, 8, 12, 120)), blocks = blocks)
        val fixture = GymProgram("test", Experience.Beginner, DayOfWeek.entries.associateWith {
            if (it in screen.days) draft else ProgramDay("Recovery")
        }, approved = true)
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

    @Test fun advancedSwapsKeepRecoveryAndSeparateOverlappingSplits() {
        val plan = gymProgram(Experience.Advanced)!!
        val journal = Journal(weekly = plan.gymDays.map { day ->
            val draft = plan.days.getValue(day)
            workout(monday.with(day), draft.split!!, draft.work.first().task)
                .copy(level = Experience.Advanced, tasks = draft.work.map { it.task })
        })
        for (scope in SwapScope.entries) {
            assertNotNull(journal.swapIssue(monday, monday.with(THURSDAY), monday, scope))
            assertNotNull(journal.swapIssue(monday, monday.with(FRIDAY), monday, scope))
            assertNull(journal.swapIssue(monday, monday.with(TUESDAY), monday, scope))
        }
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
