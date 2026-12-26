package dev.resolution02.fitness

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.semantics.SemanticsActions
import androidx.lifecycle.ViewModelProvider
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h740dp")
class WorkoutUiTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun waitFor(text: String) {
        try {
            ui.waitUntil(5000) { ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        } catch (ex: ComposeTimeoutException) {
            throw AssertionError("Missing $text. " + ui.onRoot().printToString(), ex)
        }
    }
    private fun tap(text: String) {
        waitFor(text)
        ui.onNodeWithText(text).performSemanticsAction(SemanticsActions.OnClick)
        ui.waitForIdle()
    }

    @Test fun completeOfflineSession() {
        val date = LocalDate.now()
        val stores = ViewModelProvider(ui.activity)
        val profile = stores[ProfileStore::class.java]
        ui.waitUntil(10000) { ui.waitForIdle(); profile.current.value != null }
        val journal = stores[JournalStore::class.java]
        fun saved() {
            ui.waitUntil(10000) { ui.waitForIdle(); !journal.busy.value && journal.state.value != null }
            ui.waitForIdle()
            assertNull(journal.problem.value)
        }
        ui.runOnIdle {
            profile.update(Profile(step = Step.Home, age = 27, days = 1,
                goals = setOf(Goal.Fitness), experience = Experience.Beginner, locations = setOf(Location.Home)))
        }
        waitFor("Your first workout")
        repeat(3) { tap("No"); saved() }
        tap("Regular activity")
        saved()
        tap("10 min")
        saved()
        tap(date.dayOfWeek.name.take(3).lowercase().replaceFirstChar(Char::uppercase))
        saved()
        tap("No equipment")
        saved()
        tap("Use this plan")
        saved()
        assertNotNull(journal.state.value!!.on(date))
        tap("Bodyweight squat")
        tap("Why this exercise?")
        ui.onNodeWithText("ACSM · resistance training").assertExists()
        ui.onNodeWithContentDescription("Back").performClick()
        tap("Start workout")
        tap("Ready to train")
        saved()
        val tasks = journal.state.value!!.active!!.tasks
        assertEquals(3, tasks.size)
        tasks.forEachIndexed { i, t ->
            ui.onNode(hasSetTextAction()).performTextInput(t.low.toString())
            tap("Just right")
            if (!t.exercise.timed) tap("Good form")
            tap("Complete set")
            saved()
            if (journal.state.value!!.clock.restSince != null) {
                val snapshot = journal.state.value!!
                val recovered = JournalStore(ui.activity.application)
                ui.waitUntil(10000) { ui.waitForIdle(); recovered.state.value != null }
                assertEquals(snapshot, recovered.state.value)
                assertEquals(snapshot, decode(snapshot.encode()))
                tap("Timer")
                tap("Pause")
                saved()
                tap("+15s")
                saved()
                tap("Resume")
                saved()
                tap("Return to workout")
                tap("Ready for ${tasks[i+1].exercise.name}")
                saved()
            }
            if (i < tasks.lastIndex) {
                tap("Next exercise · ${tasks[i+1].exercise.name}")
                saved()
            }
        }
        assertEquals(Phase.Active, journal.state.value!!.active!!.phase)
        tap("Finish workout")
        tap("Cancel")
        assertNotNull(journal.state.value!!.active)
        tap("Finish workout")
        tap("Confirm")
        saved()
        waitFor("Completed")
        val completed = journal.state.value!!
        assertEquals(3, completed.on(date)!!.count)
        assertEquals(Phase.Completed, decode(completed.encode()).on(date)!!.phase)
        assertNull(completed.active)
        tap("Category")
        tap("Filters · 23 results")
        tap("Advanced")
        ui.onNodeWithText("Advanced").assertIsSelected()
        tap("Reset filters")
        tap("Today")
        tap("Workout history")
        ui.onNodeWithText("Completed").assertExists()
    }
}
