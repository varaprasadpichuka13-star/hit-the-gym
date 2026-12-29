package dev.resolution02.fitness

import java.time.DayOfWeek
import java.time.DayOfWeek.*
import java.time.LocalDate

internal const val GYM_TARGET_MINUTES = 60

internal data class Prescription(
    val id: String, val sets: Int, val low: Int, val high: Int,
    val rest: Int?, val perSide: Boolean = false
) {
    val exercise get() = library.getValue(id)
    val task get() = rest?.let { Task(id, sets, low, high, it, perSide = perSide) }
    val instructions get() = Task(id, sets, low, high, rest ?: 0, perSide = perSide).target +
        when {
            rest == null -> " · Rest pending"
            rest > 0 -> " · Rest ${rest}s"
            else -> ""
        }
}

internal data class GymBlocks(
    val warmUp: Task,
    val conditioning: Task?,
    val coolDown: Task,
    val mainBudgetMinutes: Int = 42
) {
    init {
        require(warmUp.exercise.timed && warmUp.low in 8..10)
        require(conditioning == null || conditioning.exercise.timed && conditioning.low == 5)
        require(coolDown.exercise.timed && coolDown.low == 5)
        require(mainBudgetMinutes in 42..45)
    }

    fun fit(main: List<Task>): List<Task>? {
        // Keep rest between sets. Reserve a minute per movement for equipment and setup.
        val mainSeconds = main.sumOf(Task::estimatedMainSeconds)
        if (mainSeconds > mainBudgetMinutes * 60) return null
        return listOf(warmUp.copy(block = SessionBlock.WarmUp)) + main + listOfNotNull(
            conditioning?.copy(block = SessionBlock.Conditioning), coolDown.copy(block = SessionBlock.CoolDown)
        )
    }
}

internal data class ProgramDay(
    val title: String,
    val split: Split? = null,
    val work: List<Prescription> = emptyList(),
    val pending: String? = null,
    val blocks: GymBlocks? = null
) {
    val session get() = split != null
    fun approvedTasks(): List<Task>? {
        if (!session || pending != null || work.isEmpty()) return null
        val main = work.map { it.task ?: return null }
        return blocks?.fit(main)
    }
}

internal data class GymProgram(
    val id: String,
    val days: Map<DayOfWeek, ProgramDay>,
    val approved: Boolean = false
) {
    val gymDays get() = days.filterValues(ProgramDay::session).keys

    fun blocker(p: Profile, screen: Screening): String? = when {
        !approved -> when (p.experience) {
            Experience.Advanced -> "Advanced is awaiting its approved exercise prescription."
            else -> "This program is awaiting complete workout prescriptions."
        }
        p.days !in 3..6 || p.days != gymDays.size || screen.days != gymDays || screen.site(p) != Location.Gym ->
            "This availability has no approved gym schedule."
        (screen.time(p) ?: 0) < GYM_TARGET_MINUTES -> "This program needs a 60-minute gym window."
        days.values.any { it.pending != null || it.session && it.approvedTasks() == null } ->
            "The approved workout does not fit its session blocks."
        days.values.flatMap { it.approvedTasks().orEmpty() }.any {
            !screen.available(p).containsAll(it.exercise.requiredGear)
        } -> "Your saved equipment does not cover this program."
        days.values.flatMap { it.approvedTasks().orEmpty() }.any {
            it.id == "rdl" || it.exercise.level != Experience.Beginner && screen.activity != ActivityLevel.Trained
        } -> "This program needs its exercise technique requirements confirmed."
        else -> null
    }

    fun workouts(p: Profile, screen: Screening, today: LocalDate): List<Workout> {
        if (!screen.ready(p) || blocker(p, screen) != null) return emptyList()
        return days.mapNotNull { (day, plan) ->
            val tasks = plan.approvedTasks() ?: return@mapNotNull null
            Workout(today.with(MONDAY).plusDays(day.value - 1L), requireNotNull(plan.split),
                requireNotNull(p.experience), requireNotNull(screen.goal(p)), Location.Gym,
                screen.available(p), GYM_TARGET_MINUTES, tasks, plannedTitle = plan.title, estimated = true)
        }
    }
}

