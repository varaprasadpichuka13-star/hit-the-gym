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

    @Test fun journalRoundTripPreservesSwapAndOlderRecordDefaults() {
        val date = LocalDate.of(2026, 12, 28)
        val a = Workout(date, Split.Upper, Experience.Intermediate, Goal.Strength, Location.Gym, setOf(Gear.Bells),
            60, listOf(Task("floor", 2, 8, 12, 120)), plannedTitle = "Upper A", estimated = true)
        val b = a.copy(date = date.plusDays(4), split = Split.Lower, plannedTitle = "Lower B",
            tasks = listOf(Task("bulgarian_split_squat", 3, 8, 10, 120, perSide = true)))
        val logged = a.copy(date = date.minusWeeks(1), phase = Phase.Partial, plannedTitle = null, estimated = false,
            tasks = listOf(a.current.copy(logs = listOf(Attempt(9, 10.0, null, Effort.Good, true, 1000)), skipped = true)))
        val journal = Journal(sessions = listOf(logged), weekly = listOf(a, b))
        val swapped = journal.swap(a.date, b.date, date, SwapScope.ThisWeek)
        val restored = decode(swapped.encode())
        assertEquals(swapped, restored)
        assertEquals(logged, restored.on(logged.date))
        assertTrue(restored.on(a.date)!!.current.perSide)

        val old = org.json.JSONObject(Journal(sessions = listOf(logged)).encode())
        val record = old.getJSONArray("sessions").getJSONObject(0)
        record.remove("estimate")
        record.getJSONArray("tasks").getJSONObject(0).remove("per_side")
        assertEquals(logged, decode(old.toString()).on(logged.date))
    }
}
