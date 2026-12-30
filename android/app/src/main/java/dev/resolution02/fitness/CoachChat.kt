package dev.resolution02.fitness

import android.content.Context
import androidx.activity.compose.LocalActivity
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection

internal class CoachFailure(val reason: String) : IOException()

internal fun decodeCoach(code: Int, json: String): String {
    if (code != 200) throw CoachFailure(when (code) {
        401, 403 -> "Your session is unavailable. Reconnect your account."
        429 -> "Too many messages. Wait a moment and try again."
        else -> "Trainer unavailable. Try again later."
    })
    return (runCatching { JSONObject(json).opt("choice") }.getOrNull() as? String)
        ?.takeIf { it.isNotBlank() } ?: throw CoachFailure("No reply received. Try again.")
}

internal fun verifyPilot(code: Int, json: String) {
    if (code != 200) throw CoachFailure(if (code == 401 || code == 403)
        "Trainer session expired. Reconnect your account." else "Couldn’t check the trainer connection.")
    val status = runCatching { JSONObject(json) }.getOrNull()
    if (status?.opt("authenticated") != true || status.opt("providerEnabled") != false ||
        status.opt("configured") != true || status.opt("model") != "sarvam-105b-conversations")
        throw CoachFailure("Trainer setup could not be verified.")
}

internal const val PILOT_QUESTION = "How many sets have I logged today?"

// Claim before network I/O. Never recreate this file on failure or timeout.
internal fun claimTrial(directory: File): String {
    val grant = File(directory, "trainer-once")
    val nonce = grant.readText().trim()
    require(nonce.matches(Regex("[a-f0-9]{64}")))
    if (!grant.delete()) throw CoachFailure("Test already claimed.")
    return nonce
}

internal fun trialReport(code: Int, body: String, request: CoachRequest): String {
    if (code != 200) return "Live test stopped · HTTP $code. No retry."
    val result = JSONObject(body)
    val usage = result.optJSONObject("usage")
    fun count(name: String) = (usage?.opt(name) as? Number)?.toString() ?: "unknown"
    val choice = result.optString("choice").takeIf { it in setOf("progress", "plan", "help") }
    val finish = result.optString("finish").takeIf { it in setOf("stop", "length", "error") } ?: "unknown"
    val message = if (finish == "stop" && choice != null) request.answer(choice)
        else "No complete trainer response."
    return "$message\n\nLive · 105B Conversations · ${choice ?: "invalid"} · $finish\n" +
        "Input ${count("prompt_tokens")} · Output ${count("completion_tokens")} · Total ${count("total_tokens")}"
}

private suspend fun submit(ctx: Context, request: CoachRequest): String {
    // Keep ordinary mock chat offline even when the short-lived pilot session expires.
    val check = BuildConfig.DEBUG && BuildConfig.FITNESS_REF.isNotEmpty() &&
        request.data.getString("question").equals("check connection", ignoreCase = true)
    if (!check && (request.urgent || request.blocked)) return request.answer("safety".takeIf { request.urgent } ?: "limits")
    if (request.recovery) return request.answer("recovery")
    val trial = BuildConfig.DEBUG && BuildConfig.FITNESS_REF.isNotEmpty() &&
        request.data.getString("screen") == "Today" && request.data.getString("question") == PILOT_QUESTION &&
        File(ctx.noBackupFilesDir, "trainer-once").isFile
    if (BuildConfig.FITNESS_REF.isEmpty() || (BuildConfig.DEBUG && !check && !trial)) {
        if (!BuildConfig.DEBUG) throw CoachFailure("Trainer is not connected yet.")
        delay(400)
        return request.answer(request.mock())
    }
    return withContext(Dispatchers.IO) {
        // A short-lived Supabase user session supplied privately for the owner pilot.
        val session = File(ctx.noBackupFilesDir, "fitness-session")
        if (!session.isFile) throw CoachFailure("Trainer needs a connected account.")
        val credentials = JSONObject(session.readText())
        val token = credentials.getString("access_token")
        val clientKey = credentials.getString("public_key")
        if (credentials.optString("ref") != BuildConfig.FITNESS_REF ||
            !clientKey.matches(Regex("sb_publishable_[a-zA-Z0-9_-]+")))
            throw CoachFailure("Trainer account does not match this build.")
        if (!token.matches(Regex("[A-Za-z0-9_-]+[.][A-Za-z0-9_-]+[.][A-Za-z0-9_-]+")))
            throw CoachFailure("Trainer needs a valid session.")
        val url = URL("https://${BuildConfig.FITNESS_REF}.supabase.co/functions/v1/fitness-chat")
        val connection = url.openConnection() as HttpsURLConnection
        try {
            connection.apply {
                instanceFollowRedirects = false
                connectTimeout = 6000
                readTimeout = 18000
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $token")
                setRequestProperty("apikey", clientKey)
                if (check) setRequestProperty("x-fitness-check", "auth")
                val payload = when {
                    trial -> {
                        setRequestProperty("x-fitness-once", claimTrial(ctx.noBackupFilesDir))
                        PILOT_QUESTION
                    }
                    check -> "{}"
                    else -> request.data.toString()
                }.toByteArray()
                setFixedLengthStreamingMode(payload.size)
                outputStream.use { it.write(payload) }
            }
            val code = connection.responseCode
            val body = if (code == 200) connection.inputStream.bufferedReader().use { it.readText() } else ""
            if (trial) trialReport(code, body, request)
            else if (BuildConfig.DEBUG) {
                verifyPilot(code, body)
                CoachLanguage.valueOf(request.data.getString("language")).say(
                    "Supabase connected. Sarvam is off.",
                    "Supabase కనెక్ట్ అయింది. Sarvam ఆఫ్‌లో ఉంది.",
                    "Supabase connect ayindi. Sarvam off lo undi.")
            } else request.answer(decodeCoach(code, body))
        } finally { connection.disconnect() }
    }
}