private fun reps(
    id: String, sets: Int, low: Int, high: Int = low, perSide: Boolean = false,
    rest: Int = library.getValue(id).rest
) = Prescription(id, sets, low, high, rest, perSide)

private const val REVIEW_PENDING = "Exercise-specific preparation and professional review pending"

private val standardBlocks = GymBlocks(
    warmUp = Task("walk", 1, 8, 8, 0),
    conditioning = Task("walk", 1, 5, 5, 0),
    coolDown = Task("walk", 1, 5, 5, 0),
    mainBudgetMinutes = 42
)

private val advancedBlocks = GymBlocks(
    warmUp = Task("walk", 1, 10, 10, 0),
    conditioning = null,
    coolDown = Task("walk", 1, 5, 5, 0),
    mainBudgetMinutes = 45
)

private fun gym(
    title: String,
    split: Split,
    vararg work: Prescription,
    blocks: GymBlocks = standardBlocks
) = ProgramDay(title, split, work.toList(), REVIEW_PENDING, blocks)

private fun recovery() = ProgramDay("Recovery")

internal fun gymProgram(level: Experience?): GymProgram? = when (level) {
    Experience.Beginner -> beginnerProgram
    Experience.Intermediate -> intermediateProgram
    Experience.Advanced -> advancedProgram
    null -> null
}

// Schedules and prescriptions mirror the approved Hit the Gym Notion plan.
// They remain preview-only until exercise-specific preparation and professional review are complete.
private val beginnerProgram = GymProgram("beginner-v2", linkedMapOf(
    MONDAY to gym("Full Body", Split.Full,
        reps("leg", 3, 10, rest = 90),
        reps("chest", 3, 10, rest = 90),
        reps("lat", 3, 10, rest = 90),
        reps("rdl", 2, 10, rest = 90),
        reps("lateral_raise", 2, 12, rest = 60),
        reps("curl", 2, 12, rest = 60),
        reps("deadbug", 2, 8, perSide = true, rest = 60)
    ),
    TUESDAY to recovery(),
    WEDNESDAY to gym("Full Body", Split.Full,
        reps("goblet", 3, 10, rest = 90),
        reps("incline_dumbbell_press", 3, 10, rest = 90),
        reps("row", 3, 10, rest = 90),
        reps("bridge", 2, 12, rest = 60),
        reps("press", 2, 10, rest = 90),
        reps("triceps", 2, 12, rest = 60),
        reps("plank", 2, 20, rest = 60)
    ),
    THURSDAY to recovery(),
    FRIDAY to gym("Full Body", Split.Full,
        reps("leg", 3, 12, rest = 90),
        reps("floor", 3, 10, rest = 90),
        reps("lat", 3, 10, rest = 90),
        reps("leg_curl", 2, 12, rest = 60),
        reps("lateral_raise", 2, 12, rest = 60),
        reps("calf", 2, 15, rest = 60),
        reps("deadbug", 2, 8, perSide = true, rest = 60)
    ),
    SATURDAY to recovery(),
    SUNDAY to recovery()
))

