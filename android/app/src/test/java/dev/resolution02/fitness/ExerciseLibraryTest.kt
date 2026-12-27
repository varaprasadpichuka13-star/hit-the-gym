package dev.resolution02.fitness

import org.junit.Assert.*
import org.junit.Test

class ExerciseLibraryTest {
    @Test fun originalAndNewExerciseIdsAreUnique() {
        val originals = "leg chair squat goblet chest wall knees floor row band bent lat bridge rdl heel deadbug press curl triceps calf walk tread roll".split(" ")
        assertEquals(originals, exercises.take(23).map { it.id })
        assertEquals(35, exercises.size)
        assertEquals(35, library.size)
        assertEquals(exercises.drop(23), addedExercises)
        assertTrue(addedExercises.all { exercise ->
            exercise.setup.isNotBlank() && exercise.steps.isNotBlank() &&
                exercise.mistakes.isNotEmpty() && exercise.musclesWorked().any { it.primary } &&
                exercise.alternatives.none { it.id == exercise.id } && exercise.references.isNotEmpty()
        })
    }

    @Test fun equipmentAndArtworkAreExplicit() {
        assertEquals(setOf(Gear.Bells, Gear.InclineBench), library.getValue("incline_dumbbell_press").requiredGear)
        assertTrue(library.getValue("barbell_back_squat").locations == setOf(Location.Gym))
        assertTrue(exercises.take(23).all { exerciseStill(it.id) != null })
        assertTrue(addedExercises.all { exerciseStill(it.id) == null })
        assertTrue(addedExercises.all { exerciseImage(it.id) == R.drawable.mark })
    }
}
