package dev.resolution02.fitness

import androidx.datastore.preferences.core.*
import java.time.DayOfWeek.*
import org.junit.Assert.*
import org.junit.Test

class ProfileTest {
    private fun restart(p: Profile) = mutablePreferencesOf().apply { writeProfile(p) }.readProfile()

    @Test fun profileReminderTracksAnswersAndDismissal() {
        val blank = Profile().advance().advance(true).advance(true).advance(true).advance(true)
        assertTrue(restart(blank).showProfileReminder)
        assertFalse(restart(blank.copy(profileReminderDismissed = true)).showProfileReminder)
        val full = blank.copy(age = 32, cm = 175.0, kg = 73.0, goals = setOf(Goal.Other),
            targets = setOf(TargetMuscle.Abs), experience = Experience.Advanced, locations = setOf(Location.Other), days = 0)
        assertFalse(restart(full).showProfileReminder)
        listOf(full.copy(age = null), full.copy(cm = null), full.copy(kg = null),
            full.copy(goals = emptySet()), full.copy(experience = null),
            full.copy(targets = emptySet()), full.copy(locations = emptySet())).forEach {
            assertTrue(restart(it).showProfileReminder)
        }
        val edited = full.copy(age = 33, days = 4, goalText = "Run", placeText = "Park")
        assertEquals(edited, restart(edited))
    }

    @Test fun blankFlow() {
        var p = Profile()
        Step.entries.forEach {
            assertEquals(it, p.step)
            p = restart(p.advance(skip = it != Step.Welcome))
        }
        assertEquals(Profile(step = Step.Home), p)
        assertTrue(p.completed)
    }

    @Test fun validateOnlyCurrentStep() {
        for (mask in 0..7) {
            val about = Profile(step = Step.About, age = 25.takeIf { mask and 4 != 0 }, cm = 170.0.takeIf { mask and 1 != 0 },
                kg = 70.0.takeIf { mask and 2 != 0 })
            val goals = Profile(step = Step.Goals, age = 25.takeIf { mask and 1 != 0 },
                goals = if (mask and 2 != 0) setOf(Goal.Other) else emptySet())
            assertEquals(if (mask == 7) Step.Goals else Step.About, about.advance().step)
            assertEquals(if (mask and 2 != 0) Step.Muscles else Step.Goals, goals.advance().step)
        }
        val targets = Profile(step = Step.Muscles)
        assertEquals(targets, targets.advance())
        val level = targets.toggle(TargetMuscle.Chest).advance()
        assertEquals(Step.Level, level.step)
        assertEquals(level, level.advance())
        assertNull(level.advance(true).experience)
        assertTrue(level.advance(true).completed)
    }

    @Test fun measurementAndAgeBounds() {
        val about = Profile(step = Step.About, age = 25, cm = 170.0, kg = 70.0)
        for (invalid in listOf(-1.0, 0.0, Double.NaN, Double.POSITIVE_INFINITY, 501.0)) {
            assertEquals(Step.About, about.copy(cm = invalid).advance().step)
            assertEquals(Step.About, about.copy(kg = invalid).advance().step)
        }
        for (n in listOf(11, 1103)) assertEquals(Step.Goals, about.copy(kg = n * KG_PER_LB).advance().step)
        val goals = Profile(step = Step.Goals, goals = setOf(Goal.Other), experience = Experience.Beginner)
        for (age in listOf(0, 121)) assertEquals(Step.About, about.copy(age = age).advance().step)
        for (age in listOf(1, 17, 18, 120)) assertEquals(Step.Goals, about.copy(age = age).advance().step)
        for (age in listOf(null, 17, 121)) assertNull(goals.copy(age = age).recommendation(Screening()))
        assertNull(goals.copy(age = 18).recommendation(Screening(flags = mapOf(Flag.Pain to true))))
    }

    @Test fun customAnswers() {
        val p = Profile().toggle(Goal.Other).toggle(Goal.Strength)
            .toggle(Location.Home).toggle(Location.Other).copy(goalText = "Run", placeText = "Park")
        assertEquals(p, restart(p))
        val next = restart(p.toggle(Goal.Other).toggle(Location.Other))
        assertEquals(setOf(Goal.Strength), next.goals)
        assertEquals(setOf(Location.Home), next.locations)
        assertEquals("", next.placeText)
        assertEquals("", next.goalText)
        assertEquals(setOf(Location.Anywhere), p.toggle(Location.Anywhere).locations)
    }

