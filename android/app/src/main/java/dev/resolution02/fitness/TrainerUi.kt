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
import java.time.LocalDate
import java.time.DayOfWeek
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

private fun <T> Set<T>.flip(value: T) = if (value in this) this - value else this + value

@Composable
fun ScreeningFields(c: Trainer, all: Boolean = false) {
    val p = c.p
    val s = c.j.screen
    fun edit(next: Screening) = c.store.edit(next)
    if (!all && p.age == null) {
        Measurements(p, c.change, ageOnly = true)
        return
    }
    val warning = s.warning(p)
    if (warning != null) {
        Hint(warning, true)
        if (!all) {
            Hint("Review your answers in Menu → Fitness Profile → Training preferences & health.")
            return
        }
    }
    for (flag in Flag.entries) {
        if (!all && flag in s.flags) continue
        Text(flag.question, Modifier.padding(top = 8.dp))
        ChoiceGroup(listOf(false, true), setOfNotNull(s.flags[flag]), { if (it) "Yes" else "No" }) {
            edit(s.copy(flags = s.flags + (flag to it)))
        }
        if (!all) return
    }
    if (all || s.activity == null) {
        Label("Recent activity")
        ChoiceGroup(ActivityLevel.entries, listOfNotNull(s.activity).toSet(), { it.label }) { edit(s.copy(activity = it)) }
        if (!all) return
    }
    if (!all && p.experience == null) {
        Label("Workout experience")
        ChoiceGroup(Experience.entries, emptySet(), { it.name }) { c.change(p.copy(experience = it)) }
        return
    }
    if (!all && p.goals.isEmpty()) {
        Label("Main goal")
        ChoiceGroup(Goal.entries, emptySet(), { it.label }) { c.change(p.toggle(it)) }
        return
    }
    if (p.goals.size > 1 && (all || s.goal(p) == null)) {
        Label("Which goal comes first?")
        ChoiceGroup(p.goals.sorted(), setOfNotNull(s.goal(p)), { it.label }) { edit(s.copy(emphasis = it)) }
        if (!all) return
    }
    if (!all && p.locations.isEmpty()) {
        Label("Where will you train?")
        ChoiceGroup(listOf(Location.Gym, Location.Home, Location.Outdoors), emptySet(), { it.name }) {
            c.change(p.toggle(it))
        }
        return
    }
    if (s.places(p).size > 1 && (all || s.site(p) == null)) {
        Label("Usual setting for this plan")
        ChoiceGroup(s.places(p), setOfNotNull(s.site(p)), { it.name }) { edit(s.copy(place = it)) }
        if (!all) return
    }
    if (all || s.time(p) == null) {
        Label("Time per workout")
        ChoiceGroup(durations, setOfNotNull(s.minutes), { "$it min" }) { edit(s.copy(minutes = it)) }
        if (!all) return
    }
    Label("Available days")
    Hint(if ((p.days ?: 0) > 0) "Choose ${p.days} days. Rest days are built in." else "Choose the days that usually work.")
    ChoiceGroup(DayOfWeek.entries, s.days, { it.name.take(3).lowercase().replaceFirstChar(Char::uppercase) }) {
        val next = s.days.flip(it)
        edit(s.copy(days = next))
    }
    if (p.days == null && !all && s.days.isNotEmpty()) {
        Action("Use ${s.days.size} gym days per week", s.days.size in 3..6) {
            c.change(p.copy(days = s.days.size))
        }
        return
    }
    if (!all && (s.days.isEmpty() || (p.days != 0 && p.days != s.days.size))) return
    Label("Equipment you can use")
    ChoiceGroup(Gear.entries.filter { !it.gymOnly || s.site(p) == Location.Gym }, s.gear, { it.label }) {
        edit(s.copy(gear = if (it == Gear.None) setOf(it) else (s.gear - Gear.None).flip(it)))
    }
    if (all) s.checked?.let { Hint("Updated ${it.short()} · saved on this phone") }
}

