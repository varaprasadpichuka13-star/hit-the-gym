package dev.resolution02.fitness

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h740dp")
class CoachTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private fun tap(label: String) {
        ui.waitUntil(10000) { ui.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithText(label).performClick()
        ui.waitForIdle()
    }
    private fun open() {
        ui.waitUntil(10000) { ui.onAllNodesWithContentDescription("Fitness assistant").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithContentDescription("Fitness assistant").performClick()
    }

    @Test fun languageAndMock() {
        open()
        ui.onNodeWithText("How would you like me to talk to you?").assertExists()
        tap("English")
        ui.onNode(hasSetTextAction()).performTextInput("progress")
        tap("Send")
        ui.waitUntil(10000) { ui.onAllNodesWithText("sets logged", substring = true).fetchSemanticsNodes().isNotEmpty() }
        tap("English")
        tap("తెలుగు")
        ui.onNodeWithText("పంపు").assertExists()
        ui.onNodeWithContentDescription("Back").performClick()
        val store = ViewModelProvider(ui.activity)[ProfileStore::class.java]
        ui.runOnIdle { store.update(Profile(step = Step.Home, dark = true)) }
        ui.waitUntil(10000) { ui.onAllNodesWithText("Today").fetchSemanticsNodes().isNotEmpty() }
        open()
        tap("తెలుగు")
        tap("Tenglish")
        ui.onNodeWithText("Adagandi").assertExists()
        ui.onNode(hasSetTextAction()).performTextInput("progress")
        tap("Send")
        ui.waitUntil(10000) { ui.onAllNodesWithText("log chesaru", substring = true).fetchSemanticsNodes().isNotEmpty() }
        tap("Tenglish")
        tap("Clear conversation")
        tap("Confirm")
        ui.onNodeWithText("progress").assertDoesNotExist()
        ui.onNodeWithText("Adagandi").assertExists()
    }

    @Test fun contextAndSafety() {
        val date = LocalDate.of(2026, 12, 21)
        val p = Profile(step = Step.Home, experience = Experience.Beginner, kg = 78.93, goalText = "personal")
        val program = gymProgram(p.experience)!!
        val id = program.days.getValue(date.dayOfWeek).work.first().id
        val ctx = CoachContext("Exercise", p, date = date, today = date, exercise = id,
            marks = setOf("$date/${program.id}/0/$id"))
        val q = ctx.request(CoachLanguage.English, "progress", List(7) { Turn("hi", "hello") })
        assertEquals(4, q.data.getJSONArray("history").length())
        assertEquals(id, q.data.getString("focus"))
        assertFalse(q.data.toString().contains("personal"))
        assertFalse(q.data.toString().contains("78.93"))
        assertTrue(q.answer(q.mock()).contains("1/"))
        // Synthetic contract only. No device data or credentials in the fixture.
        val fixture = java.io.File("build/coach-contract.json")
        requireNotNull(fixture.parentFile).mkdirs()
        fixture.writeText(q.data.toString())
        assertTrue(q.answer("target.$id").contains("can’t confirm"))
        assertTrue(q.answer("form.$id").contains("health"))
        assertFalse(q.answer("add 90 kg").contains("90 kg"))
        assertEquals(STOP, ctx.request(CoachLanguage.English, "knee pain", emptyList()).answer("plan"))
        for (exercise in library.values) {
            assertTrue(exercise.coachCue(CoachLanguage.Telugu).any { it in 'ఀ'..'౿' })
            assertFalse(exercise.coachCue(CoachLanguage.Tenglish).startsWith("Exercise guide"))
        }
        assertEquals("plan", decodeCoach(200, """{"choice":"plan"}"""))
        for (code in listOf(401, 403, 429, 502, 503)) {
            assertThrows(CoachFailure::class.java) { decodeCoach(code, "private") }
        }
    }

    @Test fun oneGrantOneReport() {
        val dir = ui.activity.cacheDir
        java.io.File(dir, "trainer-once").writeText("a".repeat(64))
        assertEquals("a".repeat(64), claimTrial(dir))
        assertThrows(java.io.IOException::class.java) { claimTrial(dir) }
        val request = CoachContext("Today", Profile()).request(CoachLanguage.English, PILOT_QUESTION, emptyList())
        val report = trialReport(200, """{"choice":"progress","finish":"stop","usage":{"prompt_tokens":30,"completion_tokens":6,"total_tokens":36}}""", request)
        assertTrue(report.contains("sets logged"))
        assertTrue(report.contains("Input 30 · Output 6 · Total 36"))
        assertTrue(trialReport(200, """{"choice":"progress","finish":"length"}""", request).contains("No complete"))
        assertTrue(trialReport(503, "", request).contains("No retry"))
    }

    @Test fun authenticatedProbeRejectsUnexpectedModes() {
        val valid = """{"authenticated":true,"configured":true,"providerEnabled":false,"model":"sarvam-105b-conversations"}"""
        verifyPilot(200, valid)
        for (bad in listOf("", "{}", valid.replace("false", "true"), valid.replace("true", "false"),
            valid.replace("-conversations", ""))) {
            assertThrows(CoachFailure::class.java) { verifyPilot(200, bad) }
        }
        assertThrows(CoachFailure::class.java) { verifyPilot(403, valid) }
    }

    @Test fun requestLifecycle() {
        val chat = Conversation()
        var calls = 0
        val reply = kotlinx.coroutines.CompletableDeferred<String>()
        ui.runOnIdle {
            chat.send { calls++; "empty" }
            assertEquals(0, calls)
            chat.draft = "first"
            chat.send { calls++; reply.await() }
            chat.send { calls++; "duplicate" }
            assertEquals("first", chat.pending)
            reply.complete("one")
        }
        ui.waitUntil(5000) { chat.pending == null }
        ui.runOnIdle {
            assertEquals(1, calls)
            assertEquals(listOf(Turn("first", "one")), chat.turns.toList())
            chat.draft = "second"
            chat.send { calls++; throw java.io.IOException("offline") }
            assertNotNull(chat.error)
            assertEquals("second", chat.draft)
            assertEquals(2, calls)
            chat.send { calls++; " " }
            assertNotNull(chat.error)
            assertEquals("second", chat.draft)
            chat.send { calls++; "two" }
            assertEquals(4, calls)
            assertEquals(listOf("first", "second"), chat.turns.map { it.question })
            assertNull(chat.error)
        }
        for (body in listOf("", "{}", """{"choice":null}""", """{"choice":"  "}""")) {
            assertThrows(CoachFailure::class.java) { decodeCoach(200, body) }
        }
    }

    @Test fun snapshotsAndFollowUps() {
        val day = LocalDate.of(2026, 12, 28)
        val p = Profile(step = Step.Home, experience = Experience.Beginner, age = 25, days = 4,
            goals = setOf(Goal.Muscle), locations = setOf(Location.Gym))
        val screening = Screening(Flag.entries.associateWith { false }, ActivityLevel.Trained,
            Gear.entries.toSet() - Gear.None, 60, days = java.time.DayOfWeek.entries.take(4).toSet(), checked = day)
        val task = Task("chair", 3, 8, 12, 90, listOf(9, 8).map {
            Attempt(it, 42.85, "private", Effort.Good, true, 1000)
        })
        val workout = Workout(day, Split.Full, Experience.Beginner, Goal.Muscle, Location.Gym,
            screening.gear, 60, listOf(task, Task("leg", 2, 8, 10, 120)))
        val ctx = CoachContext("Workout history", p, Journal(screening, listOf(workout)), day, day)
        val en = CoachLanguage.English
        val history = ctx.request(en, "history", emptyList())
        val recorded = history.data.getJSONArray("recorded")
        assertEquals(1, recorded.length())
        assertEquals("[9,8]", recorded.getJSONObject(0).getJSONArray("sets").toString())
        assertTrue(history.answer(history.mock()).contains("9, 8 reps"))
        assertFalse(history.data.has("plan"))
        for (field in listOf("42.85", "private", "location", "goals", "minutes")) {
            assertFalse(history.data.toString().contains(field))
        }
        val weekly = ctx.copy(screen = "Weekly plan").request(en, "week", emptyList())
        assertEquals(7, weekly.data.getJSONArray("schedule").length())
        assertEquals("Beginner", weekly.data.getString("level"))
        assertFalse(weekly.data.has("recorded"))
        val today = ctx.copy(screen = "Today").request(en, "progress", emptyList())
        assertEquals(day.toString(), today.data.getString("date"))
        assertTrue(today.data.getJSONArray("assigned").length() > 0)
        val detail = ctx.copy(screen = "Exercise", exercise = "chair").request(en, "muscles", emptyList())
        assertTrue(detail.data.getString("supporting").isNotBlank())
        assertTrue(detail.data.getJSONArray("mistakes").length() > 0)
        assertEquals(task.exercise.steps, detail.data.getString("steps"))
        val follow = ctx.copy(screen = "Category").request(en, "how?",
            listOf(Turn("muscles", detail.answer(detail.mock()))))
        assertEquals("chair", follow.data.getString("focus"))
        assertTrue(follow.answer(follow.mock()).contains(task.exercise.steps))
        // Only synthetic screen snapshots for the offline Edge Function contract tests.
        java.io.File("build/coach-screens.json").writeText(
            org.json.JSONArray(listOf(history, weekly, today, detail, follow).map { it.data }).toString())
        for ((lang, word) in CoachLanguage.entries.zip(listOf("సెట్లు", "sets logged", "log chesaru"))) {
            val q = ctx.request(lang, "progress", emptyList())
            assertTrue(q.answer(q.mock()).contains(word))
            assertTrue(ctx.request(lang, "recovery", emptyList()).recovery)
        }
    }
}
