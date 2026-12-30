package dev.resolution02.fitness

import java.time.DayOfWeek
import java.time.DayOfWeek.*
import java.time.LocalDate

internal const val GYM_TARGET_MINUTES = 60

internal data class Prescription(
    val id: String, val sets: Int, val low: Int, val high: Int,
    val rest: Int, val perSide: Boolean = false
) {
    init {
        require(id in library && sets > 0 && low > 0 && high >= low && rest > 0)
    }
    val exercise get() = library.getValue(id)
    val task get() = Task(id, sets, low, high, rest, perSide = perSide)
    val instructions get() = task.instructions
}

internal enum class SessionTiming(val warm: Int, val strength: Int, val cardio: Int, val cool: Int) {
    Standard(8, 42, 5, 5), Advanced(10, 45, 0, 5);

    val description get() = buildString {
        append(if (this@SessionTiming == Advanced) "Warm-up and lighter sets" else "Warm-up")
        append(" $warm min · Strength with rests $strength min")
        if (cardio > 0) append(" · Light cardio $cardio min")
        append(" · Cooldown $cool min")
    }
}

internal data class GymBlocks(
    val warmUp: Task,
    val conditioning: Task?,
    val coolDown: Task,
    val timing: SessionTiming = SessionTiming.Standard
) {
    init {
        fun Task.matches(minutes: Int) = exercise.timed && sets == 1 && low == minutes && high == minutes && rest == 0
        require(warmUp.matches(timing.warm) && coolDown.matches(timing.cool))
        require(if (timing.cardio == 0) conditioning == null else conditioning?.matches(timing.cardio) == true)
    }

    fun fit(main: List<Task>): List<Task>? {
        if (main.isEmpty() || main.sumOf(Task::estimatedMainSeconds) > timing.strength * 60) return null
        return listOf(warmUp.copy(block = SessionBlock.WarmUp)) + main + listOfNotNull(
            conditioning?.copy(block = SessionBlock.Conditioning), coolDown.copy(block = SessionBlock.CoolDown)
        )
    }
}

internal data class ProgramDay(
    val title: String,
    val split: Split? = null,
    val work: List<Prescription> = emptyList(),
    val blocks: GymBlocks? = null
) {
    val session get() = split != null
    fun approvedTasks(): List<Task>? = if (session) blocks?.fit(work.map { it.task }) else null
}

internal data class GymProgram(
    val id: String,
    val level: Experience,
    val days: Map<DayOfWeek, ProgramDay>,
    val approved: Boolean = false
) {
    val gymDays get() = days.filterValues(ProgramDay::session).keys
    val timing get() = if (level == Experience.Advanced) SessionTiming.Advanced else SessionTiming.Standard

    fun blocker(p: Profile, screen: Screening): String? {
        screen.warning(p)?.let { return it }
        if (p.experience != level) return "Choose the program for your experience level."
        if (screen.site(p) != Location.Gym) return "This plan requires a gym."
        if (p.days != gymDays.size || screen.days != gymDays)
            return "This plan needs ${gymDays.size} gym days on the weekdays shown."
        if ((screen.time(p) ?: 0) < GYM_TARGET_MINUTES) return "This plan needs a 60-minute gym window."
        if (!screen.ready(p)) return "Finish the health and training checks in Fitness Profile."
        val tasks = days.values.flatMap { day -> day.approvedTasks() ?: day.work.map { it.task } }
        val missing = tasks.flatMap { it.exercise.requiredGear }.toSet() - screen.available(p)
        if (missing.isNotEmpty()) return "Missing equipment · " + missing.joinToString { it.label }
        if (screen.activity != ActivityLevel.Trained &&
            (level != Experience.Beginner || tasks.any { it.exercise.level != Experience.Beginner }))
            return "These exercises require practised lifting technique."
        if (!approved) return if (level == Experience.Advanced)
            "Warm-up, lighter sets, cooldown, exercise review and spotting checks are pending."
        else "Warm-up, light cardio, cooldown and exercise review are pending."
        if (days.keys != DayOfWeek.entries.toSet() || days.values.any {
                it.session && (it.blocks?.timing != timing || it.approvedTasks() == null)
            }) return "Session details are incomplete or exceed the time available."
        if (tasks.any { it.id == "rdl" || it.id == "barbell_bench_press" || it.id == "barbell_back_squat" })
            return "Technique and safety checks are still needed."
        return null
    }

    fun workouts(p: Profile, screen: Screening, today: LocalDate): List<Workout> {
        if (blocker(p, screen) != null) return emptyList()
        return days.mapNotNull { (day, plan) ->
            val tasks = plan.approvedTasks() ?: return@mapNotNull null
            Workout(today.with(MONDAY).plusDays(day.value - 1L), requireNotNull(plan.split),
                level, requireNotNull(screen.goal(p)), Location.Gym,
                screen.available(p), GYM_TARGET_MINUTES, tasks, plannedTitle = plan.title, estimated = true)
        }
    }
}

private fun lift(id: String, sets: Int, reps: Int, rest: Int, perSide: Boolean = false) =
    Prescription(id, sets, reps, reps, rest, perSide)
private fun lift(id: String, sets: Int, reps: IntRange, rest: Int, perSide: Boolean = false) =
    Prescription(id, sets, reps.first, reps.last, rest, perSide)
private fun gym(title: String, split: Split, vararg work: Prescription) =
    ProgramDay(title, split, work.toList())
