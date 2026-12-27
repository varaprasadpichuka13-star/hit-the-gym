package dev.resolution02.fitness

import org.junit.Assert.*
import org.junit.Test

class CategoryTest {
    @Test fun coverageAndPreviews() {
        val images = Category.entries.map { it.image } + exercises.map { exerciseImage(it.id) }
        assertEquals(36, images.distinct().size)
        assertEquals(35, exercises.size)
        assertFalse(0 in images)
        assertEquals(Category.entries, Category.muscles + Category.equipment)
        exercises.forEach { e ->
            assertTrue(e.setup, e.preparation.size in 3..5)
            assertFalse(e.setup.contains("Ask staff"))
            if (e in addedExercises) assertNull(exerciseStill(e.id)) else assertNotNull(exerciseStill(e.id))
            assertTrue(e.mistakes.isNotEmpty())
            assertTrue(e.mistakes.all { it.mistake.isNotBlank() && it.correction.isNotBlank() })
            val muscles = e.musclesWorked()
            assertTrue(muscles.any { it.primary })
            if (e.id !in setOf("leg", "calf")) assertTrue(muscles.any { !it.primary })
            assertEquals(muscles.size, muscles.distinctBy { it.muscle }.size)
            assertTrue(muscles.all { it.function.isNotBlank() && it.muscle.location.isNotBlank() })
            assertTrue(e.name, e.steps.isNotBlank())
            assertEquals(e.name, 1, Category.muscles.count { it.matches(e) })
            assertTrue(e in findExercises(e.name))
        }
        Category.entries.forEach { group ->
            val matches = exercises.filter(group.matches)
            assertTrue(group.name, matches.isNotEmpty())
        }
    }

    @Test fun dedicatedMusclePicturesAndGuideContent() {
        val pictures = Muscle.entries.map { it.picture }
        assertEquals(pictures.size, pictures.distinct().size)
        assertEquals(Muscle.entries.toSet(), exercises.flatMap { it.musclesWorked() }.map { it.muscle }.toSet())
        exercises.forEach { e ->
            assertFalse(exerciseImage(e.id) in pictures || exerciseStill(e.id) in pictures)
            assertFalse(e.setup.contains("Get help on your first try"))
            assertTrue(e.references.isNotEmpty())
            assertTrue(e.safety.contains("Stop for pain"))
        }
        assertEquals(listOf(Muscle.Lats, Muscle.Rhomboids, Muscle.Middle, Muscle.Biceps, Muscle.Rear),
            library.getValue("row").musclesWorked().map { it.muscle })
        assertTrue(library.getValue("lat").steps.contains("in front of your face"))
        assertTrue(library.getValue("tread").setup.contains("safety key"))
    }

    @Test fun searchUsesExistingEquipmentAndNames() {
        assertEquals(listOf("row", "lat", "cable_crunch"), findExercises(" CABLES ").map { it.id })
        assertEquals(listOf("wall", "knees"), findExercises("push up").map { it.id })
        assertEquals(exercises.filter { it.gear == Gear.Bells }, findExercises("dumbbell"))
        assertTrue(findExercises("unknown").isEmpty())
    }
}
