package dev.resolution02.fitness

enum class Step { Welcome, About, Goals, Muscles, Level, Home }
enum class Goal(val label: String) {
    Lose("Lose weight"), Muscle("Build muscle"), Strength("Gain strength"),
    Fitness("Improve fitness"), Consistency("Stay consistent"), Other("Other")
}
enum class Location { Gym, Home, Outdoors, Anywhere, Other }
enum class Experience { Beginner, Intermediate, Advanced }

enum class TargetMuscle {
    Chest, Triceps, Lats, Biceps, Shoulders, Abs, Forearms, Traps, Glutes, Quads, Hamstrings, Calves
}

internal val ages = 1..120
internal val centimeters = 30..275
internal val inchesRange = 12..108
internal val kilograms = 5..500
internal val poundsRange = 11..1103
internal const val CM_PER_INCH = 2.54
internal const val KG_PER_LB = 0.45359237

data class Profile(
    val step: Step = Step.Welcome,
    val dark: Boolean? = null,
    val profileReminderDismissed: Boolean = false,
    val age: Int? = null,
    val cm: Double? = null,
    val kg: Double? = null,
    val inches: Boolean = false,
    val pounds: Boolean = false,
    val goals: Set<Goal> = emptySet(),
    val goalText: String = "",
    val experience: Experience? = null,
    val locations: Set<Location> = emptySet(),
    val placeText: String = "",
    val days: Int? = null, // 0 means explicitly unsure, null means unanswered
    val workoutMinutes: Int? = null,
    val targets: Set<TargetMuscle> = emptySet()
) {
    val completed get() = step == Step.Home
    val showProfileReminder get() = completed && !profileReminderDismissed &&
        (locations.isEmpty() || Step.entries.any { missingFor(it).isNotEmpty() })
    val missingAnswers get() = missingFor(step)
    private fun missingFor(step: Step) = buildList {
        when (step) {
            Step.About -> {
                if (age == null || age !in ages) add("age")
                if (cm == null || cm !in centimeters.first.toDouble()..centimeters.last.toDouble()) add("height")
                // The two imperial endpoints round to 5 and 500 kg respectively.
                if (kg == null || kg !in (poundsRange.first * KG_PER_LB)..(poundsRange.last * KG_PER_LB)) add("weight")
            }
            Step.Goals -> {
                if (goals.isEmpty()) add("a goal")
            }
            Step.Muscles -> if (targets.isEmpty()) add("at least one muscle group")
            Step.Level -> if (experience == null) add("an experience level")
            Step.Welcome, Step.Home -> Unit
        }
    }

    fun advance(skip: Boolean = false): Profile {
        if (completed || (!skip && missingAnswers.isNotEmpty())) return this
        val kept = if (!skip) this else when (step) {
            Step.Welcome -> return copy(step = Step.Home)
            Step.About -> copy(age = null, cm = null, kg = null, inches = false, pounds = false)
            Step.Goals -> copy(goals = emptySet(), goalText = "")
            Step.Muscles -> copy(targets = emptySet())
            Step.Level -> copy(experience = null)
            Step.Home -> this
        }
        return kept.copy(step = Step.entries[step.ordinal + 1])
    }

    fun toggle(target: TargetMuscle) = copy(
        targets = if (target in targets) targets - target else targets + target
    )

    fun toggle(goal: Goal) = copy(
        goals = if (goal in goals) goals - goal else goals + goal,
        goalText = if (goal == Goal.Other) "" else goalText
    )
    fun toggle(place: Location): Profile {
        val next = when {
            place in locations -> locations - place
            place == Location.Anywhere -> setOf(place)
            else -> locations - Location.Anywhere + place
        }
        return copy(locations = next, placeText = if (Location.Other in next) placeText else "")
    }
}