private val recovery = ProgramDay("Recovery")

private val beginnerProgram = GymProgram("beginner-v2", Experience.Beginner, linkedMapOf(
    MONDAY to gym("Full Body A", Split.Full,
        lift("leg", 3, 10, 90), lift("chest", 3, 10, 90), lift("lat", 3, 10, 90),
        lift("rdl", 2, 10, 90), lift("lateral_raise", 2, 12, 60), lift("curl", 2, 12, 60),
        lift("deadbug", 2, 8, 60, perSide = true)),
    TUESDAY to recovery,
    WEDNESDAY to gym("Full Body B", Split.Full,
        lift("goblet", 3, 10, 90), lift("incline_dumbbell_press", 3, 10, 90), lift("row", 3, 10, 90),
        lift("bridge", 2, 12, 60), lift("press", 2, 10, 90), lift("triceps", 2, 12, 60),
        lift("plank", 2, 20, 60)),
    THURSDAY to recovery,
    FRIDAY to gym("Full Body C", Split.Full,
        lift("leg", 3, 12, 90), lift("floor", 3, 10, 90), lift("lat", 3, 10, 90),
        lift("leg_curl", 2, 12, 60), lift("lateral_raise", 2, 12, 60), lift("calf", 2, 15, 60),
        lift("deadbug", 2, 8, 60, perSide = true)),
    SATURDAY to recovery, SUNDAY to recovery
))

private val intermediateProgram = GymProgram("intermediate-v2", Experience.Intermediate, linkedMapOf(
    MONDAY to gym("Upper Body A", Split.Upper,
        lift("chest", 3, 8..12, 120), lift("row", 3, 8..12, 120), lift("lat", 2, 8..12, 90),
        lift("press", 3, 8..12, 120), lift("curl", 2, 10..12, 60), lift("triceps", 2, 10..12, 60)),
    TUESDAY to gym("Lower Body A", Split.Lower,
        lift("goblet", 3, 8..12, 120), lift("rdl", 3, 8..12, 120), lift("leg", 3, 10..12, 120),
        lift("calf", 3, 12..15, 60), lift("deadbug", 2, 10, 60, perSide = true)),
    WEDNESDAY to recovery,
    THURSDAY to gym("Upper Body B", Split.Upper,
        lift("incline_dumbbell_press", 3, 8..12, 120), lift("chest_supported_row", 3, 8..12, 120),
        lift("lat", 3, 8..12, 90), lift("lateral_raise", 3, 12..15, 60),
        lift("curl", 2, 10..12, 60), lift("triceps", 2, 10..12, 60)),
    FRIDAY to gym("Lower Body B", Split.Lower,
        lift("bulgarian_split_squat", 3, 8..10, 120, perSide = true), lift("leg_curl", 3, 10..12, 90),
        lift("leg_extension", 2, 10..15, 90), lift("bridge", 3, 10..12, 90),
        lift("calf", 3, 12..15, 60), lift("plank", 2, 30, 60)),
    SATURDAY to recovery, SUNDAY to recovery
))

private val advancedProgram = GymProgram("advanced-v2", Experience.Advanced, linkedMapOf(
    MONDAY to gym("Push", Split.Pushing,
        lift("barbell_bench_press", 3, 5..8, 180), lift("incline_dumbbell_press", 3, 8..12, 120),
        lift("press", 2, 8..12, 120), lift("lateral_raise", 3, 12..15, 60), lift("triceps", 3, 10..15, 60)),
    TUESDAY to gym("Pull", Split.Pulling,
        lift("pull_up", 3, 6..10, 120), lift("chest_supported_row", 3, 8..12, 120),
        lift("row", 2, 10..12, 90), lift("rear_delt_fly", 3, 12..15, 60), lift("curl", 3, 10..12, 60)),
    WEDNESDAY to gym("Legs", Split.Legs,
        lift("barbell_back_squat", 3, 5..8, 180), lift("leg", 2, 10..12, 120),
        lift("leg_curl", 3, 10..12, 90), lift("calf", 3, 12..15, 60), lift("plank", 3, 30..45, 60)),
    THURSDAY to recovery,
    FRIDAY to gym("Upper Body", Split.Upper,
        lift("chest", 3, 8..12, 120), lift("chest_supported_row", 3, 8..12, 120),
        lift("lat", 3, 8..12, 90), lift("lateral_raise", 2, 12..15, 60),
        lift("curl", 2, 10..12, 60), lift("triceps", 2, 10..15, 60)),
    SATURDAY to gym("Lower Body", Split.Lower,
        lift("rdl", 3, 6..10, 180), lift("bulgarian_split_squat", 2, 8..12, 120, perSide = true),
        lift("leg_extension", 3, 10..15, 90), lift("leg_curl", 2, 10..12, 90),
        lift("calf", 3, 12..15, 60), lift("cable_crunch", 2, 12..15, 60)),
    SUNDAY to recovery
))

internal fun gymProgram(level: Experience?): GymProgram? = when (level) {
    Experience.Beginner -> beginnerProgram
    Experience.Intermediate -> intermediateProgram
    Experience.Advanced -> advancedProgram
    null -> null
}

internal fun Journal.activationIssue(p: Profile): String? = screen.warning(p) ?:
    gymProgram(p.experience)?.blocker(p, screen)

internal fun Journal.canActivate(p: Profile) =
    screen.ready(p) && gymProgram(p.experience)?.let { it.blocker(p, screen) == null } == true