private val intermediateProgram = GymProgram("intermediate-v2", linkedMapOf(
    MONDAY to gym("Upper Body", Split.Upper,
        reps("chest", 3, 8, 12, rest = 120),
        reps("row", 3, 8, 12, rest = 120),
        reps("lat", 2, 8, 12, rest = 90),
        reps("press", 3, 8, 12, rest = 120),
        reps("curl", 2, 10, 12, rest = 60),
        reps("triceps", 2, 10, 12, rest = 60)
    ),
    TUESDAY to gym("Lower Body", Split.Lower,
        reps("goblet", 3, 8, 12, rest = 120),
        reps("rdl", 3, 8, 12, rest = 120),
        reps("leg", 3, 10, 12, rest = 120),
        reps("calf", 3, 12, 15, rest = 60),
        reps("deadbug", 2, 10, perSide = true, rest = 60)
    ),
    WEDNESDAY to recovery(),
    THURSDAY to gym("Upper Body", Split.Upper,
        reps("incline_dumbbell_press", 3, 8, 12, rest = 120),
        reps("chest_supported_row", 3, 8, 12, rest = 120),
        reps("lat", 3, 8, 12, rest = 90),
        reps("lateral_raise", 3, 12, 15, rest = 60),
        reps("curl", 2, 10, 12, rest = 60),
        reps("triceps", 2, 10, 12, rest = 60)
    ),
    FRIDAY to gym("Lower Body", Split.Lower,
        reps("bulgarian_split_squat", 3, 8, 10, perSide = true, rest = 120),
        reps("leg_curl", 3, 10, 12, rest = 90),
        reps("leg_extension", 2, 10, 15, rest = 90),
        reps("bridge", 3, 10, 12, rest = 90),
        reps("calf", 3, 12, 15, rest = 60),
        reps("plank", 2, 30, rest = 60)
    ),
    SATURDAY to recovery(),
    SUNDAY to recovery()
))

private val advancedProgram = GymProgram("advanced-v2", linkedMapOf(
    MONDAY to gym("Push", Split.Pushing,
        reps("barbell_bench_press", 3, 5, 8, rest = 180),
        reps("incline_dumbbell_press", 3, 8, 12, rest = 120),
        reps("press", 2, 8, 12, rest = 120),
        reps("lateral_raise", 3, 12, 15, rest = 60),
        reps("triceps", 3, 10, 15, rest = 60),
        blocks = advancedBlocks
    ),
    TUESDAY to gym("Pull", Split.Pulling,
        reps("pull_up", 3, 6, 10, rest = 120),
        reps("chest_supported_row", 3, 8, 12, rest = 120),
        reps("row", 2, 10, 12, rest = 90),
        reps("rear_delt_fly", 3, 12, 15, rest = 60),
        reps("curl", 3, 10, 12, rest = 60),
        blocks = advancedBlocks
    ),
    WEDNESDAY to gym("Legs", Split.Legs,
        reps("barbell_back_squat", 3, 5, 8, rest = 180),
        reps("leg", 2, 10, 12, rest = 120),
        reps("leg_curl", 3, 10, 12, rest = 90),
        reps("calf", 3, 12, 15, rest = 60),
        reps("plank", 3, 30, 45, rest = 60),
        blocks = advancedBlocks
    ),
    THURSDAY to recovery(),
    FRIDAY to gym("Upper Body", Split.Upper,
        reps("chest", 3, 8, 12, rest = 120),
        reps("chest_supported_row", 3, 8, 12, rest = 120),
        reps("lat", 3, 8, 12, rest = 90),
        reps("lateral_raise", 2, 12, 15, rest = 60),
        reps("curl", 2, 10, 12, rest = 60),
        reps("triceps", 2, 10, 15, rest = 60),
        blocks = advancedBlocks
    ),
    SATURDAY to gym("Lower Body", Split.Lower,
        reps("rdl", 3, 6, 10, rest = 180),
        reps("bulgarian_split_squat", 2, 8, 12, perSide = true, rest = 120),
        reps("leg_extension", 3, 10, 15, rest = 90),
        reps("leg_curl", 2, 10, 12, rest = 90),
        reps("calf", 3, 12, 15, rest = 60),
        reps("cable_crunch", 2, 12, 15, rest = 60),
        blocks = advancedBlocks
    ),
    SUNDAY to recovery()
))

internal fun Journal.activationIssue(p: Profile): String? = screen.warning(p) ?:
    gymProgram(p.experience)?.blocker(p, screen)

internal fun Journal.canActivate(p: Profile) =
    screen.ready(p) && gymProgram(p.experience)?.let { it.blocker(p, screen) == null } == true