@Composable
fun Prepare(c: Trainer) {
    val s = c.j.screen
    val p = c.p
    Heading(if (c.j.weekly.isEmpty()) "Your first workout" else "Your weekly plan")
    if (c.j.canActivate(p)) {
        Hint("Your plan will save automatically when you leave Fitness Profile.")
    } else if (s.ready(p)) {
        c.j.activationIssue(p)?.let { Hint(it) }
    } else if (s.warning(p) == null) Hint("A quick check before we plan. Your answers stay on this phone.")
    ScreeningFields(c)
}

@Composable
fun TodayPage(c: Trainer, setup: () -> Unit, weekly: () -> Unit) {
    val date = c.today
    val active = c.j.active
    if (active != null && (active.date != c.today || !c.eligible || !c.j.compatibleWorkout(c.p, active))) {
        Heading("Workout on hold")
        Hint(c.j.screen.warning(c.p) ?: "Save your progress before planning again.", true)
        Finish(c, active)
        return
    }
    val saved = c.j.sessions.firstOrNull { it.date == date && it.hasProgress }
    if (!c.eligible) {
        if (saved != null) {
            WorkoutChecklist(c, saved)
            Spacer(Modifier.height(12.dp))
        }
        if (c.j.canActivate(c.p)) {
            CircularProgressIndicator()
            return
        }
        val issue = c.j.activationIssue(c.p)
        val preview = gymProgram(c.p.experience)?.days?.get(date.dayOfWeek)
        if (saved == null) Heading(preview?.title ?: "Set up your weekly plan")
        issue?.let { Hint(it, c.j.screen.warning(c.p) != null) }
        if (preview != null) Link("View weekly plan", weekly)
        if (preview == null || !c.j.screen.ready(c.p)) Action("Open Fitness Profile", run = setup)
        return
    }
    val workout = c.j.on(date)
    if (workout == null || workout.phase == Phase.Skipped) {
        Heading(gymProgram(c.p.experience)?.days?.get(date.dayOfWeek)?.takeUnless { it.session }?.title ?: "Rest day")
        return
    }
    val compatible = c.j.compatibleWorkout(c.p, workout)
    if (!compatible && workout.phase == Phase.Planned) {
        Hint("This saved workout needs different equipment or profile settings.")
    }
    if (workout.ongoing) Guide(c, workout) else WorkoutChecklist(c, workout, editable = compatible)
}

@Composable
fun WorkoutChecklist(c: Trainer, workout: Workout, editable: Boolean = false) {
    val date = workout.date
    val tasks = workout.tasks.withIndex().filterNot { it.value.skipped }
    val completed = tasks.count { it.value.complete }
    val canCheck = editable && workout.phase == Phase.Planned && c.j.active == null
    Heading(workout.title)
    Hint("About ${workout.minutes} min")
    LinearProgressIndicator(progress = { if (tasks.isEmpty()) 0f else completed.toFloat() / tasks.size },
        modifier = Modifier.fillMaxWidth(), trackColor = colors.outline)
    Hint("$completed of ${tasks.size} exercises done")
    tasks.forEach { (index, task) ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (canCheck || task.complete) {
                Checkbox(task.complete, if (canCheck && !task.done) {
                    { value -> c.act(TrainerAction.Check(index, value)) }
                } else null, modifier = Modifier.semantics { contentDescription = "Mark ${task.exercise.name} done" })
            }
            Box(Modifier.weight(1f)) {
                ExerciseRow(task.exercise, task.instructions, task.complete) { c.open(task.id, date) }
            }
        }
    }
    workout.tasks.filter { it.skipped }.forEach { Hint("${it.exercise.name} · Remaining sets skipped") }
    if (canCheck && workout.tasks.none { it.checked }) Start(c, workout)
    if (workout.phase != Phase.Planned) Hint(workout.phase.name)
}

@Composable
fun Progress(w: Workout) {
    val progress by androidx.compose.animation.core.animateFloatAsState(w.count.toFloat() / w.total, label = "Sets")
    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), trackColor = colors.outline)
    Hint("${w.count} of ${w.total} sets logged")
}
