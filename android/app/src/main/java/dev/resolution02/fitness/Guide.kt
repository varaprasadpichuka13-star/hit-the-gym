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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType

@Composable
private fun ChangeLink(c: Trainer, w: Workout, label: String, a: TrainerAction,
                       detail: String = "", after: () -> Unit = {}) {
    var preview by remember(w, c.today) { mutableStateOf<Proposal?>(null) }
    Link(label) { preview = Proposal(c.j.revision, w.date, a, c.today) }
    preview?.let { proposal ->
        val updated = runCatching { c.j.applyConfirmed(c.p, proposal, c.today, tick()) }.getOrNull()
        val result = updated?.on((a as? TrainerAction.Move)?.to ?: w.date)
        if (result == null) {
            AlertDialog(onDismissRequest = { preview = null }, title = { Text("Change unavailable") },
                text = { Text("This no longer fits the session. Review your remaining sets or take a break.") },
                confirmButton = { TextButton(onClick = { preview = null }) { Text("Close") } })
        } else {
            val text = listOf(detail, "${w.title} · ${w.date.short()} → ${result.date.short()}",
                if (result.phase == Phase.Skipped) "Rest instead. No extra work will be added."
                else "${result.title} · ${result.site} · ~${result.minutes} min\n" +
                    result.tasks.filterNot { it.skipped }.joinToString("\n") { "${it.exercise.name} · ${it.target}" })
                .filter { it.isNotBlank() }.joinToString("\n\n")
            Confirm(label, text, { preview = null }) {
                preview = null
                c.store.submit(c.p, proposal)
                after()
            }
        }
    }
}

@Composable
fun MoveOptions(c: Trainer, w: Workout) {
    val slots = c.j.slots(w, c.today)
    val extra = c.j.slots(w, c.today, extraDay = true) - slots.toSet()
    if (w.date < c.today && (c.today in slots || c.today in extra))
        ChangeLink(c, w, "Short alternative today", TrainerAction.Move(c.today, short = true, extraDay = c.today in extra),
            "Confirm you have time today. This replaces the missed session.")
    Expand("Reschedule workout") {
        if (slots.isEmpty()) Hint("No free day in your usual schedule. You can continue with the next session.")
        slots.forEach { date -> ChangeLink(c, w, "Move to ${date.short()}", TrainerAction.Move(date)) }
        if (extra.isNotEmpty()) Expand("Available on another day?") {
            extra.forEach { date ->
                ChangeLink(c, w, "Move to ${date.short()}", TrainerAction.Move(date, extraDay = true),
                    "Confirm you’re available on this extra day. Your usual weekdays won’t change.")
            }
        }
    }
    ChangeLink(c, w, if (w.date < c.today) "Continue with the next workout" else "Take a rest day", TrainerAction.Rest)
}

@Composable
fun ReplaceChoices(c: Trainer, w: Workout, index: Int, after: () -> Unit = {}) {
    val task = w.tasks[index]
    Expand("Change exercise") {
        val options = c.j.options(w, index)
        if (options.isEmpty()) Hint("No suitable swap. You can skip the remaining work.")
        options.forEach { e ->
            ChangeLink(c, w, e.name, TrainerAction.Replace(index, e.id), e.gear.label, after)
        }
        if (index != 0) ChangeLink(c, w, "Skip remaining sets", TrainerAction.Replace(index, null), after = after)
    }
}

@Composable
fun Changes(c: Trainer, w: Workout) {
    if (w.budget > 10) Expand("Not enough time") {
        durations.filter { it < w.budget }.forEach {
            ChangeLink(c, w, "$it minutes", TrainerAction.Shorten(it))
        }
    }
    if (w.site != Location.Home || w.gear != setOf(Gear.None))
        ChangeLink(c, w, "Can’t go to the gym", TrainerAction.Home, "Switch to bodyweight movements at home.")
    if (!w.light) ChangeLink(c, w, "Feeling tired or need an easier workout", TrainerAction.Easier,
        "Use less resistance and stop well before fatigue.")
    if (w.phase == Phase.Planned) {
        Expand("Equipment unavailable") {
            w.tasks.filter { !it.skipped && it.exercise.gear != Gear.None }.forEach { task ->
                Link(task.exercise.name) { c.open(task.id, w.date) }
            }
            Hint("Open a movement to swap or skip it.")
        }
        MoveOptions(c, w)
    }
}

@Composable
fun Start(c: Trainer, w: Workout) {
    var checking by remember(w) { mutableStateOf(false) }
    val label = if (w.phase == Phase.Paused) "Resume workout" else "Start workout"
    if (!checking) Action(label) { checking = true }
    else {
        Label("How do you feel now?")
        Hint("Only continue if your health answers are unchanged, you feel well and you have no pain or warning symptoms.")
        if (w.light) Hint("Take it easy. Use less resistance, even if your last session felt comfortable.")
        Action("Ready to train") { c.act(TrainerAction.Start(false)) }
        if (!w.light) ChangeLink(c, w, "Tired · start lighter", TrainerAction.Start(true))
        Pain(c)
        Link("Cancel") { checking = false }
    }
}

