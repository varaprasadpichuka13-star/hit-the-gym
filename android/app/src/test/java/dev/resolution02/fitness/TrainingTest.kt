package dev.resolution02.fitness

import java.time.LocalDate
import java.time.DayOfWeek.*
import org.junit.Assert.*
import org.junit.Test

class TrainingTest {
    private val day = LocalDate.of(2026, 12, 28)
    private val profile = Profile(step = Step.Home, age = 28, experience = Experience.Beginner,
        goals = setOf(Goal.Muscle), locations = setOf(Location.Gym), days = 4)
    private val screen = Screening(Flag.entries.associateWith { false }, ActivityLevel.Trained,
        Gear.entries.toSet() - Gear.None, 60, days = setOf(MONDAY, TUESDAY, WEDNESDAY, FRIDAY))
    private val now = Tick(100000, 5000)
    private val workout = Workout(day, Split.Full, Experience.Beginner, Goal.Muscle, Location.Gym,
        screen.gear, 60, listOf(Task("walk", 1, 8, 8, 0), Task("leg", 2, 8, 12, 120)))

    private fun Journal.train(action: TrainerAction, tick: Tick = now): Journal =
        applyWorkoutAction(requireNotNull(on(day)), action, tick)

    private fun Journal.submit(action: TrainerAction, from: LocalDate = day): Journal =
        applyConfirmed(profile, Proposal(revision, from, action, day), day, now)

    private fun record(n: Int, load: Double? = null) = TrainerAction.Record(n, load, null, Effort.Good, true)

    @Test fun screeningIsFailClosed() {
        assertTrue(screen.ready(profile))
        for (flag in Flag.entries) {
            assertFalse(screen.copy(flags = screen.flags - flag).ready(profile))
            assertFalse(screen.copy(flags = screen.flags + (flag to true)).ready(profile))
        }
        listOf(profile.copy(age = null), profile.copy(age = 17), profile.copy(experience = null),
            profile.copy(days = null), profile.copy(goals = emptySet()), profile.copy(locations = emptySet())
        ).forEach { assertFalse(screen.ready(it)) }
        assertFalse(screen.copy(gear = emptySet()).ready(profile))
        assertFalse(screen.copy(activity = null).ready(profile))
        val stopped = Journal(screen, weekly = listOf(workout)).train(TrainerAction.Start)
            .train(record(5)).submit(TrainerAction.Pain)
        assertEquals(Phase.Stopped, stopped.on(day)!!.phase)
        assertEquals(1, stopped.on(day)!!.count)
        assertEquals(STOP, stopped.screen.warning(profile))
        assertThrows(IllegalArgumentException::class.java) { stopped.submit(TrainerAction.Next) }
    }

    @Test fun cannotStartLegacyOrModifyStaleRequests() {
        val journal = Journal(screen, signature = screen.key(profile), weekly = listOf(workout))
        assertFalse(journal.matches(profile))
        assertThrows(IllegalArgumentException::class.java) { journal.submit(TrainerAction.Start) }
        assertThrows(IllegalArgumentException::class.java) { journal.submit(TrainerAction.Check(0, true), day.plusDays(1)) }
        assertThrows(IllegalArgumentException::class.java) {
            journal.applyConfirmed(profile, Proposal(2, day, TrainerAction.Clock(ClockOp.Start), day), day, now)
        }
    }

    @Test fun savedWorkoutCannotBypassEquipmentAndProfileSettings() {
        val incline = workout.copy(tasks = listOf(Task("incline_dumbbell_press", 2, 8, 10, 120)))
        val journal = Journal(screen)
        assertTrue(journal.compatibleWorkout(profile, incline))
        assertFalse(journal.copy(screen = screen.copy(gear = setOf(Gear.Bells))).compatibleWorkout(profile, incline))
        assertFalse(journal.compatibleWorkout(profile.copy(experience = Experience.Advanced), incline))
        assertFalse(journal.compatibleWorkout(profile.copy(locations = setOf(Location.Home)), incline))
    }

    @Test fun lowerPerformanceAndSkippedSetsAreSavedWithRestAndWeight() {
        val started = Journal(screen, weekly = listOf(workout)).train(TrainerAction.Start)
        assertThrows(IllegalArgumentException::class.java) { started.train(record(0)) }
        assertThrows(IllegalArgumentException::class.java) { started.train(record(5, 10.0)) }
        val later = started.train(record(5)).train(TrainerAction.Next)
        assertThrows(IllegalArgumentException::class.java) { later.train(record(10, Double.NaN)) }
        val logged = later.train(record(6, 7.5))
        assertEquals(120, logged.clock.seconds)
        assertEquals(115000L, logged.clock.remaining(Tick(200000, 10000)))
        assertThrows(IllegalArgumentException::class.java) { logged.train(record(8, 7.5)) }
        val paused = logged.submit(TrainerAction.Pause)
        assertEquals(120000L, paused.clock.remaining(Tick(999999, 99999)))
        val ready = paused.train(TrainerAction.Start).train(TrainerAction.Ready, Tick(230000, 5000))
        val finished = ready.train(TrainerAction.SkipSets).submit(TrainerAction.Finish)
        val saved = finished.on(day)!!
        assertEquals(Phase.Partial, saved.phase)
        assertEquals(2, saved.count)
        assertTrue(saved.tasks[1].skipped)
        assertEquals(Attempt(6, 7.5, null, Effort.Good, true, now.wall, 130), saved.tasks[1].logs.single())
        assertFalse(finished.on(day.plusWeeks(1))!!.tasks.any { it.complete || it.skipped })
    }

    @Test fun completionAndClockControlsDoNotChangeTargets() {
        val timed = workout.copy(tasks = workout.tasks.take(1))
        val journal = Journal(screen, weekly = listOf(timed)).train(TrainerAction.Start)
            .train(record(6)).submit(TrainerAction.Finish)
        assertEquals(Phase.Completed, journal.on(day)!!.phase)
        assertEquals(6, journal.on(day)!!.current.logs.single().count)
        assertEquals(8, journal.on(day)!!.current.low)
        assertEquals(105000L, Countdown().control(ClockOp.Start, now).control(ClockOp.More, now).remaining(now))
        assertEquals(0L, Countdown().control(ClockOp.Start, now).remaining(Tick(500000, 500000)))
    }

    @Test fun weightSuggestionUsesAllSetsAtTheUpperTargetWithGoodForm() {
        val target = workout.tasks[1]
        val good = Attempt(12, 30.0, null, Effort.Good, true, 1000)
        val previous = target.copy(logs = listOf(good, good))
        assertTrue(target.canSuggestIncrease(previous))
        for (bad in listOf(good.copy(count = 11), good.copy(controlled = false), good.copy(kg = null),
            good.copy(kg = 31.0), good.copy(effort = Effort.Hard))) {
            assertFalse(target.canSuggestIncrease(previous.copy(logs = listOf(good, bad))))
        }
        assertFalse(target.canSuggestIncrease(previous.copy(skipped = true)))
        assertFalse(target.canSuggestIncrease(previous.copy(logs = listOf(good))))
        assertFalse(target.canSuggestIncrease(previous.copy(perSide = true)))
        assertTrue(target.logs.isEmpty())
        val old = workout.copy(date = day.minusDays(5), tasks = listOf(previous))
        val skipped = workout.copy(date = day.minusDays(2), tasks = listOf(target.copy(skipped = true)))
        assertTrue(Journal(sessions = listOf(old, skipped)).previousTask(target, day)!!.skipped)
    }
}
