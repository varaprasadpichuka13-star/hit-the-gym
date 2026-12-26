package dev.resolution02.fitness

import androidx.datastore.preferences.core.mutablePreferencesOf
import org.junit.Assert.*
import org.junit.Test

class ProfileTest {
    private fun restart(p: Profile) = mutablePreferencesOf().apply { writeProfile(p) }.readProfile()

    @Test fun profileReminderTracksAllSevenAnswersAndDismissal() {
        val blank = Profile().advance().advance(true).advance(true).advance(true)
        assertTrue(restart(blank).showProfileReminder)
        assertFalse(restart(blank.copy(profileReminderDismissed = true)).showProfileReminder)
        val full = blank.copy(age = 32, cm = 175.0, kg = 73.0, goals = setOf(Goal.Other),
            experience = Experience.Advanced, locations = setOf(Location.Other), days = 0)
        assertFalse(restart(full).showProfileReminder)
        listOf(full.copy(age = null), full.copy(cm = null), full.copy(kg = null),
            full.copy(goals = emptySet()), full.copy(experience = null),
            full.copy(locations = emptySet()), full.copy(days = null)).forEach {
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

    @Test fun requireAllThreeUnlessSkipped() {
        for (mask in 0..7) {
            val p = Profile(step = Step.About, inches = true, pounds = true,
                age = 25.takeIf { mask and 1 != 0 },
                cm = 170.0.takeIf { mask and 2 != 0 },
                kg = 70.0.takeIf { mask and 4 != 0 })
            assertEquals(if (mask == 7) p.copy(step = Step.Goals) else p, p.advance())
            assertEquals(Profile(step = Step.Goals), restart(p.advance(skip = true)))
        }
    }

    @Test fun bothQuestionsRequiredUnlessSkipped() {
        for (mask in 0..3) {
            val goals = Profile(step = Step.Goals,
                goals = if (mask and 1 != 0) setOf(Goal.Other) else emptySet(),
                experience = Experience.Beginner.takeIf { mask and 2 != 0 })
            val routine = Profile(step = Step.Routine,
                locations = if (mask and 1 != 0) setOf(Location.Other) else emptySet(),
                days = 0.takeIf { mask and 2 != 0 })
            assertEquals(if (mask == 3) goals.copy(step = Step.Routine) else goals, goals.advance())
            assertEquals(if (mask == 3) routine.copy(step = Step.Home) else routine, routine.advance())
            assertEquals(Profile(step = Step.Routine), goals.advance(skip = true))
            assertEquals(Profile(step = Step.Home), routine.advance(skip = true))
        }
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

    @Test fun skipAndRestore() {
        val p = Profile(step = Step.Goals, age = 32, cm = 175.0, kg = 73.0, inches = true,
            dark = true, goals = setOf(Goal.Fitness), experience = Experience.Advanced, days = 0)
        assertEquals(p, restart(p))
        val next = restart(p.advance(true))
        assertEquals(p.copy(step = Step.Routine, goals = emptySet(), experience = null), next)
        assertNull(restart(next.advance(true)).days)
        assertEquals(0, restart(next.toggle(Location.Gym).advance()).days)
        assertEquals(Profile(step = Step.Home, dark = true), restart(p.copy(step = Step.Welcome).advance(true)))
        assertNull(restart(p.copy(step = Step.About).advance(true)).age)
    }
}
