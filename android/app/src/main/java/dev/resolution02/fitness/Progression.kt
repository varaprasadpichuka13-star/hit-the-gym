package dev.resolution02.fitness

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal fun Journal.previousTask(target: Task, date: LocalDate): Task? =
    sessions.asSequence().filter { it.date < date }
        .sortedByDescending(Workout::date)
        .mapNotNull { workout ->
            workout.tasks.firstOrNull { it.id == target.id && (it.skipped || it.logs.isNotEmpty()) }
                ?.let { if (workout.phase == Phase.Stopped) it.copy(skipped = true) else it }
        }.firstOrNull()

internal fun Task.canSuggestIncrease(previous: Task): Boolean =
    exercise.loaded && id == previous.id && sets == previous.sets && high == previous.high &&
        perSide == previous.perSide && !previous.skipped && previous.done &&
        previous.logs.map(Attempt::kg).distinct().singleOrNull() != null &&
        previous.logs.all { it.count >= high && it.controlled && it.effort != Effort.Hard }

internal fun GymProgram.dayFor(day: DayOfWeek, week: Int, recovered: Boolean): ProgramDay {
    require(week > 0)
    val plan = days.getValue(day)
    if (level != Experience.Beginner || !plan.session || (week >= 3 && recovered)) return plan
    return plan.copy(work = plan.work.map { it.copy(sets = 2) })
}

internal fun Workout.matchesTargets(day: ProgramDay): Boolean =
    plannedTitle == day.title && tasks.map { it.copy(logs = emptyList(), skipped = false, checked = false) } ==
        day.work.map { it.task }

// The chosen starting week is independent of old workouts and checklist marks.
internal fun Journal.beginnerWeek(date: LocalDate): Int {
    val first = beginnerStart ?: return 1
    return (1 + ChronoUnit.WEEKS.between(first, date.with(DayOfWeek.MONDAY)).toInt()).coerceAtLeast(1)
}

internal val Experience.trainingNotes get() = when (this) {
    Experience.Beginner -> "Leave 2–3 reps in reserve. Practise technique and add reps before weight. Never force failure."
    Experience.Intermediate -> "Leave 1–3 reps in reserve. Add weight gradually only after every set reaches the top target with good form. Take extra rest when needed and keep recovery days."
    Experience.Advanced -> "Leave 1–3 reps in reserve. Add weight gradually only at the top target with good form. Do fewer sets if recovery is poor. Heavy barbell lifts require rack safeties and a trained spotter."
}
