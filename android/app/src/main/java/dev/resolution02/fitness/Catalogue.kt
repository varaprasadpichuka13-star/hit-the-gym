package dev.resolution02.fitness

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.*

@Composable
fun Catalogue(c: Trainer, focus: Boolean) {
    var query by rememberSaveable { mutableStateOf("") }
    var muscle by rememberSaveable { mutableStateOf<String?>(null) }
    var gear by rememberSaveable { mutableStateOf<Gear?>(null) }
    var level by rememberSaveable { mutableStateOf<Experience?>(null) }
    var place by rememberSaveable { mutableStateOf<Location?>(null) }
    val input = remember { FocusRequester() }
    LaunchedEffect(focus) { if (focus) input.requestFocus() }
    val results = exercises.filter {
        val terms = "${it.name} ${it.primary} ${it.secondary} ${it.pattern.label} ${it.gear.label}"
        terms.contains(query.trim(), ignoreCase = true) &&
            (muscle == null || muscle in listOf(it.primary) + it.secondary.split(", ")) &&
            (gear == null || it.gear == gear) && (level == null || it.level <= level!!) &&
            (place == null || place in it.locations)
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)) {
        item {
            Heading("Exercise library")
            OutlinedTextField(query, { query = it.take(80) }, Modifier.fillMaxWidth().focusRequester(input),
                singleLine = true, shape = corner, placeholder = { Text("Exercise, muscle or equipment") },
                leadingIcon = { Glyph(Symbol.Search, labelled = false) })
            Expand("Filters · ${results.size} results") {
                Label("Muscle")
                ChoiceGroup(exercises.flatMap { listOf(it.primary) + it.secondary.split(", ") }.distinct().sorted(),
                    setOfNotNull(muscle), { it }) { muscle = it.takeUnless { it == muscle } }
                Label("My experience · include easier moves")
                ChoiceGroup(Experience.entries, setOfNotNull(level), { it.name }) { level = it.takeUnless { it == level } }
                Label("Equipment")
                ChoiceGroup(Gear.entries, setOfNotNull(gear), { it.label }) { gear = it.takeUnless { it == gear } }
                Label("Location")
                ChoiceGroup(listOf(Location.Gym, Location.Home, Location.Outdoors), setOfNotNull(place),
                    { it.name }) { place = it.takeUnless { it == place } }
                Link("Reset filters") { muscle = null; gear = null; level = null; place = null; query = "" }
            }
            if (results.isEmpty()) Hint("No matches. Try another search or clear filters.")
        }
        items(results, key = { it.id }) { e ->
            ExerciseRow(e, "${e.primary} · ${e.gear.label}", false) { c.open(e.id, null) }
        }
    }
}

// Small original pictograms identify movement families. They are not form demonstrations.
@Composable
private fun MovementMark(pattern: Pattern, done: Boolean) {
    val ink = if (done) selectedInk else colors.primary
    Canvas(Modifier.size(44.dp).clip(corner).background(if (done) selectedFill else colors.surfaceVariant)
        .padding(7.dp)) {
        val u = size.width / 32
        fun path(vararg points: Int) {
            for (i in 0 until points.size - 2 step 2)
                drawLine(ink, Offset(points[i] * u, points[i+1] * u),
                    Offset(points[i+2] * u, points[i+3] * u), 1.9f*u, StrokeCap.Round)
        }
        fun head(x: Int, y: Int) = drawCircle(ink, 2.6f*u, Offset(x*u,y*u), style = Stroke(1.7f*u))
        if (done) path(5,16,13,24,27,8)
        else when (pattern) {
            Pattern.Knee -> { head(16,5); path(15,10,9,19,21,19,19,28,24,28); path(14,12,26,12) }
            Pattern.Hip, Pattern.Brace -> { head(4,23); path(8,24,17,16,23,13,28,24); path(8,24,17,24) }
            Pattern.Aerobic, Pattern.Calf -> {
                head(18,5); path(17,10,14,19,6,27); path(14,19,21,21,23,28); path(8,16,16,11,21,16,26,14)
            }
            else -> {
                head(15,6); path(15,11,15,22,10,29); path(15,22,21,29)
                when (pattern) {
                    Pattern.Pull, Pattern.Press, Pattern.Mobility -> path(4,5,6,13,24,13,27,5)
                    Pattern.Push -> path(15,12,27,12,27,8)
                    Pattern.Row -> { path(15,13,9,18,24,16); path(24,13,24,19) }
                    Pattern.Curl -> path(15,12,16,20,24,12)
                    else -> path(15,12,20,18,26,23)
                }
            }
        }
    }
}

