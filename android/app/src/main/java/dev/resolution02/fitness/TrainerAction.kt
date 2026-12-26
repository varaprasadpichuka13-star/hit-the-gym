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

// No free text, generated lifts, citations or arbitrary plan payloads cross this boundary.
sealed interface TrainerAction {
    data object Generate : TrainerAction
    data class Replace(val index: Int, val exercise: String?) : TrainerAction
    data object Easier : TrainerAction
    data object Home : TrainerAction
    data class Shorten(val minutes: Int) : TrainerAction
    data class Move(val to: LocalDate, val short: Boolean = false, val extraDay: Boolean = false) : TrainerAction
    data object Rest : TrainerAction
    data class Start(val tired: Boolean) : TrainerAction
    data object Pause : TrainerAction
    data object Next : TrainerAction
    data object Ready : TrainerAction
    data class Record(val count: Int, val kg: Double?, val band: String?, val feedback: Effort,
                      val controlled: Boolean) : TrainerAction
    data object Finish : TrainerAction
    data object Pain : TrainerAction
    data class Clock(val op: ClockOp) : TrainerAction
}
data class Proposal(val revision: Long, val source: LocalDate, val action: TrainerAction, val day: LocalDate)

fun Journal.options(w: Workout, at: Int): List<Exercise> {
    val t = w.tasks[at]
    if (t.logs.isNotEmpty() || t.skipped) return emptyList()
    return t.exercise.alternatives.filter { e ->
        allowed(e, w, screen) && w.tasks.none { it.id == e.id }
    }
}

fun Journal.slots(w: Workout, today: LocalDate, extraDay: Boolean = false): List<LocalDate> =
    (0L..20L).map(today::plusDays).filter { date ->
        date != w.date && (extraDay || date.dayOfWeek in screen.days) && through != null && date <= through &&
            (sessions - w).fits(date, w.split)
    }

private fun Journal.adapt(w: Workout, a: TrainerAction): Workout {
    val base = when (a) {
        TrainerAction.Home -> w.copy(site = Location.Home, gear = setOf(Gear.None))
        TrainerAction.Easier -> w.copy(light = true)
        is TrainerAction.Shorten -> {
            require(a.minutes in durations && a.minutes < w.budget)
            w.copy(budget = a.minutes)
        }
        else -> error("Unsupported edit")
    }
    val label = when (a) {
        TrainerAction.Home -> "Home without equipment"
        TrainerAction.Easier -> "Lighter session"
        else -> "Shortened to ${base.budget} min"
    }
    val revised = plan(base)
    // Only change remaining work. Never rewrite even a single recorded set.
    val kept = w.tasks.filter { it.logs.isNotEmpty() || it.skipped }.map {
        if (it.done) it else it.copy(skipped = true)
    }
    val next = revised.tasks.filter { t -> kept.none { it.exercise.pattern == t.exercise.pattern } }
    require(next.isNotEmpty())
    return revised.copy(tasks = kept + next, index = kept.size, edits = w.edits + label)
}

private fun Journal.save(w: Workout, change: String? = null) = copy(
    sessions = sessions.map { if (it.date == w.date) w else it },
    changes = if (change == null) changes else changes + "${w.date} · $change"
)

