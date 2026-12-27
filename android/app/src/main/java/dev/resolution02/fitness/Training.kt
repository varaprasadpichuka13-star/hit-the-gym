package dev.resolution02.fitness

import java.time.DayOfWeek
import java.time.LocalDate
import dev.resolution02.fitness.Pattern.*

enum class ActivityLevel(val label: String) {
    Starting("Inactive or returning"), Active("Regular activity"), Trained("Regular lifting with practised technique")
}
enum class Flag(val question: String) {
    Symptoms("Chest discomfort, fainting, unusual breathlessness, severe weakness or other worrying symptoms?"),
    Health("Heart, kidney or metabolic disease, another relevant diagnosis, pregnancy, postpartum or medical restrictions?"),
    Pain("Pain, injury, physical limits, recent illness or surgery?")
}

data class Screening(
    val flags: Map<Flag, Boolean> = emptyMap(),
    val activity: ActivityLevel? = null,
    val gear: Set<Gear> = emptySet(),
    val minutes: Int? = null,
    val place: Location? = null,
    val days: Set<DayOfWeek> = emptySet(),
    val emphasis: Goal? = null,
    val checked: LocalDate? = null
) {
    fun goal(p: Profile) = p.goals.singleOrNull() ?: emphasis?.takeIf { it in p.goals }
    fun places(p: Profile) = if (p.locations.any { it == Location.Anywhere || it == Location.Other })
        listOf(Location.Gym, Location.Home, Location.Outdoors) else p.locations.sorted()
    fun site(p: Profile) = places(p).let { it.singleOrNull() ?: place?.takeIf(it::contains) }
    fun available(p: Profile) = gear.filterTo(mutableSetOf()) { !it.gymOnly || site(p) == Location.Gym }
    fun warning(p: Profile): String? = when {
        flags[Flag.Symptoms] == true || flags[Flag.Pain] == true -> STOP
        true in flags.values -> "Pause training. Get individual guidance from a healthcare professional before starting or returning."
        p.age != null && p.age < 18 -> "This plan is for adults. Ask a parent or guardian and a qualified coach about supervised activity."
        else -> null
    }
    fun ready(p: Profile) = p.completed && warning(p) == null && (p.age ?: 0) >= 18 &&
        p.experience != null && activity != null && Flag.entries.all { flags[it] == false } &&
        site(p) != null && goal(p) != null && available(p).isNotEmpty() && minutes in durations &&
        p.days != null && days.isNotEmpty() && (p.days == 0 || days.size == p.days)

    // Never use body measurements to infer training load.
    fun key(p: Profile) = listOf(p.age, p.experience, p.goals.sorted(), goal(p), site(p), p.days,
        days.sorted(), available(p).sorted(), activity, minutes).joinToString("|")
}
val durations = listOf(10, 15, 20, 30, 45, 60)
enum class Split(val title: String, val moves: List<Pattern>) {
    Full("Full body", listOf(Knee, Push, Row, Hip, Pull, Brace)),
    Upper("Upper body", listOf(Push, Row, Pull, Press, Curl, Extend)),
    Lower("Lower body", listOf(Knee, Hip, Calf, Brace)),
    Pushing("Push", listOf(Push, Press, Extend)),
    Pulling("Pull", listOf(Row, Pull, Curl)),
    Legs("Legs", listOf(Knee, Hip, Calf, Brace));

    fun overlaps(other: Split) = moves.any { it in other.moves }
}
enum class Phase { Planned, Active, Paused, Completed, Partial, Skipped, Stopped }
enum class Effort(val label: String) { Easy("Too easy"), Good("Just right"), Hard("Too difficult") }
data class Attempt(val count: Int, val kg: Double?, val band: String?, val effort: Effort,
                   val controlled: Boolean, val at: Long, val restSeconds: Long? = null)
data class Task(
    val id: String, val sets: Int, val low: Int, val high: Int, val rest: Int,
    val logs: List<Attempt> = emptyList(), val skipped: Boolean = false
) {
    val exercise get() = library.getValue(id)
    val done get() = logs.size == sets
    val target get() = if (exercise.timed) "$low min" else "$sets × $low–$high reps"
    val seconds get() = if (exercise.timed) low * 60 else 45 + sets * 45 + rest * sets
    val good get() = done && logs.all { it.count >= low && it.controlled && it.effort != Effort.Hard }
    val peak get() = good && logs.all { it.count >= high && it.kg != null && it.kg == logs.first().kg }
}

data class Workout(
    val date: LocalDate, val split: Split, val level: Experience, val goal: Goal,
    val site: Location, val gear: Set<Gear>, val budget: Int, val tasks: List<Task>,
    val phase: Phase = Phase.Planned, val light: Boolean = false, val index: Int = 0,
    val edits: List<String> = emptyList(), val readiness: String? = null
) {
    val ongoing get() = phase == Phase.Active || phase == Phase.Paused
    val current get() = tasks[index]
    val count get() = tasks.sumOf { it.logs.size }
    val total get() = tasks.sumOf { it.sets }
    val minutes get() = (tasks.sumOf { it.seconds } + 59) / 60
    val title get() = if (tasks.all { it.exercise.timed }) "Easy movement" else
        (if (light) "Light · " else "") + split.title
    fun replace(at: Int, item: Task) = copy(tasks = tasks.toMutableList().apply { set(at, item) })
}

