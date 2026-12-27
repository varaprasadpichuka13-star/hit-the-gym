package dev.resolution02.fitness

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.semantics.SemanticsActions
import androidx.lifecycle.ViewModelProvider
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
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
            ui.waitUntil(10000) { ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        } catch (error: ComposeTimeoutException) {
            throw AssertionError("Missing $text. " + ui.onRoot().printToString(), error)
        }
    }

    private fun tap(text: String) {
        waitFor(text)
        ui.onNodeWithText(text).performSemanticsAction(SemanticsActions.OnClick)
        ui.waitForIdle()
    }

    @Test fun plansAreReadableInBothThemesWithoutActivating() {
        val stores = ViewModelProvider(ui.activity)
        val profile = stores[ProfileStore::class.java]
        val journal = stores[JournalStore::class.java]
        val beginner = Profile(step = Step.Home, age = 28, days = 4, goals = setOf(Goal.Fitness),
            experience = Experience.Beginner, locations = setOf(Location.Gym))
        ui.waitUntil(10000) { ui.waitForIdle(); profile.current.value != null }
        ui.runOnIdle { profile.update(beginner) }
        ui.waitUntil(10000) { ui.waitForIdle(); journal.state.value != null }
        waitFor("View weekly plan")
        tap("View weekly plan")
        waitFor("Beginner program preview")
        val locale = ui.activity.resources.configuration.locales[0]
        fun day(day: DayOfWeek) {
            ui.onNodeWithContentDescription(day.getDisplayName(TextStyle.FULL, locale)).performClick()
                .assertIsSelected()
            ui.waitForIdle()
        }
        day(DayOfWeek.MONDAY)
        waitFor("Full Body A")
        ui.onNodeWithContentDescription("Machine chest press illustration").assertExists()
        ui.onNodeWithText("Final duration pending").assertExists()
        ui.onNodeWithText("Start workout").assertDoesNotExist()
        ui.onNodeWithText("Swap Workout Days").assertDoesNotExist()
        day(DayOfWeek.TUESDAY)
        ui.onNodeWithText("20 min").assertExists()
        ui.onAllNodesWithText("10 reps per side", substring = true).assertCountEquals(2)
        day(DayOfWeek.SUNDAY)
        ui.onNodeWithText("Rest day").assertExists()
        ui.onNodeWithText("Final duration pending").assertDoesNotExist()

        ui.runOnIdle { profile.update(beginner.copy(dark = true, experience = Experience.Intermediate)) }
        waitFor("Intermediate program preview")
        day(DayOfWeek.FRIDAY)
        ui.onNodeWithText("Lower B").assertExists()
        ui.onNodeWithText("Bulgarian split squat").assertExists()
        ui.onAllNodesWithText("Rest pending", substring = true).assertCountEquals(3)
        ui.onNodeWithText("Start workout").assertDoesNotExist()

        ui.runOnIdle { profile.update(beginner.copy(dark = true, experience = Experience.Advanced)) }
        waitFor("Advanced program preview")
        day(DayOfWeek.SATURDAY)
        ui.onNodeWithText("Legs B").assertExists()
        ui.onNodeWithText("Exercise targets pending").assertExists()
        ui.onNodeWithText("Start workout").assertDoesNotExist()
        assertTrue(journal.state.value!!.weekly.isEmpty())
        assertTrue(journal.state.value!!.sessions.isEmpty())
    }
}