private fun Journal.end(w: Workout, phase: Phase, today: LocalDate): Journal {
    val closed = save(w.copy(phase = phase), phase.name).copy(clock = Countdown())
    // Re-evaluate dose on the same dates, keeping explicit user edits.
    return closed.copy(sessions = closed.sessions.map {
        if (it.phase == Phase.Planned && it.date > today && it.edits.isEmpty())
            closed.plan(it.copy(light = phase == Phase.Stopped))
        else it
    })
}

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
        val halted = active?.let { end(it.closeRest(clock, now), Phase.Stopped, today) } ?: this
        return halted.copy(screen = screen.copy(flags = screen.flags + (Flag.Pain to true), checked = today),
            changes = halted.changes + "$today · Pain or discomfort")
    }
    if (a == TrainerAction.Generate) return generate(p, today)
    val w = requireNotNull(on(request.source))
    if (a == TrainerAction.Finish) {
        require(w.ongoing)
        return end(w.closeRest(clock, now), when {
            w.count == 0 -> Phase.Skipped
            w.tasks.all { it.done } -> Phase.Completed
            else -> Phase.Partial
        }, today)
    }
    if (a == TrainerAction.Pause) {
        require(w.phase == Phase.Active)
        return save(w.copy(phase = Phase.Paused)).copy(clock = clock.control(ClockOp.Pause, now))
    }
    require(screen.ready(p) && signature == screen.key(p))
    require(active == null || active == w)
    if (w.phase == Phase.Planned) {
        when (a) {
            is TrainerAction.Move -> {
                require(a.to in slots(w, today, a.extraDay))
                val moved = if (a.short && w.budget > 10) adapt(w, TrainerAction.Shorten(10)) else w
                val label = "${w.date} → ${a.to}"
                return copy(sessions = (sessions - w + moved.copy(date = a.to, edits = moved.edits + label))
                    .sortedBy { it.date }, changes = changes + label)
            }
            TrainerAction.Rest -> return save(w.copy(phase = Phase.Skipped), "Rest day")
            else -> require(w.date == today)
        }
    } else require(w.ongoing && w.date == today)
    if (a is TrainerAction.Start) {
        require(w.phase == Phase.Planned || w.phase == Phase.Paused)
        require(!needsReturnCheck(today))
        val next = if (a.tired && !w.light) adapt(w, TrainerAction.Easier) else w
        return save(next.copy(phase = Phase.Active, readiness = if (a.tired) "Tired" else "Ready"))
            .copy(clock = if (w.phase == Phase.Planned) Countdown() else clock)
    }
    require(w.phase != Phase.Paused)
    if (a == TrainerAction.Ready) {
        require(w.ongoing && clock.restSince != null)
        return save(w.closeRest(clock, now)).copy(clock = Countdown(clock.seconds))
    }
    require(clock.restSince == null)
    when (a) {
        TrainerAction.Home, TrainerAction.Easier, is TrainerAction.Shorten -> {
            val revised = adapt(w, a)
            return save(revised, revised.edits.last())
        }
        is TrainerAction.Replace -> {
            require(a.index in w.tasks.indices && (!w.ongoing || a.index == w.index))
            val old = w.tasks[a.index]
            require(!old.skipped && !old.done && (a.index != 0 || a.exercise != null))
            val replacement = if (a.exercise == null) old.copy(skipped = true)
                else prescribe(w, options(w, a.index).single { it.id == a.exercise }).let {
                    it.copy(sets = minOf(it.sets, old.sets))
                }
            val label = "${old.exercise.name} → ${a.exercise?.let { library.getValue(it).name } ?: "Skipped"}"
            val changed = w.replace(a.index, replacement)
            require(changed.minutes <= w.budget || a.exercise == null || w.ongoing)
            return save(changed.copy(edits = w.edits + label), label)
        }
        else -> require(w.phase == Phase.Active)
    }
    val t = w.current
    if (a == TrainerAction.Next) {
        require(t.done || t.skipped)
        val next = w.tasks.indices.first { it > w.index && !w.tasks[it].skipped && !w.tasks[it].done }
        return save(w.copy(index = next))
    }
    require(a is TrainerAction.Record && !t.done && !t.skipped)
    require(a.count in 1..(if (t.exercise.timed) 180 else 500))
    require(a.kg == null || (t.exercise.loaded && a.kg.isFinite() && a.kg > 0 && a.kg <= 1500))
    require(a.band == null || (t.exercise.gear == Gear.Band && a.band in bands))
    val log = Attempt(a.count, a.kg, a.band, a.feedback, a.controlled, now.wall)
    val updated = w.replace(w.index, t.copy(logs = t.logs + log))
    val rest = if (t.rest > 0 && updated.tasks.any { !it.done && !it.skipped })
        Countdown(t.rest, start = now, restSince = now.wall) else Countdown()
    return save(updated).copy(clock = rest)
}
val bands = listOf("Light", "Medium", "Firm")