data class Journal(
    val screen: Screening = Screening(),
    val sessions: List<Workout> = emptyList(),
    val signature: String = "",
    val through: LocalDate? = null,
    val changes: List<String> = emptyList(),
    val clock: Countdown = Countdown(),
    val revision: Long = 0
) {
    val active get() = sessions.singleOrNull { it.ongoing }
    fun on(date: LocalDate) = sessions.singleOrNull { it.date == date }
    fun recent(date: LocalDate) = sessions.filter { it.date < date && it.count > 0 }.sortedByDescending { it.date }
    fun previous(id: String, date: LocalDate) = recent(date).mapNotNull { w ->
        w.tasks.firstOrNull { it.id == id && it.logs.isNotEmpty() }?.let { w to it }
    }
    fun increase(w: Workout, t: Task): Boolean {
        val last = previous(t.id, w.date).take(2)
        return !w.light && t.exercise.loaded && last.size == 2 &&
            last.all { (day, task) -> day.phase == Phase.Completed && !day.light && task.peak &&
                task.high == t.high && task.sets >= t.sets && day.goal == w.goal &&
                day.level == w.level && day.date >= w.date.minusDays(28) } &&
            last.first().second.logs.last().kg == last.last().second.logs.last().kg
    }
    fun volume(date: LocalDate): Map<String, Int> {
        val start = date.with(DayOfWeek.MONDAY)
        return sessions.filter { it.date in start..date }.flatMap { it.tasks }
            .filter { !it.exercise.timed && it.logs.isNotEmpty() }
            .groupBy { it.exercise.primary }.mapValues { (_, v) -> v.sumOf { it.logs.size } }
    }
}

fun allowed(e: Exercise, w: Workout, s: Screening) =
    e !in addedExercises && w.site in e.locations && w.gear.containsAll(e.requiredGear) &&
        e.level <= w.level && (e.level == Experience.Beginner ||
        (s.activity == ActivityLevel.Trained && !w.light && e.id != "rdl"))

private fun Journal.splitWeek(p: Profile, today: LocalDate): Map<DayOfWeek, Split> {
    val days = screen.days.sorted()
    val trained = screen.activity == ActivityLevel.Trained && p.experience != Experience.Beginner
    val history = recent(today).filter { it.phase == Phase.Completed && it.date >= today.minusDays(28) }
    val cycle = when {
        trained && p.experience == Experience.Advanced && days.size >= 5 && history.size >= 3 &&
            screen.available(p).any { it in listOf(Gear.RowMachine, Gear.Bells, Gear.Band, Gear.Pulldown) } ->
            listOf(Split.Pushing, Split.Pulling, Split.Legs)
        trained && days.size >= 4 -> listOf(Split.Upper, Split.Lower)
        else -> listOf(Split.Full)
    }
    val limit = when (cycle.size) { 1 -> if (trained) 3 else 2; 2 -> 4; else -> 6 }
    // Enumerate at most 127 weekly subsets. Check the Sunday/Monday boundary too.
    return (1 until (1 shl days.size)).mapNotNull { mask ->
        val chosen = days.filterIndexed { i, _ -> mask and (1 shl i) != 0 }
        if (chosen.size > limit) return@mapNotNull null
        val week = chosen.mapIndexed { i, day -> day to cycle[i % cycle.size] }.toMap()
        val gaps = chosen.mapIndexed { i, day ->
            val next = chosen[(i + 1) % chosen.size]
            val gap = (next.value - day.value + 6) % 7 + 1
            if (gap == 1 && week.getValue(day).overlaps(week.getValue(next))) return@mapNotNull null
            gap
        }
        week to (chosen.size * 100 - gaps.sumOf { it * it } + if (today.dayOfWeek in chosen) 1 else 0)
    }.maxBy { it.second }.first
}

fun Journal.prescribe(w: Workout, e: Exercise): Task {
    val prev = previous(e.id, w.date).firstOrNull()?.second
    val compound = e.pattern in listOf(Knee, Hip, Push, Pull, Row, Press)
    val strength = w.goal == Goal.Strength && compound && !w.light && w.level != Experience.Beginner &&
        screen.activity == ActivityLevel.Trained && e.loaded
    val low = when {
        e.timed -> if (e.pattern == Mobility) 1 else if (w.budget <= 15) 3 else 5
        strength -> if (w.level == Experience.Advanced && prev?.good == true) 5 else 6
        else -> e.range.first
    }
    val high = if (strength) 8 else if (e.timed) low else e.range.last
    val sets = when {
        e.timed || w.light || w.budget <= 15 || screen.activity == ActivityLevel.Starting ||
            (prev != null && !prev.good) -> 1
        w.level == Experience.Beginner -> if (prev?.good == true) 2 else 1
        screen.activity != ActivityLevel.Trained -> 1
        w.level == Experience.Advanced && compound && prev?.good == true -> 3
        w.goal == Goal.Muscle && prev?.good == true && compound -> 3
        else -> 2
    }
    return Task(e.id, sets, low, high, if (strength) 180 else e.rest)
}

