package dev.resolution02.fitness

import java.time.LocalDate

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
