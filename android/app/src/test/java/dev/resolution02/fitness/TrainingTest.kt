package dev.resolution02.fitness

import java.time.LocalDate
import java.time.DayOfWeek.*
import org.junit.Assert.*
import org.junit.Test

class TrainingTest {
    private val day = LocalDate.of(2026, 12, 28)
    private val p = Profile(step = Step.Home, age = 28, experience = Experience.Beginner,
        goals = setOf(Goal.Muscle), locations = setOf(Location.Gym), days = 2)
    private val s = Screening(Flag.entries.associateWith { false }, ActivityLevel.Active,
        Gear.entries.toSet() - Gear.None, 45, days = setOf(MONDAY, THURSDAY))
    private val now = Tick(100000, 5000)
    private fun Journal.doIt(a: TrainerAction, profile: Profile = p, from: LocalDate = day,
                             today: LocalDate = day, wall: Long = now.wall) =
        applyConfirmed(profile, Proposal(revision, from, a, today), today, Tick(wall, now.elapsed))
    private fun beginner() = Journal(s).generate(p, day)
    private fun record(n: Int = 12, load: Double? = null) =
        TrainerAction.Record(n, load, null, Effort.Good, true)

    @Test fun gymBeginner() {
        val j = beginner()
        val w = j.on(day)!!
        assertEquals(listOf("tread","leg","chest","row","bridge","lat","heel"), w.tasks.map { it.id })
        assertTrue(w.tasks.drop(1).all { it.sets == 1 && it.rest in 90..120 })
        assertEquals(8, w.tasks[1].low)
        assertEquals(12, w.tasks[1].high)
        assertTrue(w.minutes <= 45)
        assertSame(j, j.generate(p, day))
        assertEquals(6, j.sessions.size)
    }

    @Test fun noEquipmentAndShort() {
        val j = Journal(s.copy(gear = setOf(Gear.None))).generate(p, day)
        assertTrue(j.sessions.all { w -> w.tasks.all { it.exercise.gear == Gear.None } })
        assertEquals(listOf("walk","squat","knees","bridge","heel"), j.on(day)!!.tasks.map { it.id })
        val home = beginner().doIt(TrainerAction.Home).doIt(TrainerAction.Shorten(10)).on(day)!!
        assertEquals(Location.Home, home.site)
        assertTrue(home.minutes <= 10 && home.tasks.size in 2..4)
        assertTrue(home.tasks.drop(1).all { it.sets == 1 && it.rest >= 90 && it.exercise.gear == Gear.None })
    }

    @Test fun everyWeeklyAvailabilityLeavesNoviceRecovery() {
        for (mask in 1..127) {
            val days = values().filter { mask and (1 shl it.ordinal) != 0 }.toSet()
            val j = Journal(s.copy(days = days)).generate(p.copy(days = days.size), day)
            assertTrue(j.sessions.all { it.date.dayOfWeek in days && it.split == Split.Full })
            assertTrue(j.sessions.zipWithNext().all { (a,b) -> b.date > a.date.plusDays(1) })
            val count = j.sessions.count { it.date < day.plusWeeks(1) }
            assertTrue(count in 1..2)
            if (days.size == 1) assertEquals(1, count)
            if (days.size == 7) assertEquals(2, count)
        }
    }

    @Test fun screeningIsFailClosed() {
        for (flag in Flag.entries) {
            assertFalse(s.copy(flags = s.flags - flag).ready(p))
            assertFalse(s.copy(flags = s.flags + (flag to true)).ready(p))
        }
        listOf(p.copy(age = null), p.copy(age = 17), p.copy(experience = null), p.copy(days = null),
            p.copy(goals = emptySet()), p.copy(locations = emptySet())).forEach {
            assertThrows(IllegalArgumentException::class.java) { Journal(s).generate(it, day) }
        }
        assertFalse(s.copy(gear = emptySet()).ready(p))
        assertFalse(s.copy(activity = null).ready(p))
        assertTrue(s.ready(p.copy(cm = null, kg = null)))
        assertFalse(s.ready(p.copy(goals = setOf(Goal.Strength, Goal.Fitness))))
        val stopped = beginner().doIt(TrainerAction.Start(false)).doIt(record(5)).doIt(TrainerAction.Pain)
        assertEquals(Phase.Stopped, stopped.on(day)!!.phase)
        assertFalse(stopped.screen.ready(p))
        assertEquals(STOP, stopped.screen.warning(p))
        assertTrue(stopped.sessions.drop(1).all { it.light })
        assertEquals(1, stopped.on(day)!!.count)
        assertThrows(IllegalArgumentException::class.java) { stopped.doIt(TrainerAction.Next) }
    }