fun Journal.plan(base: Workout): Workout {
    val previous = recent(base.date).firstOrNull()
    val returning = previous != null && previous.date < base.date.minusDays(14) &&
        sessions.none { it.date < base.date && it.date >= base.date.minusDays(14) && it.phase == Phase.Planned }
    val fatigued = previous?.tasks?.count { t -> t.logs.any { !it.controlled || it.effort == Effort.Hard || it.count < t.low } } ?: 0
    val w = base.copy(light = base.light || returning || fatigued >= 2 || previous?.phase == Phase.Stopped,
        budget = if (base.goal == Goal.Consistency) minOf(base.budget, 20) else base.budget)
    val options = exercises.filter { allowed(it, w, screen) }
    val moves = w.split.moves.toMutableList()
    val fitness = w.goal in listOf(Goal.Fitness, Goal.Lose, Goal.Consistency, Goal.Other)
    if (fitness) moves.add(if (moves.size >= 4) 4 else moves.size, Mobility)
    if (w.goal == Goal.Muscle && w.split == Split.Full && w.level != Experience.Beginner) moves.add(Curl)
    val tasks = mutableListOf<Task>()
    val warm = options.first { it.id == if (Gear.Treadmill in w.gear) "tread" else "walk" }
    tasks.add(prescribe(w, warm))
    for (move in moves) {
        val e = options.filter { it.pattern == move }.maxByOrNull {
            when {
                it.gear == Gear.Bells && it.level != Experience.Beginner && w.level == Experience.Advanced -> 4
                it.gear.gymOnly -> 3
                it.gear != Gear.None -> 2
                it.level != Experience.Beginner -> 1
                else -> 0
            }
        } ?: continue
        var t = prescribe(w, e)
        // Keep space for the other major movements before adding second or third sets.
        if (move in w.split.moves.take(4) && w.budget > 15) {
            val following = w.split.moves.take(4).dropWhile { it != move }.drop(1)
            val reserve = following.mapNotNull { pattern -> options.firstOrNull { it.pattern == pattern } }
                .sumOf { 90 + it.rest }
            while (t.sets > 1 && t.seconds + reserve + tasks.sumOf { it.seconds } > w.budget * 60)
                t = t.copy(sets = t.sets - 1)
        }
        val remaining = w.budget * 60 - tasks.sumOf { it.seconds }
        while (t.sets > 1 && t.seconds > remaining) t = t.copy(sets = t.sets - 1)
        if (t.seconds <= remaining) tasks.add(t)
    }
    if (fitness && w.goal != Goal.Consistency) {
        val more = minOf(if (w.goal == Goal.Lose) 5 else 2, w.budget - (tasks.sumOf { it.seconds } + 59) / 60)
        if (more > 0) tasks[0] = tasks[0].copy(low = tasks[0].low + more, high = tasks[0].high + more)
    }
    return w.copy(tasks = tasks)
}

fun List<Workout>.fits(date: LocalDate, split: Split) = none {
    it.date == date || (it.phase != Phase.Skipped && it.split.overlaps(split) &&
        kotlin.math.abs(it.date.toEpochDay() - date.toEpochDay()) == 1L)
}

fun Journal.needsReturnCheck(today: LocalDate): Boolean {
    val w = on(today) ?: return false
    if (w.phase != Phase.Planned || w.light) return false
    return recent(today).firstOrNull()?.date?.isBefore(today.minusDays(14)) == true
}

fun Journal.generate(p: Profile, today: LocalDate): Journal {
    require(screen.ready(p) && active == null)
    val update = signature != screen.key(p)
    if (!update && needsReturnCheck(today)) {
        val w = on(today)!!
        val lighter = plan(w.copy(light = true)).let { revised ->
            val selected = w.tasks.map { task ->
                if (task.exercise.timed || task.skipped) task
                else if (allowed(task.exercise, revised, screen)) prescribe(revised, task.exercise)
                else task.copy(skipped = true)
            }
            revised.copy(tasks = selected, edits = w.edits + "Easy return after time away")
        }
        return copy(sessions = sessions.map { if (it.date == today) lighter else it })
    }
    if (!update && through != null && through >= today.plusDays(7)) return this
    val start = if (update || through == null) today else maxOf(today, through.plusDays(1))
    val end = today.plusDays(20)
    val keep = sessions.filterNot { update && it.date >= today && it.phase == Phase.Planned }.toMutableList()
    val week = splitWeek(p, if (update) today else sessions.minOfOrNull { it.date } ?: today)
    var date = start
    while (date <= end) {
        val split = week[date.dayOfWeek]
        if (split != null && keep.fits(date, split)) {
            keep.add(plan(Workout(date, split, p.experience!!, screen.goal(p)!!, screen.site(p)!!,
                screen.available(p), screen.minutes!!, emptyList())))
        }
        date = date.plusDays(1)
    }
    return copy(sessions = keep.sortedBy { it.date }, signature = screen.key(p), through = end,
        changes = if (update) changes + "$today · Updated upcoming workouts" else changes)
}