@Composable
private fun Pain(c: Trainer) {
    TextButton(onClick = { c.act(TrainerAction.Pain) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text("Stop · pain, symptoms or feeling unwell", color = colors.error)
    }
}

@Composable
fun Finish(c: Trainer, w: Workout) {
    ChangeLink(c, w, "Finish workout", TrainerAction.Finish,
        "Only ${w.count} logged sets will be saved. Unfinished sets won’t count.")
}

@Composable
fun Guide(c: Trainer, w: Workout) {
    val task = w.current
    val e = task.exercise
    val more = w.tasks.drop(w.index + 1).firstOrNull { !it.skipped && !it.done }
    val resting = c.j.clock.restSince != null
    Hint("${w.title}   /   Exercise ${w.index + 1} of ${w.tasks.size}")
    Heading(e.name)
    Progress(w)
    if (w.phase == Phase.Paused) {
        Start(c, w)
        Finish(c, w)
        return
    }
    Pain(c)
    if (resting) {
        RestControls(c)
        val last = task.logs.last()
        if (last.effort == Effort.Hard || !last.controlled || last.count < task.low)
            Hint("Reduce resistance or skip the remaining sets. Stop if control doesn’t return.", true)
        Action(if (task.done) "Ready for ${more?.exercise?.name ?: "next exercise"}" else "Ready for next set") {
            c.act(TrainerAction.Ready)
        }
    } else if (task.done || task.skipped) {
        Hint(if (task.done) "Recorded · ${task.summary()}" else "Remaining sets skipped")
        if (more != null) Action("Next exercise · ${more.exercise.name}") { c.act(TrainerAction.Next) }
        else Hint("No more exercises. Finish when you’re ready.")
    } else {
        Text("Set ${task.logs.size + 1} of ${task.sets}  ·  " +
            if (e.timed) "${task.low} min" else "${task.low}–${task.high} reps  ·  Rest ${task.rest}s")
        Text(e.steps)
        Hint(e.setup)
        Link("Technique, safety & why") { c.open(e.id, w.date) }
        if (w.index == 0) {
            Hint("Move gently. Ask staff to show unfamiliar machines. Rehearse with little or no load.")
            if (c.j.options(w, 0).isNotEmpty()) ReplaceChoices(c, w, 0)
        }
        else {
            val last = c.j.previous(task.id, w.date).firstOrNull()?.second
            if (last != null) Hint("Last time · ${last.summary()}")
            Hint(when {
                w.light || last?.good == false || task.logs.any { !it.controlled || it.effort == Effort.Hard } ->
                    "Make this easier. Use less resistance or stop early."
                c.j.increase(w, task) -> "Two strong sessions. If comfortable, try the smallest increase and return to ${task.low} reps. Keeping the load is fine."
                last != null && e.loaded && last.logs.last().kg != null ->
                    "Keep the same weight and build reps slowly. Leave a few good reps in reserve."
                else -> "Start light. Stop with several comfortable reps left. Breathe throughout."
            })
            ReplaceChoices(c, w, w.index)
        }
        key(w.date, w.index, task.id, task.logs.size) { LogSet(c, task) }
    }
    if (!resting && more != null) Expand("Change remaining workout") { Changes(c, w) }
    Link("Pause workout") { c.act(TrainerAction.Pause) }
    Finish(c, w)
}

@Composable
private fun LogSet(c: Trainer, task: Task) {
    val e = task.exercise
    var reps by rememberSaveable { mutableStateOf("") }
    var kg by rememberSaveable { mutableStateOf("") }
    var band by rememberSaveable { mutableStateOf<String?>(null) }
    var effort by rememberSaveable { mutableStateOf<Effort?>(null) }
    var controlled by rememberSaveable { mutableStateOf<Boolean?>(null) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(reps, { if (it.length <= 3 && it.all(Char::isDigit)) reps = it },
            Modifier.weight(1f), shape = corner, singleLine = true,
            label = { Text(if (e.timed) "Actual minutes" else "Actual reps") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        if (e.loaded) OutlinedTextField(kg, { if (it.length <= 7) kg = it.replace(',', '.') },
            Modifier.weight(1f), shape = corner, singleLine = true, label = { Text("kg (optional)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
    }
    if (e.gear == Gear.Bells) Hint("Log the weight of one dumbbell.")
    if (e.gear == Gear.Band) {
        Hint("Band resistance")
        ChoiceGroup(bands, setOfNotNull(band), { it }) { band = it }
    }
    Hint("How did that feel?")
    ChoiceGroup(Effort.entries, setOfNotNull(effort), { it.label }) { effort = it }
    if (!e.timed) ChoiceGroup(listOf(true, false), setOfNotNull(controlled),
        { if (it) "Good form" else "Lost control" }) { controlled = it }
    val n = reps.toIntOrNull()
    val load = kg.toDoubleOrNull()
    val countOk = n != null && n in 1..(if (e.timed) 180 else 500)
    val weightOk = kg.isEmpty() || load != null && load > 0 && load <= 1500
    if (!weightOk || reps.isNotEmpty() && !countOk) Hint("Check the amount you entered.", true)
    Action("Complete set", countOk && weightOk && effort != null && (e.timed || controlled != null)) {
        c.act(TrainerAction.Record(n!!, load, band, effort!!, controlled ?: true))
    }
}
