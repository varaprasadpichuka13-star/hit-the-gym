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
import androidx.compose.ui.semantics.*
import kotlinx.coroutines.flow.catch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class Trainer(val p: Profile, val j: Journal, val today: LocalDate, val store: JournalStore,
              val change: Change, val open: (String, LocalDate?) -> Unit, val show: (LocalDate?) -> Unit) {
    fun act(action: TrainerAction, date: LocalDate = today) =
        store.submit(p, Proposal(j.revision, date, action, today))
    val eligible get() = j.matches(p)
}

fun LocalDate.short() = format(DateTimeFormatter.ofPattern("EEE d MMM"))

@Composable
fun ScrollPage(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
fun Hint(text: String, alert: Boolean = false) {
    Text(text, style = MaterialTheme.typography.bodyMedium,
        color = if (alert) colors.error else colors.onSurfaceVariant)
}

@Composable
fun Label(text: String) {
    Text(text, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleLarge)
}

@Composable
fun Action(label: String, enabled: Boolean = true, run: () -> Unit) {
    Button(onClick = run, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun Link(label: String, action: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(corner).clickable(onClick = action).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = colors.primary)
        Glyph(Symbol.Next, labelled = false)
    }
}

@Composable
fun Expand(title: String, body: @Composable () -> Unit) {
    var open by rememberSaveable(title) { mutableStateOf(false) }
    Link(if (open) "Hide · $title" else title) { open = !open }
    if (open) body()
}

@Composable
fun Confirm(title: String, message: String, dismiss: () -> Unit, accept: () -> Unit) {
    AlertDialog(onDismissRequest = dismiss, title = { Text(title) },
        text = { Text(message, Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = accept) { Text("Confirm") } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } })
}

@Composable
fun ScreeningFields(c: Trainer) {
    val p = c.p
    val s = c.j.screen
    s.warning(p)?.let { Hint(it, true) }
    for (flag in Flag.entries) {
        Text(flag.question, Modifier.padding(top = 8.dp))
        ChoiceGroup(listOf(false, true), setOfNotNull(s.flags[flag]), { if (it) "Yes" else "No" }) {
            c.store.edit(s.copy(flags = s.flags + (flag to it)))
        }
    }
    Label("Recent activity")
    ChoiceGroup(ActivityLevel.entries, setOfNotNull(s.activity), { it.label }) {
        c.store.edit(s.copy(activity = it))
    }
    if (p.goals.size > 1) {
        Label("Which goal comes first?")
        ChoiceGroup(p.goals.sorted(), setOfNotNull(s.goal(p)), { it.label }) {
            c.store.edit(s.copy(emphasis = it))
        }
    }
    if (s.places(p).size > 1) {
        Label("Usual setting for this plan")
        ChoiceGroup(s.places(p), setOfNotNull(s.site(p)), {
            if (it == Location.Outdoors) "Outdoor" else it.name
        }) { c.store.edit(s.copy(place = it)) }
    }
    s.checked?.let { Hint("Updated ${it.short()} · saved on this phone") }
}

private val workoutVariant = Regex(" [ABC]$")
internal fun String.todayTitle() = replace(workoutVariant, "")

@Composable
internal fun BeginnerWeekChoice(c: Trainer) {
    if (c.j.active != null || c.eligible) return
    val week = c.j.beginnerWeek(c.today)
    var open by rememberSaveable { mutableStateOf(false) }
    Link(if (c.j.beginnerStart == null) "Choose starting week" else "Beginner · Week $week") { open = true }
    if (!open) return
    var choice by remember { mutableIntStateOf(week.coerceAtMost(3)) }
    AlertDialog(onDismissRequest = { open = false }, title = { Text("Starting week") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Hint("Choose your week for this Monday to Sunday. It advances each Monday. Saved workouts stay the same.")
            ChoiceGroup(listOf(1, 2, 3), setOf(choice), { if (it == 3) "Week 3+" else "Week $it" }) { choice = it }
            Hint("Weeks 1–2 use two sets. From week 3, only add sets if you’ve recovered well.")
        }
    }, confirmButton = {
        TextButton(onClick = {
            c.act(TrainerAction.SetBeginnerWeek(choice))
            open = false
        }) { Text("Save week") }
    }, dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } })
}

