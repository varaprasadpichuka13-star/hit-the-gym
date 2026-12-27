package dev.resolution02.fitness

import java.time.LocalDate

// A running clock uses elapsed real time across sleep. Fall back to wall time after reboot.
data class Tick(val wall: Long, val elapsed: Long)
data class Countdown(val seconds: Int = 90, val left: Long = seconds * 1000L,
                     val start: Tick? = null, val restSince: Long? = null) {
    fun remaining(now: Tick): Long {
        val from = start ?: return left
        val delta = if (now.elapsed >= from.elapsed) now.elapsed - from.elapsed else now.wall - from.wall
        return (left - delta.coerceAtLeast(0)).coerceAtLeast(0)
    }
    fun control(command: ClockOp, now: Tick): Countdown {
        val ms = remaining(now)
        return when (command) {
            ClockOp.Start -> copy(start = now, left = if (ms == 0L) seconds * 1000L else ms)
            ClockOp.Pause -> copy(start = null, left = ms)
            ClockOp.Reset -> copy(start = null, left = seconds * 1000L)
            ClockOp.More, ClockOp.Less -> {
                val next = (seconds + if (command == ClockOp.More) 15 else -15).coerceIn(15, 600)
                copy(seconds = next, left = (ms + (next - seconds) * 1000L).coerceAtLeast(0),
                    start = if (start == null) null else now)
            }
        }
    }
}
enum class ClockOp { Start, Pause, Reset, More, Less }

sealed interface TrainerAction {
    data object Generate : TrainerAction
    data class Check(val index: Int, val checked: Boolean) : TrainerAction
    data class Swap(val other: LocalDate, val scope: SwapScope) : TrainerAction
    data object Start : TrainerAction
    data object Pause : TrainerAction
    data object Next : TrainerAction
    data object SkipSets : TrainerAction
    data object Ready : TrainerAction
    data class Record(val count: Int, val kg: Double?, val band: String?, val feedback: Effort,
                      val controlled: Boolean) : TrainerAction
    data object Finish : TrainerAction
    data object Pain : TrainerAction
    data class Clock(val op: ClockOp) : TrainerAction
}
data class Proposal(val revision: Long, val source: LocalDate, val action: TrainerAction, val day: LocalDate)

private fun Journal.save(w: Workout, change: String? = null) = copy(
    sessions = (sessions.filterNot { it.date == w.date } + listOfNotNull(w.takeIf { it.hasProgress || it.edits.isNotEmpty() }))
        .sortedBy { it.date },
    changes = if (change == null) changes else changes + "${w.date} · $change"
)

private fun Journal.end(w: Workout, phase: Phase) =
    save(w.copy(phase = phase), phase.name).copy(clock = Countdown())

private fun Workout.closeRest(clock: Countdown, now: Tick): Workout {
    val since = clock.restSince ?: return this
    val last = current.logs.last()
    val seconds = ((now.wall - since) / 1000L).coerceAtLeast(0)
    return replace(index, current.copy(logs = current.logs.dropLast(1) + last.copy(restSeconds = seconds)))
}

fun Journal.applyConfirmed(p: Profile, request: Proposal, today: LocalDate, now: Tick): Journal {
    require(request.revision == revision && request.day == today)
    val a = request.action
    if (a is TrainerAction.Clock) {
        require(active?.phase != Phase.Paused || a.op != ClockOp.Start)
        return copy(clock = clock.control(a.op, now))
    }
    if (a == TrainerAction.Pain) {
        val halted = active?.let { end(it.closeRest(clock, now), Phase.Stopped) } ?: this
        return halted.copy(screen = screen.copy(flags = screen.flags + (Flag.Pain to true), checked = today),
            changes = halted.changes + "$today · Pain or discomfort")
    }
    if (a == TrainerAction.Generate) return generate(p, today)
    if (a is TrainerAction.Swap) {
        require(matches(p))
        require(listOf(request.source, a.other).all { date ->
            on(date)?.let { compatibleWorkout(p, it) } == true
        })
        return swap(request.source, a.other, today, a.scope)
    }
    val w = requireNotNull(on(request.source))
    if (a == TrainerAction.Finish) {
        require(w.ongoing)
        return end(w.closeRest(clock, now), when {
            w.count == 0 -> Phase.Skipped
            w.tasks.all { it.done } -> Phase.Completed
            else -> Phase.Partial
        })
    }
    if (a == TrainerAction.Pause) {
        require(w.phase == Phase.Active)
        return save(w.copy(phase = Phase.Paused)).copy(clock = clock.control(ClockOp.Pause, now))
    }
    require(matches(p) && w.date == today && compatibleWorkout(p, w))
    require(active == null || active == w)
    return applyWorkoutAction(w, a, now)
}

internal fun Journal.applyWorkoutAction(w: Workout, a: TrainerAction, now: Tick): Journal {
    if (a is TrainerAction.Check) {
        require(w.phase == Phase.Planned)
        val task = w.tasks[a.index]
        require(!task.skipped && !task.done)
        return save(w.replace(a.index, task.copy(checked = a.checked)))
    }
    if (a == TrainerAction.Start) {
        require((w.phase == Phase.Planned || w.phase == Phase.Paused) && w.tasks.none { it.checked })
        return save(w.copy(phase = Phase.Active, readiness = "Ready"))
            .copy(clock = if (w.phase == Phase.Planned) Countdown() else clock)
    }
    require(w.phase == Phase.Active)
    if (a == TrainerAction.Ready) {
        require(w.ongoing && clock.restSince != null)
        return save(w.closeRest(clock, now)).copy(clock = Countdown(clock.seconds))
    }
    require(clock.restSince == null)
    val t = w.current
    if (a == TrainerAction.Next) {
        require(t.done || t.skipped)
        val next = w.tasks.indices.first { it > w.index && !w.tasks[it].skipped && !w.tasks[it].done }
        return save(w.copy(index = next))
    }
    if (a == TrainerAction.SkipSets) {
        require(!t.done && !t.skipped)
        return save(w.replace(w.index, t.copy(skipped = true)))
    }
    require(a is TrainerAction.Record && !t.done && !t.skipped)
    require(a.count in 1..(if (t.exercise.timed) 180 else if (t.id == "plank") 600 else 500))
    require(a.kg == null || (t.exercise.loaded && a.kg.isFinite() && a.kg > 0 && a.kg <= 1500))
    require(a.band == null || (t.exercise.gear == Gear.Band && a.band in bands))
    val log = Attempt(a.count, a.kg, a.band, a.feedback, a.controlled, now.wall)
    val updated = w.replace(w.index, t.copy(logs = t.logs + log))
    val needsRest = if (w.estimated) !updated.current.done else updated.tasks.any { !it.done && !it.skipped }
    val rest = if (t.rest > 0 && needsRest)
        Countdown(t.rest, start = now, restSince = now.wall) else Countdown()
    return save(updated).copy(clock = rest)
}
val bands = listOf("Light", "Medium", "Firm")
