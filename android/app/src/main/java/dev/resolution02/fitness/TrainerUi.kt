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
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter

class Trainer(val p: Profile, val j: Journal, val today: LocalDate, val store: JournalStore,
              val change: Change, val open: (String, LocalDate?) -> Unit, val show: (LocalDate?) -> Unit) {
    fun act(action: TrainerAction, date: LocalDate = today) =
        store.submit(p, Proposal(j.revision, date, action, today))
    val eligible get() = j.screen.ready(p) && j.signature == j.screen.key(p)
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
    if (all || s.minutes == null) {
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
        Action("Use ${s.days.size} days per week") { c.change(p.copy(days = s.days.size)) }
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
private fun Prepare(c: Trainer) {
    val s = c.j.screen
    val p = c.p
    val ready = s.ready(p)
    val updating = c.j.signature.isNotEmpty()
    Heading(if (ready && updating) "Review your plan" else "Your first workout")
    if (!ready || !updating) {
        if (!ready && s.warning(p) == null) Hint("A quick check before we plan. Your answers stay on this phone.")
        ScreeningFields(c)
    }
    if (ready) {
        val preview = remember(s, p, c.today, c.j.revision) { c.j.generate(p, c.today) }
        val upcoming = preview.sessions.filter { it.date >= c.today && it.phase == Phase.Planned }.take(4)
        Label("Your upcoming workouts")
        Hint("${s.goal(p)!!.label} · ${s.site(p)} · ${p.experience}")
        upcoming.forEach { Text("${it.date.short()}   ·   ${it.title}   ·   ~${it.minutes} min") }
        if (updating) Hint("This replaces unstarted workouts from today. Logged sessions stay as they are.")
        Action(if (updating) "Confirm updated plan" else "Use this plan") { c.act(TrainerAction.Generate) }
    }
}

@Composable
fun TodayPage(c: Trainer, date: LocalDate) {
    val j = c.j
    val w = j.on(date)
    val active = j.active
    val today = c.today
    if (active != null && (active.date != today || !c.eligible)) {
        Heading("Workout on hold")
        Hint(j.screen.warning(c.p) ?: "Your profile or day changed. Save your progress before planning again.", true)
        Finish(c, active)
        return
    }
    if (!c.eligible && date == today) {
        Prepare(c)
        if (j.sessions.isNotEmpty()) History(c)
        return
    }
    if (active != null && date != today) Link("Return to your workout") { c.show(null) }
    if (w != null && w.ongoing) {
        Guide(c, w)
        return
    }
    val next = j.sessions.firstOrNull { it.date > date && it.phase == Phase.Planned }
    if (date == today && j.sessions.any { it.date < today && it.phase == Phase.Planned }) {
        val missed = j.sessions.last { it.date < today && it.phase == Phase.Planned }
        Expand("Missed ${missed.date.short()} · options") { MoveOptions(c, missed) }
    }
    if (w == null || w.phase == Phase.Skipped || (!c.eligible && w.phase == Phase.Planned)) {
        Heading(when {
            !c.eligible || j.through == null || date > j.through || date < today && w == null -> "No workout saved"
            else -> "Recovery day"
        })
        if (c.eligible && date == today) Hint("Take the day off. If you feel well, an easy walk is optional.")
    } else {
        Heading(w.title)
        Hint("~${w.minutes} min  ·  ${w.tasks.count { !it.skipped }} exercises  ·  ${w.level}")
        Progress(w)
        if (w.phase == Phase.Planned && date == today) {
            Start(c, w)
            Expand("Change workout") { Changes(c, w) }
        } else if (w.phase == Phase.Planned && active == null) MoveOptions(c, w)
        else Text(w.phase.name)
        w.tasks.forEachIndexed { i, task ->
            ExerciseRow(task.exercise, when {
                task.skipped -> "Skipped · ${task.logs.size} sets logged"
                w.phase == Phase.Planned -> task.target + " · " + task.exercise.primary
                else -> task.summary()
            }, task.done) { c.open(task.id, date) }
            if (w.phase == Phase.Planned && date == today && i == 0) Hint("Warm up gently. Ask staff about unfamiliar equipment and practise each new move with little or no load.")
        }
        w.edits.forEach { Hint(it) }
        if (w.split.moves.contains(Pattern.Row) && w.tasks.none { it.exercise.pattern in listOf(Pattern.Row, Pattern.Pull) && !it.skipped })
            Hint("No pulling exercise fits this setup or time. Don’t improvise an anchor.")
        if (w.goal == Goal.Other) Hint("Using a general fitness routine for your custom goal.")
    }
    if (next != null && c.eligible) Link("Next · ${next.date.short()} · ${next.title}") { c.show(next.date) }
    if (date == today) {
        Expand("This week") {
            repeat(7) {
                val day = today.with(DayOfWeek.MONDAY).plusDays(it.toLong())
                val session = j.on(day)
                Link("${day.short()}   ·   ${session?.let { if (it.phase == Phase.Planned) it.title else it.phase.name } ?: if (day < today) "—" else "Rest"}") {
                    c.show(day.takeUnless { it == today })
                }
            }
            val totals = j.volume(today)
            if (totals.isNotEmpty()) {
                Label("Working sets by main muscle")
                Hint(totals.entries.joinToString("  ·  ") { "${it.key} ${it.value}" })
            }
        }
        History(c)
    }
}

@Composable
fun Progress(w: Workout) {
    val progress by androidx.compose.animation.core.animateFloatAsState(w.count.toFloat() / w.total, label = "Sets")
    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), trackColor = colors.outline)
    Hint("${w.count} of ${w.total} sets logged")
}

@Composable
private fun History(c: Trainer) {
    Expand("Workout history") {
        val records = c.j.sessions.filter { it.phase != Phase.Planned || it.date < c.today }.asReversed()
        if (records.isEmpty()) Hint("No sessions logged yet.")
        records.forEach { w ->
            Link("${w.date.short()} · ${if (w.phase == Phase.Planned) "Missed" else w.phase.name} · ${w.count} sets") {
                c.show(w.date.takeUnless { it == c.today })
            }
        }
        Expand("Plan changes") { c.j.changes.asReversed().forEach { Hint(it) } }
    }
}