// Activity lifetime only. Closing a dialog must not cancel or replay a submitted turn.
internal class Conversation : ViewModel() {
    val turns = mutableStateListOf<Turn>()
    var draft by mutableStateOf("")
    var pending by mutableStateOf<String?>(null)
        private set
    var error by mutableStateOf<String?>(null)
    fun clear() {
        if (pending != null) return
        turns.clear()
        draft = ""
        error = null
    }

    fun send(sendOnce: suspend (String) -> String) {
        val question = draft.trim()
        if (pending != null || question.isEmpty() || question.length > 600) return
        pending = question
        error = null
        viewModelScope.launch {
            try {
                val reply = sendOnce(question)
                if (reply.isBlank()) throw CoachFailure("No reply received. Try again.")
                turns.add(Turn(question, reply))
                if (turns.size > 24) turns.removeAt(0)
                draft = ""
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = (e as? CoachFailure)?.reason ?: "Couldn’t get a reply. Check your connection and try again."
            } finally { pending = null }
        }
    }
}

@Composable
fun CoachButton(context: CoachContext, bottom: Int) {
    val app = LocalContext.current.applicationContext
    val prefs = remember { app.getSharedPreferences("fitness_chat", Context.MODE_PRIVATE) }
    var language by remember { mutableStateOf(CoachLanguage.entries.find { it.name == prefs.getString("language", null) }) }
    val activity = LocalActivity.current as ComponentActivity
    val chat = remember(activity) { ViewModelProvider(activity)[Conversation::class.java] }
    var open by rememberSaveable { mutableStateOf(false) }
    var choose by rememberSaveable { mutableStateOf(false) }
    var clearing by remember { mutableStateOf(false) }
    val turns = chat.turns
    val busy = chat.pending != null
    val setup = !context.profile.completed
    BoxWithConstraints(Modifier.fillMaxSize().padding(12.dp, 8.dp, 12.dp, bottom.dp),
        contentAlignment = if (setup) Alignment.BottomEnd else Alignment.TopEnd) {
        var offset by remember(context.screen, context.exercise) { mutableFloatStateOf(0f) }
        val limit = (constraints.maxHeight - with(androidx.compose.ui.platform.LocalDensity.current) { 48.dp.toPx() }).coerceAtLeast(0f)
        val range = if (setup) -limit..0f else 0f..limit
        FloatingActionButton(onClick = { choose = language == null; open = true },
            shape = CircleShape, containerColor = colors.primary, contentColor = colors.onPrimary,
            modifier = Modifier.offset { IntOffset(0, offset.coerceIn(range).toInt()) }.size(48.dp)
                .pointerInput(limit) { detectVerticalDragGestures { event, dy ->
                    event.consume()
                    offset = (offset + dy).coerceIn(range)
                } }.semantics { contentDescription = "Fitness assistant" }) {
            Text("AI", style = MaterialTheme.typography.labelLarge)
        }
    }
    if (!open) return
    val lang = language
    if (clearing) {
        Confirm("Clear conversation?", "This removes your chat and draft. Your workouts and language stay saved.",
            { clearing = false }) { chat.clear(); clearing = false; choose = false }
        return
    }
    if (choose || lang == null) {
        AlertDialog(onDismissRequest = { if (lang == null) open = false else choose = false },
            title = { Text(if (lang == null) "How would you like me to talk to you?" else "Trainer settings") }, text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (lang != null) Hint("Language")
                    CoachLanguage.entries.forEach { option ->
                        Link(when (option) {
                            CoachLanguage.Telugu -> "తెలుగు"
                            CoachLanguage.English -> "English"
                            CoachLanguage.Tenglish -> "Tenglish"
                        }) {
                            prefs.edit().putString("language", option.name).apply()
                            language = option
                            choose = false
                        }
                    }
                    if (lang != null && (turns.isNotEmpty() || chat.draft.isNotEmpty())) {
                        HorizontalDivider(color = colors.outline)
                        TextButton(onClick = { clearing = true }) { Text("Clear conversation", color = colors.error) }
                    }
                }
            }, confirmButton = {})
        return
    }
    Dialog(onDismissRequest = { open = false }, properties = DialogProperties(
        usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize(), color = colors.background) {
            val focus = LocalFocusManager.current
            val scroll = rememberScrollState()
            val say = lang::say
            fun send() {
                focus.clearFocus()
                chat.send { question -> submit(app, context.request(lang, question, turns)) }
            }
            LaunchedEffect(scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
            Column(Modifier.safeDrawingPadding().imePadding().padding(horizontal = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { PageHeader("Trainer", reserveAssistant = false) { open = false } }
                    TextButton(enabled = !busy, onClick = { choose = true },
                        modifier = Modifier.semantics { contentDescription = "Trainer settings" }) {
                        Text(if (lang == CoachLanguage.Telugu) "తెలుగు" else lang.name)
                        Text("  ▾")
                    }
                }
                Hint(if (BuildConfig.DEBUG && BuildConfig.FITNESS_REF.isNotEmpty())
                    "Test mode · Local replies. Send “check connection” to verify Supabase."
                    else if (BuildConfig.DEBUG) "Test mode · Local replies only"
                    else if (BuildConfig.FITNESS_REF.isEmpty()) "Trainer is offline"
                    else "Sends your message, recent chat and current workout context to Sarvam.")
                HorizontalDivider(Modifier.padding(top = 8.dp), color = colors.outline)
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (turns.isEmpty() && !busy) {
                        Label(say("Hi, I’m your trainer.", "నమస్తే! నేను మీ ట్రైనర్‌ని.", "Hi, nenu mee trainer ni."))
                        Hint(say("Ask about your workout or open an exercise and ask about it.",
                            "మీ వర్కౌట్ లేదా తెరిచిన వ్యాయామం గురించి అడగండి.",
                            "Mee workout leda open chesina exercise gurinchi adagandi."))
                    }
                    turns.forEach { turn ->
                        Text(turn.question, Modifier.align(Alignment.End).padding(start = 28.dp)
                            .background(selectedFill, corner).padding(12.dp), color = selectedInk)
                        Text(turn.answer, Modifier.padding(end = 16.dp))
                    }
                    chat.pending?.let {
                        Text(it, Modifier.align(Alignment.End).padding(start = 28.dp)
                            .background(selectedFill, corner).padding(12.dp), color = selectedInk)
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                    chat.error?.let { Hint(it, true) }
                }
                Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(if (busy) "" else chat.draft, { if (it.length <= 600) { chat.draft = it; chat.error = null } },
                        Modifier.weight(1f), enabled = !busy, maxLines = 4, shape = corner,
                        placeholder = { Text(say("Ask trainer", "అడగండి", "Adagandi")) })
                    Spacer(Modifier.width(8.dp))
                    Button(enabled = !busy && chat.draft.isNotBlank(), onClick = ::send) {
                        Text(if (chat.error != null) say("Retry", "మళ్లీ పంపు", "Retry") else say("Send", "పంపు", "Send"))
                    }
                }
            }
        }
    }
}
