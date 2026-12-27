package dev.resolution02.fitness

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

@Composable
fun Choice(label: String, active: Boolean, modifier: Modifier = Modifier, click: () -> Unit) {
    val fill by animateColorAsState(if (active) selectedFill else colors.background, tween(160))
    val ink by animateColorAsState(if (active) selectedInk else colors.onSurface, tween(160))
    Box(modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        .semantics { selected = active }.clickable(role = Role.Button, onClick = click)
        .padding(vertical = 6.dp).clip(corner).background(fill)
        .border(1.dp, if (active) selectedEdge else colors.outline, corner)
        .padding(horizontal = 12.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        Text(label, color = ink, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Question(title: String, unanswered: Boolean = false) {
    Spacer(Modifier.height(24.dp))
    Text(title, style = MaterialTheme.typography.titleLarge)
    if (unanswered) Text("Not set", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun OtherField(value: String, label: String, update: (String) -> Unit) {
    val focus = LocalFocusManager.current
    OutlinedTextField(value, { if (it.length <= 120) update(it) },
        modifier = Modifier.padding(top = 8.dp).fillMaxWidth(),
        label = { Text(label) }, shape = corner, singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            fontFamily = if (value.any { it in '\u0C00'..'\u0C7F' }) FontFamily(Font(R.font.notosanstelugu)) else FontFamily(Font(R.font.dmsans))),
        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = colors.outline),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }))
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun <T> ChoiceGroup(items: List<T>, selected: Set<T>, label: (T) -> String, click: (T) -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item ->
            Choice(label(item), item in selected) { click(item) }
        }
    }
}
@Composable
fun Goals(p: Profile, change: Change) {
    Heading(if (p.completed) "Fitness Goals" else "What do you want to achieve?")
    if (p.completed && p.goals.isEmpty()) Text("Not set", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    Text("Choose all that apply.", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    Spacer(Modifier.height(16.dp))
    ChoiceGroup(Goal.entries, p.goals, { it.label }) { change(p.toggle(it)) }
    if (Goal.Other in p.goals) OtherField(p.goalText, "Other goal (optional)") { change(p.copy(goalText = it)) }
    Question(if (p.completed) "Workout experience" else "What's your workout experience?", p.completed && p.experience == null)
    ChoiceGroup(Experience.entries, setOfNotNull(p.experience), { it.name }) { level ->
        change(p.copy(experience = level.takeUnless { it == p.experience }))
    }
}
@Composable
fun Routine(p: Profile, change: Change, savedMinutes: Int? = null, showTime: Boolean = true) {
    Heading(if (p.completed) "Workout Routine" else "Let's fit fitness into your life.")
    Question(if (p.completed) "Workout location" else "Where do you work out?", p.completed && p.locations.isEmpty())
    ChoiceGroup(Location.entries, p.locations, { it.name }) { change(p.toggle(it)) }
    if (Location.Other in p.locations) OtherField(p.placeText, "Other location (optional)") { change(p.copy(placeText = it)) }
    Question(if (p.completed) "Workout days per week" else "How many days a week can you work out?", p.completed && p.days == null)
    val dayOptions = if (p.completed && Location.Gym in p.locations) {
        ((3..6).toList() + listOfNotNull(p.days)).distinct().sorted()
    } else (1..7).toList() + 0
    ChoiceGroup(dayOptions, setOfNotNull(p.days), { if (it == 0) "Not sure" else it.toString() }) { day ->
        change(p.copy(days = day.takeUnless { it == p.days }))
    }
    Spacer(Modifier.height(12.dp))
    Text("A rough idea is enough.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
    if (showTime) {
        Question("How much time can you spend per workout?")
        ChoiceGroup(durations, setOfNotNull(p.workoutMinutes ?: savedMinutes), { "$it min" }) {
            change(p.copy(workoutMinutes = it))
        }
    }
}