@Composable
fun TodayPage(c: Trainer, date: LocalDate, setup: () -> Unit, weekly: () -> Unit) {
    val saved = c.j.sessions.singleOrNull { it.date == date && it.hasProgress }
    val beginner = c.p.experience == Experience.Beginner
    val week = if (beginner) c.j.beginnerWeek(date) else 1
    var recovered by rememberSaveable(date, c.p.experience, c.j.beginnerStart) { mutableStateOf(false) }
    val preview = gymProgram(c.p.experience)?.dayFor(date.dayOfWeek, week, recovered)
    val snapshot = saved?.takeIf { workout ->
        workout.manual && workout.level == c.p.experience && preview?.session == true &&
            (workout.matchesTargets(preview) || workout.matchesTargets(
                requireNotNull(gymProgram(workout.level)).days.getValue(date.dayOfWeek)))
    }
    val assigned = if (c.eligible) c.j.on(date) else null
    val recent = date in c.today.minusDays(7)..c.today
    val items = when {
        !recent -> emptyList()
        assigned != null -> assigned.tasks.map { it.exercise to it.instructions }
        c.eligible -> emptyList()
        snapshot != null -> snapshot.tasks.map { it.exercise to it.instructions }
        else -> preview?.work.orEmpty().map { it.exercise to it.instructions }
    }
    val title = (assigned?.title ?: snapshot?.title ?: preview?.title)?.todayTitle()
    if (date < c.today) {
        val records = saved?.tasks.orEmpty().filter { it.recorded || it.skipped }
        if (recent && title != null) {
            Heading(title)
            PlanChecklist(c, date, items)
            Label("Workout history")
            if (saved != null && saved.title.todayTitle() != title && records.isNotEmpty()) Hint(saved.title.todayTitle())
        } else Heading(saved?.title?.todayTitle()?.takeIf { records.isNotEmpty() || saved.phase == Phase.Skipped } ?: "Workout history")
        Hint(date.short())
        if (saved?.phase == Phase.Skipped) Hint("Workout skipped")
        else if (records.isEmpty()) Hint("No workout recorded")
        records.forEach { task ->
            val status = when {
                task.skipped && task.logs.isEmpty() -> "Skipped"
                task.skipped -> "Remaining sets skipped"
                task.checked && !task.done -> "Previously checked"
                task.done -> "Done"
                else -> "Partial"
            }
            ExerciseRow(task.exercise, "$status · ${task.logs.size} of ${task.sets} sets logged", false) {
                c.open(task.id, date)
            }
            if (task.logs.isNotEmpty()) Hint(task.summary())
        }
        return
    }
    val today = date == c.today
    val active = c.j.active
    if (today && active != null && (active.date != date || !c.eligible || !c.j.compatibleWorkout(c.p, active))) {
        Heading("Workout on hold")
        Hint(c.j.screen.warning(c.p) ?: "Save your progress before planning again.", true)
        Finish(c, active)
        return
    }
    if (c.eligible) {
        val workout = c.j.on(date)
        if (workout == null) Heading(preview?.takeUnless { it.session }?.title ?: "Rest day")
        else if (!today) {
            Heading(workout.title.todayTitle())
            Hint("About ${workout.minutes} min")
            workout.tasks.forEach { task ->
                ExerciseRow(task.exercise, task.instructions, false) { c.open(task.id, date) }
            }
        } else {
            val compatible = c.j.compatibleWorkout(c.p, workout)
            if (workout.ongoing) Guide(c, workout)
            if (!compatible) Hint("This saved workout needs different equipment or profile settings.")
            if (!workout.ongoing) Heading(workout.title.todayTitle())
            PlanChecklist(c, date, items)
            WorkoutChecklist(c, workout)
            if (compatible && workout.phase == Phase.Planned && active == null &&
                workout.tasks.none { it.checked }) Start(c, workout)
        }
        return
    }
    val manual = if (today) c.j.manualDay(c.p, date, recovered) else null
    val diary = saved?.takeIf { today } ?: manual
    Heading(title ?: "Set up your weekly plan")
    if (c.p.experience == null) Hint("Choose your experience in Fitness Profile to see your weekly plan.")
    if (beginner && today && preview?.session == true && saved == null) BeginnerWeekChoice(c)
    if (beginner && week >= 3 && manual != null && saved == null) {
        Choice("I’ve recovered well · Use full sets", recovered) { recovered = !recovered }
    }
    if (today) {
        PlanChecklist(c, date, items)
        if (diary != null) {
            if (diary.hasProgress) Progress(diary)
            Expand("Workout log") {
                if (diary.title.todayTitle() != title) Label(diary.title.todayTitle())
                WorkoutChecklist(c, diary, manual != null, recovered)
            }
        }
    } else {
        preview?.work?.forEach { item ->
            ExerciseRow(item.exercise, item.instructions, false) { c.open(item.id, null) }
        }
    }
    if (preview?.session == true) {
        Hint(c.j.activationIssue(c.p) ?: "Program preview", c.j.screen.warning(c.p) != null)
    }
    if (preview != null) Link("View weekly plan", weekly)
    if (preview == null || !c.j.screen.ready(c.p) || c.j.screen.site(c.p) != Location.Gym)
        Action("Open Fitness Profile", run = setup)
}

