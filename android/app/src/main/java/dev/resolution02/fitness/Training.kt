package dev.resolution02.fitness

import java.time.DayOfWeek
import java.time.LocalDate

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
    fun time(p: Profile) = p.workoutMinutes ?: minutes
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
        site(p) != null && goal(p) != null && available(p).isNotEmpty() && time(p) in durations &&
        p.days != null && days.isNotEmpty() && (p.days == 0 || days.size == p.days)

    // Never use body measurements to infer training load.
    fun key(p: Profile) = listOf(p.age, p.experience, p.goals.sorted(), goal(p), site(p), p.days,
        days.sorted(), available(p).sorted(), activity, time(p)).joinToString("|")
}
val durations = listOf(10, 15, 20, 30, 45, 60)
enum class Split(val title: String) {
    Full("Full body"), Upper("Upper body"), Lower("Lower body"), Pushing("Push"),
    Pulling("Pull"), Legs("Legs"), Recovery("Easy movement"), CardioCore("Cardio + Core")
}
enum class SessionBlock(val label: String) {
    WarmUp("Warm-up"), Conditioning("Conditioning"), CoolDown("Cool-down")
}
enum class Phase { Planned, Active, Paused, Completed, Partial, Skipped, Stopped }
enum class Effort(val label: String) { Easy("Too easy"), Good("Just right"), Hard("Too difficult") }
data class Attempt(val count: Int, val kg: Double?, val band: String?, val effort: Effort,
                   val controlled: Boolean, val at: Long, val restSeconds: Long? = null)
data class Task(
    val id: String, val sets: Int, val low: Int, val high: Int, val rest: Int,
    val logs: List<Attempt> = emptyList(), val skipped: Boolean = false, val checked: Boolean = false,
    val perSide: Boolean = false, val block: SessionBlock? = null
) {
    val exercise get() = library.getValue(id)
    val done get() = logs.size == sets
    val complete get() = checked || done
    val unitLabel get() = when {
        exercise.timed -> "min"
        id == "plank" -> "sec"
        perSide && id == "bulgarian_split_squat" -> "reps per leg"
        perSide -> "reps per side"
        else -> "reps"
    }
    val target get() = if (exercise.timed) "$low min" else
        "$sets × ${if (low == high) low.toString() else "$low–$high"} $unitLabel"
    val estimatedMainSeconds get() = 60 + if (exercise.timed) low * 60
        else sets * high * (if (id == "plank") 1 else if (perSide) 6 else 3) + (sets - 1) * rest
    val seconds get() = if (exercise.timed) low * 60 else 45 + sets * 45 + rest * sets
    val instructions get() = if (rest == 0) target else "$target · Rest ${rest}s"
}

data class Workout(
    val date: LocalDate, val split: Split, val level: Experience, val goal: Goal,
    val site: Location, val gear: Set<Gear>, val budget: Int, val tasks: List<Task>,
    val phase: Phase = Phase.Planned, val light: Boolean = false, val index: Int = 0,
    val edits: List<String> = emptyList(), val readiness: String? = null,
    val plannedTitle: String? = null, val estimated: Boolean = false, val manual: Boolean = false
) {
    val ongoing get() = phase == Phase.Active || phase == Phase.Paused
    val current get() = tasks[index]
    val count get() = tasks.sumOf { it.logs.size }
    val total get() = tasks.sumOf { it.sets }
    val minutes get() = (tasks.sumOf { task ->
        when {
            !estimated -> task.seconds
            task.block != null -> task.low * 60
            else -> task.estimatedMainSeconds
        }
    } + 59) / 60
    val title get() = plannedTitle ?: if (tasks.all { it.exercise.timed }) "Easy movement" else
        (if (light) "Light · " else "") + split.title
    fun replace(at: Int, item: Task) = copy(tasks = tasks.toMutableList().apply { set(at, item) })
}

data class Journal(
    val screen: Screening = Screening(),
    val sessions: List<Workout> = emptyList(),
    val signature: String = "",
    val changes: List<String> = emptyList(),
    val clock: Countdown = Countdown(),
    val revision: Long = 0,
    val weekly: List<Workout> = emptyList(),
    val alternate: Boolean = false,
    val beginnerStart: LocalDate? = null
) {
    val active get() = sessions.singleOrNull { it.ongoing }
    fun matches(p: Profile) = weekly.isNotEmpty() && weekly.all { it.level == p.experience } &&
        canActivate(p) && signature == programSignature(p)

    internal fun compatibleWorkout(p: Profile, workout: Workout): Boolean {
        val equipment = screen.available(p)
        return workout.level == p.experience && workout.site == screen.site(p) &&
            workout.tasks.all { equipment.containsAll(it.exercise.requiredGear) }
    }

    // Dated logs and one-week swaps take priority over the repeating template.
    fun on(date: LocalDate): Workout? = sessions.singleOrNull { it.date == date }
        ?: weekly.firstOrNull { it.date.dayOfWeek == date.dayOfWeek }?.copy(date = date)
    fun recent(date: LocalDate) = sessions.filter { it.date < date && it.count > 0 }.sortedByDescending { it.date }
    fun previous(id: String, date: LocalDate) = recent(date).mapNotNull { w ->
        w.tasks.firstOrNull { it.id == id && it.logs.isNotEmpty() }?.let { w to it }
    }
}

private fun Journal.programSignature(p: Profile) =
    "${gymProgram(p.experience)?.id}|${screen.key(p)}"

fun Journal.generate(p: Profile, today: LocalDate): Journal {
    require(canActivate(p) && active == null)
    if (matches(p)) return this
    val program = requireNotNull(gymProgram(p.experience))
    return copy(signature = programSignature(p), weekly = program.workouts(p, screen, today),
        changes = changes + "$today · Saved approved weekly plan")
}

val Workout.hasProgress get() = phase != Phase.Planned ||
    tasks.any { it.checked || it.skipped || it.logs.isNotEmpty() }