    @Test fun skipClearsOnlyCurrentAnswersAndRestoresProgress() {
        val p = Profile(step = Step.Goals, age = 32, cm = 175.0, kg = 73.0, inches = true,
            dark = true, goals = setOf(Goal.Other), goalText = "Run", experience = Experience.Advanced,
            targets = TargetMuscle.entries.toSet(), locations = setOf(Location.Home), days = 0, workoutMinutes = 30)
        for (step in Step.entries) assertEquals(p.copy(step = step), restart(p.copy(step = step)))
        assertEquals(p.copy(age = null, cm = null, kg = null, inches = false), restart(p.copy(step = Step.About).advance(true)))
        val next = restart(p.advance(true))
        assertEquals(p.copy(step = Step.Muscles, goals = emptySet(), goalText = ""), next)
        val level = restart(next.advance(true))
        assertEquals(next.copy(step = Step.Level, targets = emptySet()), level)
        assertEquals(level.copy(step = Step.Home, experience = null), restart(level.advance(true)))
        assertEquals(p.copy(step = Step.Home), restart(p.copy(step = Step.Welcome).advance(true)))
        assertEquals(Profile(step = Step.Home, pounds = true), restart(Profile(step = Step.Home, pounds = true)))
    }

    @Test fun legacyRoutineAndCompletedProfilesKeepTheirAnswers() {
        val old = mutablePreferencesOf(stringPreferencesKey("step") to "Routine",
            booleanPreferencesKey("dark") to true, intPreferencesKey("age") to 28,
            intPreferencesKey("days") to 4, intPreferencesKey("workout_minutes") to 45,
            stringSetPreferencesKey("places") to setOf("Gym"), stringSetPreferencesKey("goals") to setOf("Other"),
            stringPreferencesKey("goal_other") to "Run", stringPreferencesKey("experience") to "Intermediate",
            doublePreferencesKey("height_cm") to 175.26, booleanPreferencesKey("inches") to true)
        val expected = Profile(step = Step.Muscles, dark = true, age = 28, days = 4, workoutMinutes = 45,
            locations = setOf(Location.Gym), goals = setOf(Goal.Other), goalText = "Run",
            experience = Experience.Intermediate, cm = 175.26, inches = true)
        assertEquals(expected, old.readProfile())
        old[booleanPreferencesKey("complete")] = true
        assertEquals(expected.copy(step = Step.Home), restart(old.readProfile()))
    }

    @Test fun recommendationUsesPublishedWeekAndNeverWritesAvailability() {
        val p = Profile(step = Step.Home, age = 31, days = 4, targets = TargetMuscle.entries.toSet())
        val screen = Screening(days = setOf(MONDAY, TUESDAY, THURSDAY, FRIDAY))
        assertNull(p.recommendation(screen))
        assertFalse(Journal(screen).canActivate(p))
        for ((level, count) in listOf(Experience.Beginner to 3, Experience.Intermediate to 4, Experience.Advanced to 5)) {
            val changed = restart(p.copy(experience = level))
            val program = requireNotNull(changed.recommendation(screen))
            assertSame(gymProgram(level), program)
            assertEquals(count, program.gymDays.size)
            assertEquals(4, changed.days)
            assertEquals(count == 4, program.availabilityNote(changed, screen) == null)
            assertFalse(Journal(screen).canActivate(changed))
            assertNotNull(program.availabilityNote(changed.copy(days = null), screen))
            assertEquals(0, restart(changed.copy(days = 0)).days)
            assertNotNull(program.availabilityNote(changed.copy(days = count), screen.copy(days = setOf(SUNDAY))))
        }
    }

    @Test fun experienceChangesPreserveMusclePriorities() {
        val targets = setOf(TargetMuscle.Forearms, TargetMuscle.Shoulders, TargetMuscle.Chest)
        var profile = Profile(step = Step.Level, targets = targets)
        Experience.entries.forEach { level ->
            profile = restart(profile.copy(experience = level))
            assertEquals(targets, profile.targets)
        }
    }

    @Test fun targetOrderAndIsolatedPictures() {
        val pictures = listOf(R.drawable.muscle_pecs, R.drawable.muscle_triceps, R.drawable.muscle_lats,
            R.drawable.muscle_biceps, R.drawable.muscle_side_delt, R.drawable.muscle_abs, R.drawable.muscle_grip,
            R.drawable.muscle_upper_trap, R.drawable.muscle_glutes, R.drawable.muscle_quads,
            R.drawable.muscle_hamstrings, R.drawable.muscle_gastroc)
        assertEquals("Chest Triceps Lats Biceps Shoulders Abs Forearms Traps Glutes Quads Hamstrings Calves",
            TargetMuscle.entries.joinToString(" ") { it.name })
        assertEquals(pictures, TargetMuscle.entries.map { it.illustration.picture })
    }
}