    private fun success(w: Workout, load: Double = 10.0): Workout =
        w.copy(phase = Phase.Completed, tasks = w.tasks.map { t -> t.copy(logs = List(t.sets) {
            Attempt(t.high, load.takeIf { t.exercise.loaded }, null, Effort.Good, true, now.wall)
        }) })

    @Test fun levelsChangeSplitAndSelection() {
        val four = s.copy(activity = ActivityLevel.Trained, days = setOf(MONDAY,TUESDAY,THURSDAY,FRIDAY))
        val inter = p.copy(days = 4, experience = Experience.Intermediate, goals = setOf(Goal.Strength))
        val middle = Journal(four).generate(inter, day)
        assertEquals(listOf(Split.Upper, Split.Lower, Split.Upper, Split.Lower), middle.sessions.take(4).map { it.split })
        val chest = middle.sessions.first().tasks[1]
        assertEquals(2, chest.sets)
        assertEquals(180, chest.rest)
        assertEquals(6, chest.low)
        val levels = Experience.entries.map { level ->
            Journal(four).generate(inter.copy(experience = level), day).sessions.first()
        }
        assertEquals(3, levels.map { w -> w.tasks.map { it.id to it.sets } }.distinct().size)
        val trained = middle.sessions.take(3).map { success(it.copy(date = it.date.minusWeeks(1))) }
        val advanced = Journal(four.copy(days = values().toSet()), trained)
            .generate(inter.copy(days = 7, experience = Experience.Advanced), day)
        assertEquals(listOf(Split.Pushing, Split.Pulling, Split.Legs),
            advanced.sessions.filter { it.date >= day }.take(3).map { it.split })
        assertEquals(6, advanced.sessions.count { it.date in day..day.plusDays(6) })
        assertTrue(advanced.sessions.flatMap { it.tasks }.none { it.id == "rdl" })
    }

    @Test fun missedMoveConflictAndStaleRequests() {
        val j = Journal(s.copy(days = values().toSet())).generate(p.copy(days = 7), day)
        val profile = p.copy(days = 7)
        val tomorrow = day.plusDays(1)
        val target = j.slots(j.on(day)!!, tomorrow).first()
        val moved = j.doIt(TrainerAction.Move(target, true), profile, day, tomorrow)
        assertNull(moved.on(day))
        assertTrue(moved.on(target)!!.minutes <= 10)
        assertEquals(j.sessions.size, moved.sessions.size)
        assertThrows(IllegalArgumentException::class.java) {
            j.doIt(TrainerAction.Move(j.sessions[1].date), profile)
        }
        assertThrows(IllegalArgumentException::class.java) {
            j.applyConfirmed(profile, Proposal(7, day, TrainerAction.Rest, day), day, now)
        }
        assertEquals(Phase.Skipped, j.doIt(TrainerAction.Rest, profile, day, tomorrow).on(day)!!.phase)
    }

    @Test fun replacementIsConstrainedAndRecorded() {
        val j = beginner()
        val warm = j.doIt(TrainerAction.Replace(0, "walk"))
        assertEquals("walk", warm.on(day)!!.tasks.first().id)
        assertThrows(IllegalArgumentException::class.java) { j.doIt(TrainerAction.Replace(0, null)) }
        val next = j.doIt(TrainerAction.Replace(1, "chair"))
        assertEquals("chair", next.on(day)!!.tasks[1].id)
        assertEquals(1, next.on(day)!!.edits.size)
        for (id in listOf("invented","chest","goblet"))
            assertThrows(NoSuchElementException::class.java) { j.doIt(TrainerAction.Replace(1, id)) }
        assertTrue(j.doIt(TrainerAction.Replace(2, null)).on(day)!!.tasks[2].skipped)
    }

    @Test fun timerAndExplicitCompletion() {
        val j = beginner().doIt(TrainerAction.Start(false)).doIt(record(5)).doIt(TrainerAction.Next)
            .doIt(record(11, 7.5))
        assertEquals(120, j.clock.seconds)
        assertEquals(115000L, j.clock.remaining(Tick(200000,10000)))
        assertThrows(IllegalArgumentException::class.java) { j.doIt(TrainerAction.Next) }
        val paused = j.doIt(TrainerAction.Pause)
        assertEquals(120000L, paused.clock.remaining(Tick(999999,99999)))
        val resume = paused.doIt(TrainerAction.Start(false))
        val next = resume.doIt(TrainerAction.Ready, wall = 230000).doIt(TrainerAction.Next)
        assertEquals(130L, next.active!!.tasks[1].logs.single().restSeconds)
        val partial = next.doIt(TrainerAction.Finish)
        assertEquals(Phase.Partial, partial.on(day)!!.phase)
        assertEquals(2, partial.on(day)!!.count)
        assertEquals(1, partial.volume(day)["Quadriceps"])
        val t = Countdown().control(ClockOp.Start, now).control(ClockOp.More, now)
        assertEquals(105000L, t.remaining(now))
        assertEquals(0L, t.remaining(Tick(500000,500000)))
        assertNull(t.control(ClockOp.Reset, now).start)
    }

