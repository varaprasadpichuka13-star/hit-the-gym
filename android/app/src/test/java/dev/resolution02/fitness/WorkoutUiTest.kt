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

    @Config(qualifiers = "w320dp-h640dp")
    @Test fun plansAreReadableInBothThemesWithoutActivating() {
        val stores = ViewModelProvider(ui.activity)
        val profile = stores[ProfileStore::class.java]
        val journal = stores[JournalStore::class.java]
        val beginner = Profile(step = Step.Home, dark = false, age = 28, days = 3, goals = setOf(Goal.Fitness),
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
        ui.onNodeWithContentDescription("Fitness assistant").assertIsDisplayed().performClick()
        tap("English")
        ui.onNode(hasContentDescription("Back") and hasAnyAncestor(isDialog())).performClick()
        ui.onNodeWithText("Full Body A").assertExists()
        ui.onNodeWithContentDescription("Machine chest press illustration").assertExists()
        ui.onNodeWithText("2 × 8 reps per side · Rest 60s").assertExists()
        ui.onAllNodesWithText("2 × 10 reps · Rest 90s").assertCountEquals(4)
        tap("Choose starting week")
        ui.onNode(hasText("Week 3+") and hasAnyAncestor(isDialog())).performClick()
        tap("Save week")
        waitFor("Beginner · Week 3")
        assertEquals(3, decode(journal.state.value!!.encode()).beginnerWeek(LocalDate.now()))
        tap("Weeks 1–2")
        tap("Week 3+")
        ui.onAllNodesWithText("3 × 10 reps · Rest 90s").assertCountEquals(3)
        ui.onNodeWithText("Session target · 60 min").performScrollTo().assertIsDisplayed()
        ui.onNodeWithContentDescription(DayOfWeek.MONDAY.getDisplayName(TextStyle.FULL, locale)).performScrollTo()
        ui.onNodeWithText("Start workout").assertDoesNotExist()
        ui.onNodeWithText("Swap Workout Days").assertDoesNotExist()
        day(DayOfWeek.TUESDAY)
        ui.onNodeWithText("Recovery").assertExists()
        day(DayOfWeek.WEDNESDAY)
        ui.onNodeWithText("2 × 20 sec · Rest 60s").assertExists()
        day(DayOfWeek.SUNDAY)
        ui.onNodeWithText("Recovery").assertExists()
        ui.onNodeWithText("Session target · 60 min").assertDoesNotExist()

        ui.runOnIdle { profile.update(beginner.copy(dark = true, experience = Experience.Intermediate)) }
        waitFor("Intermediate program preview")
        day(DayOfWeek.FRIDAY)
        ui.onNodeWithText("Lower Body B").assertExists()
        ui.onNodeWithText("Bulgarian split squat").assertExists()
        ui.onNodeWithText("3 × 8–10 reps per leg · Rest 120s").assertExists()
        ui.onNodeWithText("Start workout").assertDoesNotExist()

        ui.runOnIdle { profile.update(beginner.copy(dark = true, experience = Experience.Advanced)) }
        waitFor("Advanced program preview")
        day(DayOfWeek.SATURDAY)
        ui.onNodeWithText("Lower Body").assertExists()
        ui.onNodeWithText("Cable crunch").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Warm-up and lighter sets 10 min · Strength with rests 45 min · Cooldown 5 min").assertExists()
        ui.onNodeWithText("Start workout").assertDoesNotExist()
        ui.onNodeWithText("Cable crunch").performScrollTo().performClick()
        waitFor("Muscles worked")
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
            tasks = listOf(a.current.copy(logs = listOf(Attempt(9, 10.0, null, Effort.Good, true, 1000, 87)), skipped = true)))
        val completed = logged.copy(date = date.minusWeeks(2), phase = Phase.Completed,
            tasks = listOf(logged.current.copy(skipped = false, logs = logged.current.logs + logged.current.logs)))
        val journal = Journal(sessions = listOf(completed, logged), weekly = listOf(a, b))
        val swapped = journal.swap(a.date, b.date, date, SwapScope.ThisWeek)
        val restored = decode(swapped.encode())
        assertEquals(swapped, restored)
        assertEquals(logged, restored.on(logged.date))
        assertTrue(restored.on(a.date)!!.current.perSide)

        val updated = journal.applyConfirmed(Profile(experience = Experience.Beginner),
            Proposal(0, date, TrainerAction.SetBeginnerWeek(2), date), date, Tick(1000, 10))
        assertEquals(journal.sessions, decode(updated.encode()).sessions)
        assertEquals(journal.weekly, decode(updated.encode()).weekly)
        val old = org.json.JSONObject(Journal(sessions = listOf(logged)).encode())
        val record = old.getJSONArray("sessions").getJSONObject(0)
        old.put("through", date.plusWeeks(3).toString())
        old.remove("weekly")
        record.remove("estimate")
        record.getJSONArray("tasks").getJSONObject(0).remove("per_side")
        assertEquals(logged, decode(old.toString()).on(logged.date))
    }

    @Test fun diaryRestoresRealSetsOnly() {
        val date = LocalDate.of(2026, 12, 28)
        val p = Profile(step = Step.Home, age = 28, days = 4, goals = setOf(Goal.Fitness),
            experience = Experience.Beginner, locations = setOf(Location.Gym))
        val screen = Screening(Flag.entries.associateWith { false }, ActivityLevel.Trained,
            Gear.entries.toSet() - Gear.None, 60, days = DayOfWeek.entries.take(4).toSet())
        val initial = Journal(screen)
        val entry = TrainerAction.Record(9, 10.5, null, Effort.Good, true)
        fun Journal.log(index: Int, skip: Boolean = false, source: LocalDate = date) =
            applyConfirmed(p, Proposal(revision, source,
                TrainerAction.ManualSet(index, if (skip) null else entry), date), date, Tick(1000, 10))
        val partial = decode(initial.log(0).encode())
        assertFalse(partial.on(date)!!.current.complete)
        val result = decode(partial.log(0).log(1).log(1, true).encode())
        assertTrue(result.on(date)!!.current.done)
        assertEquals(10.5, result.on(date)!!.current.logs.first().kg)
        assertTrue(result.on(date)!!.tasks[1].skipped)
        assertEquals(3, result.on(date)!!.count)
        assertEquals(0, HistorySummary(result.sessions, date).completed)
        assertNull(result.on(date.minusWeeks(1)))
        assertNull(result.on(date.plusWeeks(1)))
        assertTrue(result.weekly.isEmpty())
        assertThrows(IllegalArgumentException::class.java) { result.log(0) }
        assertThrows(IllegalArgumentException::class.java) { result.log(1) }
        assertThrows(IllegalArgumentException::class.java) { initial.log(0, source = date.plusDays(1)) }
        assertThrows(IllegalArgumentException::class.java) { initial.log(0, source = date.minusDays(1)) }
        assertThrows(IllegalArgumentException::class.java) { Journal().log(0) }
        assertEquals("Push", initial.manualDay(p.copy(experience = Experience.Advanced), date)?.title)
        assertNull(initial.manualDay(p, date.minusDays(1)))
    }

    @Test fun calendarChecklistIsSeparateAndStruckThroughInBothThemes() {
        val stores = ViewModelProvider(ui.activity)
        val profile = stores[ProfileStore::class.java]
        val journal = stores[JournalStore::class.java]
        val p = Profile(step = Step.Home, experience = Experience.Beginner, dark = false)
        ui.waitUntil(10000) { ui.waitForIdle(); profile.current.value != null && journal.state.value != null }
        val before = journal.state.value
        ui.runOnIdle { profile.update(p) }
        waitFor("View weekly plan")
        val today = LocalDate.now()
        val monday = today.with(java.time.temporal.TemporalAdjusters.previous(DayOfWeek.MONDAY))
        val locale = ui.activity.resources.configuration.locales[0]
        val month = today.format(java.time.format.DateTimeFormatter.ofPattern("MMM"))
        val full = monday.format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale))
        fun selectMonday() {
            tap(month)
            if (monday.month != today.month) ui.onNodeWithContentDescription("Previous month").performClick()
            ui.onNodeWithContentDescription(full).performClick()
            waitFor("Full Body")
            ui.onNodeWithText("Full Body A").assertDoesNotExist()
        }
        fun checkStyle(struck: Boolean) {
            val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
            ui.onNodeWithText("Machine chest press", useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            assertEquals(struck, layouts.first().layoutInput.style.textDecoration ==
                androidx.compose.ui.text.style.TextDecoration.LineThrough)
        }
        selectMonday()
        val box = ui.onNodeWithContentDescription("Checklist: Machine chest press")
        box.assertIsOff()
        checkStyle(false)
        box.performClick()
        waitFor("1 / 7")
        checkStyle(true)
        ui.onNodeWithContentDescription("Return to today").performClick()
        waitFor("View weekly plan")
        ui.runOnIdle { profile.update(p.copy(dark = true)) }
        selectMonday()
        waitFor("1 / 7")
        box.assertIsOn()
        checkStyle(true)
        box.performClick()
        waitFor("0 / 7")
        checkStyle(false)
        ui.onNodeWithText("No workout recorded").assertExists()
        assertEquals(before, journal.state.value)
    }
}
