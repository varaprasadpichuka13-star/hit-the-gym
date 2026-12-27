package dev.resolution02.fitness

import java.time.DayOfWeek
import java.time.LocalDate

enum class SwapScope { ThisWeek, EveryWeek }

private fun Workout.regions(): Set<Split> = when (split) {
    Split.Full -> setOf(Split.Pushing, Split.Pulling, Split.Lower)
    Split.Upper -> setOf(Split.Pushing, Split.Pulling)
    Split.Pushing, Split.Pulling -> setOf(split)
    Split.Lower, Split.Legs -> setOf(Split.Lower)
    Split.Recovery, Split.CardioCore -> emptySet()
}

private fun conflict(first: Workout?, second: Workout?) =
    first != null && second != null && first.regions().any { it in second.regions() }

internal fun Journal.swapIssue(
    first: LocalDate, second: LocalDate, today: LocalDate, scope: SwapScope
): String? {
    if (first == second || first.with(DayOfWeek.MONDAY) != second.with(DayOfWeek.MONDAY))
        return "Choose two different workout days in the same week."
    if (first < today || second < today) return "Choose today or a later workout day."
    if (active != null) return "Finish your current workout before swapping."
    val a = on(first) ?: return "Choose two scheduled workouts."
    val b = on(second) ?: return "Choose two scheduled workouts."
    if (a.hasProgress || b.hasProgress) return "A started or finished workout cannot be moved."
    if (scope == SwapScope.EveryWeek && sessions.any { it.date == first || it.date == second })
        return "Use This week only for days already changed this week."

    fun after(date: LocalDate): Workout? = when (date) {
        first -> b
        second -> a
        else -> on(date)
    }
    for (date in listOf(first.minusDays(1), first, second.minusDays(1), second)) {
        if (conflict(after(date), after(date.plusDays(1)))) return "This swap puts workouts for the same muscles on back-to-back days."
    }
    if (scope == SwapScope.EveryWeek) {
        val newWeek = swappedWeek(first.dayOfWeek, second.dayOfWeek).associateBy { it.date.dayOfWeek }
        if (DayOfWeek.entries.any { conflict(newWeek[it], newWeek[it.plus(1)]) })
            return "This swap leaves too little recovery time in the recurring week."
        // Dated overrides stay in place. Check both sides of each upcoming override.
        val changed = setOf(first.dayOfWeek, second.dayOfWeek)
        for (record in sessions.filter { it.date >= today }) {
            for (neighbor in listOf(record.date.minusDays(1), record.date.plusDays(1))) {
                if (neighbor.dayOfWeek !in changed) continue
                val workout = sessions.firstOrNull { it.date == neighbor } ?: newWeek[neighbor.dayOfWeek]
                if (conflict(record, workout)) return "This swap conflicts with a workout already saved on the calendar."
            }
        }
    }
    return null
}

private fun Journal.swappedWeek(first: DayOfWeek, second: DayOfWeek): List<Workout> {
    val a = weekly.single { it.date.dayOfWeek == first }
    val b = weekly.single { it.date.dayOfWeek == second }
    return weekly.map {
        when (it.date.dayOfWeek) {
            first -> b.copy(date = it.date)
            second -> a.copy(date = it.date)
            else -> it
        }
    }
}

internal fun Journal.swap(first: LocalDate, second: LocalDate, today: LocalDate, scope: SwapScope): Journal {
    require(swapIssue(first, second, today, scope) == null)
    val entry = "$today · Swapped $first and $second"
    if (scope == SwapScope.EveryWeek) return copy(
        weekly = swappedWeek(first.dayOfWeek, second.dayOfWeek), changes = changes + "$entry · Every week"
    )
    val a = requireNotNull(on(first))
    val b = requireNotNull(on(second))
    return copy(
        sessions = (sessions.filterNot { it.date == first || it.date == second } + listOf(
            b.copy(date = first, edits = b.edits + entry),
            a.copy(date = second, edits = a.edits + entry)
        )).sortedBy { it.date },
        changes = changes + "$entry · This week only"
    )
}