    @Test fun profileChangesPreserveHistory() {
        val old = beginner().doIt(TrainerAction.Start(false)).doIt(record(4)).doIt(TrainerAction.Finish)
        val updated = old.generate(p.copy(goals = setOf(Goal.Fitness), experience = Experience.Advanced), day)
        assertEquals(old.on(day), updated.on(day))
        assertEquals(Experience.Advanced, updated.sessions[1].level)
        assertEquals(Goal.Fitness, updated.sessions[1].goal)
        assertTrue(updated.sessions[1].tasks.any { it.id == "roll" })
    }

    @Test fun increaseNeedsTwoComparableSuccessfulExposures() {
        val base = beginner().on(day)!!
        val first = success(base.copy(date = day.minusWeeks(1)))
        val second = success(base.copy(date = day.minusDays(3)))
        val t = base.tasks[1]
        fun can(vararg past: Workout) = Journal(s, past.toList()).increase(base, t)
        assertFalse(can(first))
        assertTrue(can(first, second))
        assertFalse(can(first, success(second, 11.0)))
        assertFalse(can(first, second.copy(light = true)))
        val last = second.tasks[1].logs.single()
        for (bad in listOf(last.copy(count = 9), last.copy(controlled = false), last.copy(effort = Effort.Hard)))
            assertFalse(can(first, second.replace(1, t.copy(logs = listOf(bad)))))
    }

    @Test fun oneOffDayRequiresAvailabilityAndRecovery() {
        val j = beginner()
        val extra = day.plusDays(1)
        assertThrows(IllegalArgumentException::class.java) { j.doIt(TrainerAction.Move(extra)) }
        val moved = j.doIt(TrainerAction.Move(extra, extraDay = true))
        assertEquals(s.days, moved.screen.days)
        assertEquals(j.on(day)!!.tasks, moved.on(extra)!!.tasks)
        assertThrows(IllegalArgumentException::class.java) {
            j.doIt(TrainerAction.Move(day.plusDays(2), extraDay = true))
        }
    }

    @Test fun preserveMajorMovementsInModerateTimeBudget() {
        val medium = p.copy(experience = Experience.Intermediate)
        val j = Journal(s.copy(activity = ActivityLevel.Trained, minutes = 30)).generate(medium, day)
        val w = j.on(day)!!
        assertTrue(w.minutes <= 30)
        assertEquals(listOf(Pattern.Knee, Pattern.Push, Pattern.Row, Pattern.Hip),
            w.tasks.drop(1).take(4).map { it.exercise.pattern })
        val gap = Journal(s, listOf(success(w.copy(date = day.minusDays(21)))))
        assertTrue(gap.generate(medium, day).on(day)!!.light)
    }

    @Test fun noDuplicateLogsAndNoInventedLoad() {
        val j = beginner().doIt(TrainerAction.Start(false))
        assertThrows(IllegalArgumentException::class.java) { j.doIt(record(0)) }
        assertThrows(IllegalArgumentException::class.java) { j.doIt(record(5, 10.0)) }
        val logged = j.doIt(record(5))
        assertThrows(IllegalArgumentException::class.java) { logged.doIt(record(5)) }
        val current = logged.doIt(TrainerAction.Next)
        assertThrows(IllegalArgumentException::class.java) { current.doIt(record(10, Double.NaN)) }
        val home = current.doIt(TrainerAction.Home)
        assertEquals(logged.active!!.current, home.active!!.tasks.first())
        assertEquals(1, home.active!!.count)
    }

    @Test fun libraryContentAndLinks() {
        assertEquals(exercises.size, library.size)
        exercises.forEach {
            assertTrue(it.references.values.all { url -> url.startsWith("https://") })
            assertTrue(it.steps.isNotBlank() && it.setup.isNotBlank() && it.mistakes.isNotEmpty())
            assertNull(it.demo)
            assertTrue(it.alternatives.all { other -> other.pattern == it.pattern && other.id != it.id })
        }
    }
}
