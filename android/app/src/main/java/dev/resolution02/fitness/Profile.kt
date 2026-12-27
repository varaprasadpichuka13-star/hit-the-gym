package dev.resolution02.fitness

enum class Step { Welcome, About, Goals, Routine, Home }
enum class Goal(val label: String) {
    Lose("Lose weight"), Muscle("Build muscle"), Strength("Gain strength"),
    Fitness("Improve fitness"), Consistency("Stay consistent"), Other("Other")
}
enum class Location { Gym, Home, Outdoors, Anywhere, Other }
enum class Experience { Beginner, Intermediate, Advanced }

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
    val workoutMinutes: Int? = null
) {
    val completed get() = step == Step.Home
    val showProfileReminder get() = completed && !profileReminderDismissed &&
        listOf(Step.About, Step.Goals, Step.Routine).any { missingFor(it).isNotEmpty() }
    val missingAnswers get() = missingFor(step)
    private fun missingFor(step: Step) = buildList {
        when (step) {
            Step.About -> {
                if (age == null) add("age")
                if (cm == null) add("height")
                if (kg == null) add("weight")
            }
            Step.Goals -> {
                if (goals.isEmpty()) add("a goal")
                if (experience == null) add("an experience level")
            }
            Step.Routine -> {
                if (locations.isEmpty()) add("a workout location")
                if (days == null) add("how often you’ll work out")
            }
            Step.Welcome, Step.Home -> Unit
        }
    }

    fun advance(skip: Boolean = false): Profile {
        if (completed) return this
        if (!skip && missingAnswers.isNotEmpty()) return this
        val kept = if (!skip) this else when (step) {
            Step.Welcome -> return Profile(step = Step.Home, dark = dark)
            Step.About -> copy(age = null, cm = null, kg = null, inches = false, pounds = false)
            Step.Goals -> copy(goals = emptySet(), goalText = "", experience = null)
            Step.Routine -> copy(locations = emptySet(), placeText = "", days = null, workoutMinutes = null)
            Step.Home -> this
        }
        return kept.copy(step = Step.entries[step.ordinal + 1])
    }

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
