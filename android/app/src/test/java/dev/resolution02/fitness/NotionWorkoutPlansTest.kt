package dev.resolution02.fitness

import java.time.DayOfWeek.*
import org.junit.Assert.*
import org.junit.Test

class NotionWorkoutPlansTest {
    @Test fun finalPlansHaveExactWeeklyTrainingDaysAndLibraryCoverage() {
        val beginner = notionBeginnerProgram
        val intermediate = notionIntermediateProgram
        val advanced = notionAdvancedProgram
        assertEquals(setOf(MONDAY, WEDNESDAY, FRIDAY), beginner.gymDays)
        assertEquals(setOf(MONDAY, TUESDAY, THURSDAY, FRIDAY), intermediate.gymDays)
        assertEquals(setOf(MONDAY, TUESDAY, WEDNESDAY, FRIDAY, SATURDAY), advanced.gymDays)
        listOf(beginner, intermediate, advanced).forEach { program ->
            program.days.values.flatMap { it.work }.forEach { prescription ->
                assertTrue("Missing exercise ${prescription.id}", prescription.id in library)
                assertTrue(prescription.sets > 0)
                assertTrue(prescription.low > 0)
                assertTrue(prescription.high >= prescription.low)
                assertTrue(prescription.rest >= 0)
            }
            assertFalse(program.approved)
            program.days.values.filter { it.session }.forEach {
                assertNotNull(it.pending)
                assertNull(it.approvedTasks())
            }
        }
    }

    @Test fun beginnerAndIntermediateTargetsMatchNotion() {
        fun plan(program: GymProgram, day: java.time.DayOfWeek) =
            program.days.getValue(day).work.map { "${it.id}:${it.sets}x${it.low}-${it.high}@${it.rest}" }
        assertEquals(listOf(
            "leg:3x10-10@90", "chest:3x10-10@90", "lat:3x10-10@90",
            "rdl:2x10-10@90", "lateral_raise:2x12-12@60", "curl:2x12-12@60",
            "deadbug:2x8-8@60"
        ), plan(notionBeginnerProgram, MONDAY))
        assertEquals(listOf(
            "chest:3x8-12@120", "row:3x8-12@120", "lat:2x8-12@90",
            "press:3x8-12@120", "curl:2x10-12@60", "triceps:2x10-12@60"
        ), plan(notionIntermediateProgram, MONDAY))
        assertTrue(notionBeginnerProgram.days.getValue(MONDAY).pending!!.contains("Weeks 1–2"))
    }

    @Test fun advancedSplitAndKeyTargetsMatchNotion() {
        val p = notionAdvancedProgram
        assertEquals("Push", p.days.getValue(MONDAY).title)
        assertEquals("Pull", p.days.getValue(TUESDAY).title)
        assertEquals("Legs", p.days.getValue(WEDNESDAY).title)
        assertEquals("Upper Body", p.days.getValue(FRIDAY).title)
        assertEquals("Lower Body", p.days.getValue(SATURDAY).title)
        val bench = p.days.getValue(MONDAY).work.first()
        assertEquals("barbell_bench_press", bench.id)
        assertEquals(3, bench.sets)
        assertEquals(5, bench.low)
        assertEquals(8, bench.high)
        assertEquals(180, bench.rest)
        val splitSquat = p.days.getValue(SATURDAY).work[1]
        assertTrue(splitSquat.perSide)
        assertEquals(120, splitSquat.rest)
    }
}
