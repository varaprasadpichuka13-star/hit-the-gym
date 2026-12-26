package dev.resolution02.fitness

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class Measure { Age, Height, Weight }
private const val CM_PER_INCH = 2.54
private const val KG_PER_LB = 0.45359237

@Composable
fun Measurements(p: Profile, change: Change, ageOnly: Boolean = false) {
    var editing by remember { mutableStateOf<Measure?>(null) }
    if (p.completed && !ageOnly) Heading("About You") else if (!ageOnly) {
        Heading("Tell us about yourself.")
        Text("Select all three or tap Skip.", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(16.dp))
    }
    Measure.entries.filter { !ageOnly || it == Measure.Age }.forEach { field ->
        val range = when (field) {
            Measure.Age -> 1..120
            Measure.Height -> if (p.inches) 12..108 else 30..275
            Measure.Weight -> if (p.pounds) 11..1103 else 5..500
        }
        val current = when (field) {
            Measure.Age -> p.age
            Measure.Height -> p.cm?.let { (if (p.inches) it / CM_PER_INCH else it).roundToInt() }
            Measure.Weight -> p.kg?.let { (if (p.pounds) it / KG_PER_LB else it).roundToInt() }
        }
        fun display(n: Int) = when (field) {
            Measure.Age -> "$n years"
            Measure.Height -> if (p.inches) "${n / 12} ft ${n % 12} in" else "$n cm"
            Measure.Weight -> if (p.pounds) "$n lb" else "$n kg"
        }
        fun set(n: Int?) {
            if (n != current) change(when (field) {
                Measure.Age -> p.copy(age = n)
                Measure.Height -> p.copy(cm = n?.times(if (p.inches) CM_PER_INCH else 1.0))
                Measure.Weight -> p.copy(kg = n?.times(if (p.pounds) KG_PER_LB else 1.0))
            })
            editing = null
        }
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(field.name, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            when (field) {
                Measure.Height -> Units("cm", "ft/in", p.inches) { change(p.copy(inches = it)) }
                Measure.Weight -> Units("kg", "lb", p.pounds) { change(p.copy(pounds = it)) }
                Measure.Age -> Unit
            }
        }
        Row(Modifier.fillMaxWidth().clip(corner).border(1.dp, colors.outline, corner)
            .clickable(role = Role.Button) { editing = field }.heightIn(min = 60.dp).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            val empty = if (p.completed) "Not set" else "Select ${field.name.lowercase()}"
            Text(current?.let(::display) ?: empty, Modifier.weight(1f),
                color = if (current == null) colors.onSurfaceVariant else colors.onSurface)
            Text("⌄", style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.height(12.dp))
        if (editing == field) {
            val start = current ?: when (field) {
                Measure.Age -> 25
                Measure.Height -> if (p.inches) 67 else 170
                Measure.Weight -> if (p.pounds) 154 else 70
            }
            Wheel(field.name, range, start, current != null, ::display, { editing = null }, ::set)
        }
    }
}

@Composable
private fun Units(first: String, second: String, imperial: Boolean, update: (Boolean) -> Unit) {
    Row(Modifier.clip(corner).background(colors.surfaceVariant)) {
        listOf(first, second).forEachIndexed { index, label ->
            val on = imperial == (index == 1)
            Box(Modifier.clip(corner).background(if (on) selectedFill else colors.surfaceVariant)
                .semantics { selected = on }.clickable { update(index == 1) }
                .sizeIn(minWidth = 56.dp, minHeight = 48.dp).padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center) {
                Text(label, color = if (on) selectedInk else colors.onSurface,
                    style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun Wheel(title: String, range: IntRange, initial: Int, clearable: Boolean,
                  label: (Int) -> String, close: () -> Unit, set: (Int?) -> Unit) {
    val state = rememberLazyListState(initial - range.first)
    val scope = rememberCoroutineScope()
    val row = with(LocalDensity.current) { 32.sp.toDp().coerceAtLeast(52.dp) }
    val chosen by remember { derivedStateOf { range.first + state.firstVisibleItemIndex + if (state.firstVisibleItemScrollOffset > (state.layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: 0) / 2) 1 else 0 } }
    AlertDialog(onDismissRequest = close, title = { Text(title) }, text = {
        Box(contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxWidth().height(row).clip(corner).background(selectedFill))
            LazyColumn(Modifier.fillMaxWidth().height(row * 3), state = state,
                contentPadding = PaddingValues(vertical = row),
                flingBehavior = rememberSnapFlingBehavior(state)) {
                items(range.count()) { index ->
                    val n = index + range.first
                    Box(Modifier.fillMaxWidth().height(row).semantics { this.selected = n == chosen }
                        .clickable { scope.launch { state.animateScrollToItem(index) } },
                        contentAlignment = Alignment.Center) {
                        Text(label(n), color = if (chosen == n) selectedInk else colors.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }, confirmButton = {
        Button(onClick = { set(chosen) }, enabled = !state.isScrollInProgress) { Text("Set") }
    }, dismissButton = {
        Row {
            if (clearable) TextButton(onClick = { set(null) }) { Text("Clear") }
            TextButton(onClick = close) { Text("Cancel") }
        }
    })
}