@Composable
private fun WorkoutChecklist(c: Trainer, workout: Workout, manual: Boolean = false, recovered: Boolean = false) {
    var expanded by rememberSaveable(workout.date, workout.level) { mutableIntStateOf(-1) }
    if (!workout.ongoing) {
        if (!workout.manual) {
            Hint("About ${workout.minutes} min")
            Progress(workout)
        }
    }
    Hint("${workout.tasks.count { it.done }} of ${workout.tasks.size} exercises done")

    workout.tasks.forEachIndexed { index, task ->
        val available = c.j.screen.available(c.p).containsAll(task.exercise.requiredGear)
        val editable = manual && !task.done && !task.skipped
        val status = when {
            task.skipped -> " · Remaining sets skipped"
            task.checked && !task.done -> " · Previously checked"
            else -> ""
        }
        val target = task.instructions
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                ExerciseRow(task.exercise, "$target · ${task.logs.size}/${task.sets} sets$status", task.done) {
                    c.open(task.id, workout.date)
                }
            }
        }
        if (task.logs.isNotEmpty()) Hint(task.summary())
        if (editable) Link(if (expanded == index) "Cancel" else "Log set for ${task.exercise.name}") {
            expanded = if (expanded == index) -1 else index
        }
        if (editable && expanded == index) key(index, task.logs.size) {
            if (available) {
                Label("Set ${task.logs.size + 1} of ${task.sets}")
                LogSet(c, task) { c.act(TrainerAction.ManualSet(index, it, recovered)) }
            } else Hint("Check your equipment in Fitness Profile.")
            var skip by remember { mutableStateOf(false) }
            Link("Skip remaining sets") { skip = true }
            if (skip) Confirm("Skip remaining sets?", "Recorded sets stay saved.", { skip = false }) {
                skip = false
                c.act(TrainerAction.ManualSet(index, null, recovered))
            }
        }
    }
    if (workout.phase != Phase.Planned && !manual) Hint(workout.phase.name)
}

@Composable
fun Progress(w: Workout) {
    val progress by androidx.compose.animation.core.animateFloatAsState(w.count.toFloat() / w.total, label = "Sets")
    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), trackColor = colors.outline)
    Hint("${w.count} of ${w.total} sets logged")
}

@Composable
private fun PlanChecklist(c: Trainer, date: LocalDate, items: List<Pair<Exercise, String>>) {
    val plan = gymProgram(c.p.experience)?.id ?: return
    val keys = items.mapIndexed { i, (exercise, _) -> "$date/$plan/$i/${exercise.id}" }
    var retry by remember { mutableIntStateOf(0) }
    var failed by remember(retry) { mutableStateOf(false) }
    val flow = remember(c.store, retry) { c.store.checklist.catch { failed = true } }
    val checked by flow.collectAsState(initial = null)
    val saveFailed by c.store.checklistError.collectAsState()
    if (failed) {
        Hint("Couldn’t load the checklist.", true)
        Link("Try again") { retry++ }
        return
    }
    val marks = checked
    if (marks == null) {
        CircularProgressIndicator()
        return
    }
    // Keep old checklist marks visible without counting them against a revised workout.
    val previousPrefix = "$date/${plan.substringBeforeLast('-')}-v1/"
    val previous = marks.filter { it.startsWith(previousPrefix) }
        .mapNotNull { library[it.substringAfterLast('/')]?.name }
    if (previous.isNotEmpty()) Hint("Checked on the previous plan · " + previous.joinToString())
    if (keys.isEmpty()) return
    val count = keys.count { it in marks }
    val fraction = count.toFloat() / keys.size
    val fill by androidx.compose.animation.core.animateFloatAsState(
        fraction, androidx.compose.animation.core.tween(160), label = "Checklist progress"
    )
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
            stateDescription = "$count of ${keys.size} exercises checked"
            progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
        },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val ends = androidx.compose.foundation.shape.CircleShape
        Box(Modifier.weight(1f).height(3.dp).background(colors.outline, ends)) {
            Box(Modifier.fillMaxWidth(fill).fillMaxHeight().background(colors.primary, ends))
        }
        Text("$count / ${keys.size}", style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant, maxLines = 1)
    }
    if (saveFailed) Hint("Couldn’t save that check. Tap again to retry.", true)
    items.forEachIndexed { index, (exercise, target) ->
        val key = keys[index]
        val marked = key in marks
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(marked, { c.store.togglePlanItem(key) }, Modifier.size(48.dp).semantics {
                contentDescription = "Checklist: ${exercise.name}"
            })
            Box(Modifier.weight(1f)) {
                ExerciseRow(exercise, target, false, crossed = marked) { c.open(exercise.id, date) }
            }
        }
    }
}
