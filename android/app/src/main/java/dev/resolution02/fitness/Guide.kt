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
fun Start(c: Trainer, w: Workout) {
    var checking by remember(w) { mutableStateOf(false) }
    val label = if (w.phase == Phase.Paused) "Resume workout" else "Start workout"
    if (!checking) Action(label) { checking = true }
    else {
        Label("How do you feel now?")
        Hint("Only continue if your health answers are unchanged, you feel well and you have no pain or warning symptoms.")
        if (w.light) Hint("Take it easy. Use less resistance, even if your last session felt comfortable.")
        Action("Ready to train") { c.act(TrainerAction.Start) }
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
    var confirm by remember(w) { mutableStateOf(false) }
    Link("Finish workout") { confirm = true }
    if (confirm) Confirm("Finish workout", "Only ${w.count} logged sets will be saved. Unfinished sets won’t count.",
        { confirm = false }) {
        confirm = false
        c.act(TrainerAction.Finish, w.date)
    }
}

@Composable
fun Guide(c: Trainer, w: Workout) {
    val task = w.current
    val e = task.exercise
    val more = w.tasks.drop(w.index + 1).firstOrNull { !it.skipped && !it.done }
    val resting = c.j.clock.restSince != null
    Hint("${w.title.todayTitle()}   /   Exercise ${w.index + 1} of ${w.tasks.size}")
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
            Hint("Reduce resistance or end the workout. Stop if control doesn’t return.", true)
        Action(if (task.done) "Ready for ${more?.exercise?.name ?: "next exercise"}" else "Ready for next set") {
            c.act(TrainerAction.Ready)
        }
    } else if (task.done || task.skipped) {
        Hint(if (task.done) "Recorded · ${task.summary()}" else "Remaining sets skipped")
        if (more != null) Action("Next exercise · ${more.exercise.name}") { c.act(TrainerAction.Next) }
        else Hint("No more exercises. Finish when you’re ready.")
    } else {
        task.block?.let { Hint(it.label) }
        Text("Set ${task.logs.size + 1} of ${task.sets} · ${task.instructions}")
        Text(e.steps)
        Hint(e.setup)
        Link("Technique, safety & why") { c.open(e.id, w.date) }
        if (task.block == SessionBlock.WarmUp || !w.estimated && w.index == 0) {
            Hint("Move gently. Rehearse with little or no load.")
        } else Hint("Start light. Stop with several comfortable reps left. Breathe throughout.")
        c.j.previousTask(task, w.date)?.let { previous ->
            Hint("Previous: ${previous.summary()}")
            if (task.canSuggestIncrease(previous)) Hint("You can try a small weight increase if your form stays steady.")
        }
        key(w.date, w.index, task.id, task.logs.size) { LogSet(c, task) }
        var skip by remember(w.date, w.index) { mutableStateOf(false) }
        Link("Skip remaining sets") { skip = true }
        if (skip) Confirm("Skip remaining sets?", "Recorded sets stay saved.", { skip = false }) {
            skip = false
            c.act(TrainerAction.SkipSets)
        }
    }
    Link("Pause workout") { c.act(TrainerAction.Pause) }
    Finish(c, w)
}

@Composable
internal fun LogSet(c: Trainer, task: Task, submit: (TrainerAction.Record) -> Unit = { c.act(it) }) {
    val e = task.exercise
    var reps by rememberSaveable { mutableStateOf("") }
    var kg by rememberSaveable { mutableStateOf("") }
    var band by rememberSaveable { mutableStateOf<String?>(null) }
    var effort by rememberSaveable { mutableStateOf<Effort?>(null) }
    var controlled by rememberSaveable { mutableStateOf<Boolean?>(null) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(reps, { if (it.length <= 3 && it.all(Char::isDigit)) reps = it },
            Modifier.weight(1f), shape = corner, singleLine = true,
            label = { Text(when (task.unitLabel) {
                "min" -> "Actual minutes"
                "sec" -> "Actual seconds"
                else -> "Actual ${task.unitLabel}"
            }) },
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
    val countOk = n != null && n in 1..(if (e.timed) 180 else if (task.id == "plank") 600 else 500)
    val weightOk = kg.isEmpty() || load != null && load > 0 && load <= 1500
    if (!weightOk || reps.isNotEmpty() && !countOk) Hint("Check the amount you entered.", true)
    Action("Complete set", countOk && weightOk && effort != null && (e.timed || controlled != null)) {
        submit(TrainerAction.Record(n!!, load, band, effort!!, controlled ?: true))
    }
}
