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
    val coolDown: Task
) {
    init {
        require(warmUp.exercise.timed && warmUp.low == 8)
        require(conditioning == null || conditioning.exercise.timed && conditioning.low == 5)
        require(coolDown.exercise.timed && coolDown.low == 5)
    }

    fun fit(main: List<Task>): List<Task>? {
        // Keep rest between sets. Reserve a minute per movement for equipment and setup.
        val mainSeconds = main.sumOf(Task::estimatedMainSeconds)
        if (mainSeconds > 42 * 60) return null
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
    rest: Int? = library.getValue(id).rest
) = Prescription(id, sets, low, high, rest, perSide)

private fun timed(id: String, minutes: Int) = Prescription(id, 1, minutes, minutes, 0)
private fun gym(title: String, split: Split, vararg work: Prescription, pending: String? = null) =
    ProgramDay(title, split, work.toList(), pending)
private fun pending(title: String) = ProgramDay(title, pending = "Exercise targets pending")
private val rest = ProgramDay("Rest day")

internal fun gymProgram(level: Experience?): GymProgram? = when (level) {
    Experience.Beginner -> notionBeginnerProgram
    Experience.Intermediate -> notionIntermediateProgram
    Experience.Advanced -> notionAdvancedProgram
    null -> null
}

private val beginnerProgram = GymProgram("beginner-v1", linkedMapOf(
    MONDAY to gym("Full Body A", Split.Full, reps("chest", 2, 10), reps("leg", 2, 12),
        reps("row", 2, 10), reps("bridge", 2, 12), reps("calf", 2, 12)),
    TUESDAY to gym("Cardio + Core", Split.CardioCore, timed("tread", 20),
        reps("deadbug", 2, 10, perSide = true), reps("heel", 2, 10, perSide = true),
        pending = "Mobility exercise and duration pending"),
    WEDNESDAY to gym("Full Body B", Split.Full, reps("squat", 2, 10), reps("lat", 2, 10),
        reps("wall", 2, 12), reps("bridge", 2, 12), reps("press", 1, 10)),
    THURSDAY to pending("Active Recovery"),
    FRIDAY to gym("Full Body C", Split.Full, reps("leg", 2, 10), reps("chest", 2, 10),
        reps("row", 2, 10), reps("curl", 2, 12), reps("calf", 2, 12)),
    SATURDAY to pending("Light Cardio + Mobility"),
    SUNDAY to rest
))

private val intermediateProgram = GymProgram("intermediate-v1", linkedMapOf(
    MONDAY to gym("Upper A", Split.Upper, reps("floor", 3, 8, 12), reps("row", 3, 8, 12),
        reps("press", 2, 8, 12), reps("curl", 2, 10, 12), reps("triceps", 2, 10, 12)),
    TUESDAY to gym("Lower A", Split.Lower, reps("goblet", 3, 8, 12), reps("rdl", 3, 8, 12),
        reps("leg", 2, 10, 12), reps("calf", 3, 12, 15)),
    WEDNESDAY to pending("Recovery"),
    THURSDAY to gym("Upper B", Split.Upper, reps("chest", 3, 8, 12), reps("bent", 3, 8, 12),
        reps("lat", 3, 8, 12), reps("lateral_raise", 2, 12, 15, rest = null), reps("triceps", 2, 10, 12)),
    FRIDAY to gym("Lower B", Split.Lower, reps("bulgarian_split_squat", 3, 8, 10, perSide = true, rest = null),
        reps("leg_curl", 3, 10, 12, rest = null), reps("leg_extension", 2, 10, 15, rest = null), reps("bridge", 3, 10, 12),
        reps("calf", 2, 12, 15)),
    SATURDAY to pending("Cardio + Core"),
    SUNDAY to rest
))

private val advancedProgram = GymProgram("advanced-v1", linkedMapOf(
    MONDAY to pending("Push"), TUESDAY to pending("Pull"), WEDNESDAY to pending("Legs A"),
    THURSDAY to pending("Recovery"), FRIDAY to pending("Upper Body"), SATURDAY to pending("Legs B"),
    SUNDAY to rest
))

internal fun Journal.activationIssue(p: Profile): String? = screen.warning(p) ?:
    gymProgram(p.experience)?.blocker(p, screen)

internal fun Journal.canActivate(p: Profile) =
    screen.ready(p) && gymProgram(p.experience)?.let { it.blocker(p, screen) == null } == true