@Composable
fun ExerciseRow(e: Exercise, subtitle: String, done: Boolean, run: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(corner).clickable(role = Role.Button, onClick = run)
        .heightIn(min = 64.dp).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        MovementMark(e.pattern, done)
        Column(Modifier.weight(1f)) {
            Text(e.name, style = MaterialTheme.typography.labelLarge)
            Hint(if (done) "Done · $subtitle" else subtitle)
        }
        Glyph(Symbol.Next, colors.onSurfaceVariant, false)
    }
}

fun Task.summary() = logs.joinToString("  ·  ") {
    "${it.count} ${if (exercise.timed) "min" else "reps"}" +
        (it.kg?.let { kg -> " × $kg kg" } ?: it.band?.let { b -> " · $b" }.orEmpty())
}.ifEmpty { "No sets logged" }

@Composable
fun Technique(e: Exercise) {
    Hint("${e.gear.label} · ${e.primary} + ${e.secondary}")
    Label("Set up")
    Text(e.setup)
    Label("How to move")
    Text(e.steps)
    Label("Watch out for")
    e.mistakes.forEach { Text(it.mistake + ": " + it.correction) }
    Hint(e.safety)
    Hint("No demo available · ${e.review}")
}

@Composable
fun ExercisePage(c: Trainer, e: Exercise, w: Workout?, back: () -> Unit) {
    val index = w?.tasks?.indexOfFirst { it.id == e.id } ?: -1
    val t = w?.tasks?.getOrNull(index)
    val uri = LocalUriHandler.current
    var failed by remember { mutableStateOf(false) }
    Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
        PageHeader("Exercise", back)
        ScrollPage {
            Heading(e.name)
            if (t != null && c.eligible) {
                Text(t.target + if (t.rest > 0) "  ·  Rest ${t.rest} sec or longer" else " · Easy pace")
            } else Hint("${e.level} · ${e.difficulty} · ${e.pattern.label}")
            Technique(e)
            if (w != null && t != null) {
                if (c.eligible && w.phase == Phase.Planned && w.date == c.today && (index > 0 || c.j.options(w, 0).isNotEmpty()) && !t.skipped && c.j.active == null)
                    ReplaceChoices(c, w, index, back)
                if (t.logs.isNotEmpty()) {
                    Label("Recorded sets")
                    t.logs.forEach { log ->
                        Hint(t.copy(logs = listOf(log)).summary() + " · ${log.effort.label}" +
                            if (log.restSeconds != null) " · Rest ${log.restSeconds}s" else "")
                    }
                }
            }
            Expand("Why this exercise?") {
                Text("This ${e.pattern.label.lowercase()} movement works your ${e.primary.lowercase()}.")
                if (w != null && c.eligible) {
                    Text("It fits your ${w.site.name.lowercase()} setup and ${w.level.name.lowercase()} plan. " +
                        when {
                            index == 0 -> "Start gently to warm up before the working sets."
                            w.light -> "We reduced the work to make recovery easier."
                            w.goal == Goal.Strength -> "Practise controlled reps with extra rest for demanding lifts."
                            w.goal == Goal.Muscle -> "Repeat the movement so you can build up the number of good sets."
                            w.goal == Goal.Consistency -> "The shorter plan keeps practice manageable."
                            else -> "Combine strength practice with easy movement at a sustainable pace."
                        })
                }
                Hint("Research supports regular training. Exact sets and rest are coaching suggestions. No need to reach failure.")
                e.references.forEach { (name, url) ->
                    Link(name) { failed = runCatching { uri.openUri(url) }.isFailure }
                }
                if (failed) Hint("No browser available. Try again when connected.", true)
            }
            Label("Easier option")
            Hint(e.fallback)
            if (w == null && e.alternatives.isNotEmpty()) {
                Label("Same movement pattern")
                e.alternatives.forEach { alt ->
                    ExerciseRow(alt, "${alt.level} · ${alt.gear.label}", false) { c.open(alt.id, null) }
                }
            }
            val past = c.j.previous(e.id, w?.date ?: c.today.plusDays(1))
            if (past.isNotEmpty()) Expand("Previous performance") {
                past.forEach { (day, task) -> Text("${day.date.short()} · ${task.summary()}") }
            }
        }
    }
}
