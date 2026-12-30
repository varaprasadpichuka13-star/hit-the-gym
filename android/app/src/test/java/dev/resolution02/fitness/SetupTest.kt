package dev.resolution02.fitness

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.lifecycle.ViewModelProvider
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.time.LocalDate
import java.time.DayOfWeek
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h740dp")
class SetupTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun tap(text: String) {
        ui.onNodeWithText(text).performClick()
        ui.waitForIdle()
    }

    private fun checkSetupControls() {
        ui.onNodeWithContentDescription("Dark theme").assertDoesNotExist()
        ui.onNodeWithContentDescription("Light theme").assertDoesNotExist()
        ui.onNodeWithContentDescription("Menu").assertDoesNotExist()
    }

    @Test fun fourSteps() {
        ui.waitUntil(10000) { ui.onAllNodesWithText("Get Started").fetchSemanticsNodes().isNotEmpty() }
        checkSetupControls()
        tap("Get Started")
        checkSetupControls()
        ui.onNodeWithContentDescription("Step 1 of 4").assertExists()
        ui.onNodeWithText("About You").assertIsDisplayed()
        ui.onNodeWithText("Select age").assertIsDisplayed()
        tap("Continue")
        ui.onNodeWithText("Select your age, height and weight or tap Skip.").assertIsDisplayed()
        tap("Skip")
        ui.onNodeWithContentDescription("Back").performClick()
        tap("Select age")
        tap("Cancel")
        ui.onNodeWithText("Select age").assertExists()
        tap("Select age")
        tap("Set")
        tap("ft/in")
        tap("Select height")
        tap("Set")
        ui.onNodeWithText("5 ft 7 in").assertExists()
        tap("cm")
        ui.onNodeWithText("170 cm").assertExists()
        tap("Continue")
        ui.onNodeWithText("Select your weight or tap Skip.").assertIsDisplayed()
        tap("Select weight")
        tap("Set")
        tap("lb")
        ui.onNodeWithText("154 lb").assertExists()
        tap("kg")
        ui.onNodeWithText("70 kg").assertExists()
        tap("Continue")
        checkSetupControls()
        ui.onNodeWithContentDescription("Step 2 of 4").assertExists()
        ui.onNodeWithText("Your Goals").assertIsDisplayed()
        ui.onNodeWithText("What do you want to achieve?").assertIsDisplayed()
        ui.onNodeWithText("Fitness goals").assertDoesNotExist()
        ui.onNodeWithText("Choose all that apply.").assertDoesNotExist()
        Goal.entries.forEach { ui.onNodeWithText(it.label).assertExists() }
        ui.onNodeWithText("Select age").assertDoesNotExist()
        tap("Continue")
        ui.onNodeWithText("Select a goal or tap Skip.").assertIsDisplayed()
        tap("Build muscle")
        tap("Improve fitness")
        tap("Other")
        ui.onNode(hasSetTextAction()).performScrollTo().performTextInput("Run")
        tap("Other")
        ui.onNode(hasSetTextAction()).assertDoesNotExist()
        tap("Continue")
        ui.onNodeWithContentDescription("Back").performClick()
        ui.onNodeWithText("Build muscle").assertIsSelected()
        ui.onNodeWithText("Improve fitness").assertIsSelected()
        tap("Continue")
        checkSetupControls()
        ui.onNodeWithContentDescription("Step 3 of 4").assertExists()
        ui.onNodeWithText("Target Muscle Groups").assertIsDisplayed()
        tap("Continue")
        ui.onNodeWithText("Select at least one muscle group or tap Skip.").assertIsDisplayed()
        tap("Chest")
        tap("Lats")
        tap("Chest")
        ui.onNodeWithText("Chest").assertIsOff()
        ui.onNodeWithText("Lats").assertIsOn()
        ui.onNodeWithText("Calves").performScrollTo().performClick()
        tap("Continue")
        ui.onNodeWithContentDescription("Back").performClick()
        ui.onNodeWithText("Lats").assertIsOn()
        ui.onNodeWithText("Calves").assertIsOn()
        tap("Continue")
        ui.onNodeWithContentDescription("Step 4 of 4").assertExists()
        ui.onNodeWithText("Your Experience").assertIsDisplayed()
        tap("Get Started")
        ui.onNodeWithText("Select an experience level or tap Skip.").assertIsDisplayed()
        ui.onNodeWithText("Workout days per week").assertDoesNotExist()
        for ((name, days) in listOf("BEGINNER" to 3, "INTERMEDIATE" to 4, "ADVANCED" to 5)) {
            ui.onNodeWithText(name).performScrollTo().performClick()
            ui.onNodeWithText(name).assertIsSelected().assertHeightIsAtLeast(48.dp)
            ui.onNodeWithText("Recommended · $days days/week").assertExists()
            listOf("Primary focus", "Supporting muscles", "Outside this program").forEach {
                ui.onNodeWithText(it, substring = true).assertDoesNotExist()
            }
            ui.onAllNodes(isSelected() and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
                .assertCountEquals(1)
        }
        tap("Get Started")
        ui.waitUntil(10000) { ui.onAllNodesWithText("Today").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Today").assertIsSelected()
        ui.onNodeWithContentDescription("Search").assertIsNotEnabled()
        ui.onNodeWithContentDescription("Notifications").assertIsNotEnabled()
        tap("Food")
        ui.onNodeWithContentDescription("Fitness assistant").assertIsDisplayed()
        tap("Category")
        ui.onNodeWithContentDescription("Fitness assistant").assertIsDisplayed()
        ui.onNode(hasText("Category") and isSelected()).assertIsDisplayed()
        ui.onNodeWithText("Muscle groups").assertIsDisplayed()
        ui.onNodeWithText("Equipment").assertIsDisplayed()
        tap("Chest")
        val left = ui.onNodeWithText("Machine chest press").getUnclippedBoundsInRoot()
        val right = ui.onNodeWithText("Wall push-up").getUnclippedBoundsInRoot()
        org.junit.Assert.assertEquals(left.top, right.top)
        org.junit.Assert.assertTrue(left.right < right.left)
        tap("Wall push-up")
        ui.onNodeWithContentDescription("Fitness assistant").assertIsDisplayed()
        ui.onNodeWithText("Muscles worked").assertIsDisplayed()
        ui.onNodeWithText("Beginner").assertDoesNotExist()
        ui.onNodeWithText("Difficulty").assertDoesNotExist()
        ui.onNodeWithText("Pectoralis major").performClick()
        ui.waitForIdle()
        ui.onNodeWithText(Muscle.Chest.location).assertIsDisplayed()
        ui.onNodeWithText(library.getValue("wall").musclesWorked().first().function).assertIsDisplayed()
        ui.onNodeWithContentDescription("Dismiss").performClick()
        ui.waitForIdle()
        ui.onNodeWithText("Before you start").assertExists()
        ui.onNodeWithContentDescription("Wall push-up illustration").assertIsDisplayed()
        ui.onNodeWithText("Form essentials").assertDoesNotExist()
        ui.onNodeWithText("Sources and review").assertDoesNotExist()
        ui.onNodeWithText(library.getValue("wall").steps).assertDoesNotExist()
        ui.onNodeWithText(library.getValue("wall").safety).assertExists()
        ui.onNodeWithText("Common mistakes").performScrollTo().performClick()
        library.getValue("wall").mistakes.forEach {
            ui.onNodeWithText(it.mistake).assertExists()
            ui.onNodeWithText(it.correction).assertExists()
        }
        ui.onNodeWithText("Alternative exercises").performScrollTo()
        ui.onNodeWithText("Machine chest press").performSemanticsAction(
            androidx.compose.ui.semantics.SemanticsActions.OnClick)
        ui.waitForIdle()
        ui.onNodeWithContentDescription("Machine chest press illustration").assertIsDisplayed()
        ui.onNodeWithContentDescription("Back").performClick()
        ui.onNodeWithText("Wall push-up").assertIsDisplayed()
        ui.onNodeWithContentDescription("Back").performClick()
        ui.onNodeWithText("Knee push-up").assertIsDisplayed()
        ui.onNodeWithContentDescription("Back").performClick()
        ui.onNode(hasSetTextAction()).performTextInput("cables")
        ui.onNodeWithText("Lat pulldown").assertIsDisplayed()
        ui.onNodeWithContentDescription("Clear search").performClick()
        ui.onNodeWithText("Barbells").performScrollTo().performClick()
        ui.onNodeWithText("Barbell bench press").assertIsDisplayed()
        ui.onNodeWithContentDescription("Back").performClick()
        tap("Timer")
        ui.onNodeWithContentDescription("Fitness assistant").assertIsDisplayed()
        ui.onNodeWithContentDescription("Menu").performClick()
        ui.onNodeWithText("Menu").assertIsDisplayed()
        ui.onNodeWithText("Settings").assertDoesNotExist()
        ui.onNodeWithText("Appearance").assertIsDisplayed()
        ui.onNodeWithContentDescription("Fitness assistant").assertIsDisplayed()
        tap("Workout history")
        ui.onNodeWithContentDescription("Fitness assistant").assertIsDisplayed()
        ui.onNodeWithContentDescription("Back").performClick()
        tap("Fitness Profile")
        ui.onNodeWithContentDescription("Fitness assistant").assertIsDisplayed()
        ui.onNodeWithText("170 cm").assertIsDisplayed()
        ui.onNodeWithText("Build muscle").assertIsSelected()
        ui.onNodeWithText("ADVANCED").assertIsSelected()
        ui.onNodeWithText("Lats").assertIsOn()
        ui.onNodeWithText("Calves").assertIsOn()
        ui.onNodeWithText("Home").performScrollTo().performClick()
        ui.onNodeWithText("Outdoor").assertExists()
        ui.onNodeWithText("Gym").assertExists()
        ui.onNodeWithText("Training preferences & health").performScrollTo().performClick()
        listOf("Anywhere", "Not sure", "Workout days per week", "How much time can you spend per workout?",
            "Your weekly plan", "Available days", "Equipment you can use", "Time per workout").forEach {
            ui.onNodeWithText(it).assertDoesNotExist()
        }
        ui.onNodeWithText("Home").assertIsSelected()
        ui.onNodeWithText("170 cm").performScrollTo().performClick()
        tap("Clear")
        ui.onNodeWithText("Not set").assertIsDisplayed()
        ui.onNodeWithContentDescription("Back").performClick()
        ui.onNodeWithText("Light").assertDoesNotExist()
        ui.onNodeWithText("Dark").assertDoesNotExist()
        tap("Appearance")
        ui.onNodeWithContentDescription("Fitness assistant").assertIsDisplayed()
        ui.onNodeWithText("Light").assertIsSelected()
        tap("Dark")
        ui.onNodeWithText("Dark").assertIsSelected()
        ui.onNodeWithContentDescription("Back").performClick()
        ui.onNodeWithText("Menu").assertIsDisplayed()
        ui.onNodeWithContentDescription("Back").performClick()
        ui.onNode(hasText("Timer") and isSelected()).assertIsDisplayed()
        tap("Category")
        ui.onNodeWithContentDescription("Fitness assistant").assertIsDisplayed()
        ui.onNodeWithText("Core").performScrollTo().performClick()
        ui.onNodeWithText("Dead bug").assertIsDisplayed()
        tap("Dead bug")
        ui.onNodeWithText("Intermediate").assertDoesNotExist()
        ui.onNodeWithText("Iliopsoas").performClick()
        ui.waitForIdle()
        ui.onNodeWithText(Muscle.Hip.location).assertIsDisplayed()
        ui.onNodeWithContentDescription("Dismiss").performClick()
        ui.waitForIdle()
        library.getValue("deadbug").preparation.forEach { ui.onNodeWithText(it).assertExists() }
        ui.onNodeWithText("Before you start").assertExists()
        ui.onNodeWithContentDescription("Back").performClick()
        tap("Today")
        ui.onNodeWithText("Today").assertIsSelected()
        ui.onNodeWithText("Open Fitness Profile").performScrollTo().assertIsDisplayed().performClick()
        ui.waitForIdle()
        ui.onNodeWithText("Not set").performScrollTo().performClick()
        tap("Set")
        ui.onNodeWithContentDescription("Back").performClick()
        ui.onNodeWithContentDescription("Back").performClick()
        ui.onNodeWithText("Open Fitness Profile").assertExists()
        val today = java.time.LocalDate.now()
        val label = java.time.format.DateTimeFormatter.ofPattern("MMMM yyyy")
        ui.onNodeWithText(today.format(java.time.format.DateTimeFormatter.ofPattern("MMM"))).performClick()
        ui.onNodeWithText(today.format(label)).assertIsDisplayed()
        ui.onNodeWithContentDescription("Next month").performClick()
        ui.onNodeWithText(today.plusMonths(1).format(label)).assertIsDisplayed()
        ui.onNodeWithContentDescription("Previous month").performClick()
        ui.onNodeWithText(today.format(label)).assertIsDisplayed()
        ui.onNodeWithContentDescription("Next month").performClick()
        val picked = today.plusMonths(1).withDayOfMonth(14)
        val full = java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")
        ui.onNodeWithContentDescription(picked.format(full)).performClick()
        ui.onNodeWithText(picked.format(label)).assertDoesNotExist()
        ui.onNodeWithText("14").assertIsDisplayed()
        tap("Timer")
        ui.onNodeWithContentDescription("Fitness assistant").assertIsDisplayed()
        tap("Today")
        ui.onNodeWithText("14").performClick()
        ui.onNodeWithContentDescription(picked.format(full)).assertIsSelected().performClick()
        ui.onNodeWithContentDescription("Return to today").performClick()
        ui.onNodeWithContentDescription("Return to today").assertDoesNotExist()
        ui.onNodeWithText(today.dayOfMonth.toString()).assertIsDisplayed()
    }

}

// Separate classes give each simulated installation its own DataStore and main looper.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w320dp-h568dp")
class CompactSetupTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private fun tap(text: String) {
        ui.onNodeWithText(text).performClick()
        ui.waitForIdle()
    }

    @Test fun narrowScreenBothThemesAndSkippedExperience() {
        val store = ViewModelProvider(ui.activity)[ProfileStore::class.java]
        ui.waitUntil(10000) { ui.waitForIdle(); store.current.value != null }
        for (dark in listOf(false, true)) {
            ui.runOnIdle { store.update(Profile(step = Step.Muscles, dark = dark, age = 27)) }
            ui.waitForIdle()
            TargetMuscle.entries.forEach { group ->
                ui.onNodeWithText(group.name).performScrollTo().assertIsDisplayed()
                    .assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp)
                    .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
                    .assertIsOff().performClick().assertIsOn()
            }
            assertEquals(TargetMuscle.entries.toSet(), store.current.value!!.targets)
        }
        tap("Continue")
        ui.onNodeWithText("ADVANCED").performScrollTo().assertIsDisplayed().performClick()
        ui.onNodeWithText("Recommended · 5 days/week").performScrollTo().assertIsDisplayed()
        tap("Skip")
        ui.waitUntil(10000) { ui.onAllNodesWithText("Today").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText("Choose your experience in Fitness Profile to see your weekly plan.").assertExists()
        ui.onNodeWithText("View weekly plan").assertDoesNotExist()
        val app = ui.activity.application as FitnessApplication
        val saved = runBlocking { app.profileDisk.data.first().readProfile() }
        assertNull(saved.experience)
        assertNull(saved.days)
        assertTrue(saved.completed)
        assertEquals(TargetMuscle.entries.toSet(), saved.targets)
        ui.onNodeWithText("Open Fitness Profile").performScrollTo().performClick()
        ui.onNodeWithText("BEGINNER").performScrollTo().performClick()
        ui.onNodeWithText("Recommended · 3 days/week").assertExists()
        ui.onNodeWithText("INTERMEDIATE").performScrollTo().performClick()
        ui.onNodeWithText("Recommended · 4 days/week").assertExists()
        assertTrue(store.current.value!!.goals.isEmpty())
        assertNull(store.current.value!!.days)
    }

}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h740dp")
class RestoreSetupTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private fun tap(text: String) {
        ui.onNodeWithText(text).performClick()
        ui.waitForIdle()
    }

    @Test fun restoredDraftAndProfileEditLeaveDatedHistoryIntact() {
        val app = ui.activity.application as FitnessApplication
        val store = ViewModelProvider(ui.activity)[ProfileStore::class.java]
        val training = ViewModelProvider(ui.activity)[JournalStore::class.java]
        ui.waitUntil(10000) { ui.waitForIdle(); store.current.value != null && training.state.value != null }
        val draft = Profile(step = Step.Muscles, age = 29, goals = setOf(Goal.Other), goalText = "Run",
            experience = Experience.Beginner, days = 3, locations = setOf(Location.Gym))
        ui.runOnIdle { store.update(draft) }
        ui.onNodeWithText("Chest").performClick()
        val expected = draft.toggle(TargetMuscle.Chest)
        ui.waitUntil(10000) {
            ui.waitForIdle()
            runBlocking { app.profileDisk.data.first().readProfile() == expected }
        }
        val reopened = ui.runOnIdle { ProfileStore(app) }
        ui.waitUntil(10000) { ui.waitForIdle(); reopened.current.value != null }
        assertEquals(expected, reopened.current.value)

        val completed = Workout(LocalDate.now().minusWeeks(2), Split.Full, Experience.Beginner, Goal.Fitness,
            Location.Gym, setOf(Gear.Bells), 60, listOf(Task("curl", 1, 8, 12, 90,
                logs = listOf(Attempt(9, 5.0, null, Effort.Good, true, 1000)))), Phase.Completed)
        val old = Journal(screen = Screening(days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)),
            sessions = listOf(completed))
        val key = stringPreferencesKey("journal_v1")
        runBlocking { app.journalDisk.edit { it[key] = old.encode() } }
        ui.runOnIdle { training.reload() }
        ui.waitUntil(10000) { ui.waitForIdle(); training.state.value == old }
        tap("Continue")
        tap("Get Started")
        ui.waitUntil(10000) { ui.onAllNodesWithText("Today").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithContentDescription("Menu").performClick()
        tap("Fitness Profile")
        ui.onNodeWithText("ADVANCED").performScrollTo().performClick()
        ui.onNodeWithText("Your availability doesn’t match", substring = true).assertExists()
        ui.onNodeWithContentDescription("Back").performClick()
        val updated = expected.copy(step = Step.Home, experience = Experience.Advanced)
        ui.waitUntil(10000) {
            ui.waitForIdle()
            runBlocking { app.profileDisk.data.first().readProfile() == updated }
        }
        if (BuildConfig.DEBUG) {
            tap("Preview onboarding")
            tap("Get Started")
            tap("Select age")
            tap("Set")
            tap("Skip")
            tap("Skip")
            tap("Chest")
            tap("Continue")
            tap("BEGINNER")
            tap("Get Started")
            ui.onNodeWithText("Today").assertExists()
            assertEquals(updated, store.current.value)
            assertEquals(updated, runBlocking { app.profileDisk.data.first().readProfile() })
        }
        assertEquals(old, training.state.value)
        assertEquals(old, decode(runBlocking { app.journalDisk.data.first()[key]!! }))
    }
}
