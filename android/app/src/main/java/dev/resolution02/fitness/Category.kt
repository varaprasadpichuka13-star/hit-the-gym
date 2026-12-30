package dev.resolution02.fitness

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal enum class Category(val image: Int, val matches: (Exercise) -> Boolean) {
    Chest(R.drawable.category_chest, { it.pattern == Pattern.Push }),
    Back(R.drawable.category_back, { it.pattern == Pattern.Row || it.pattern == Pattern.Pull }),
    Shoulders(R.drawable.category_shoulders, { it.pattern == Pattern.Press || it.pattern == Pattern.Mobility || it.pattern == Pattern.ShoulderRaise }),
    Arms(R.drawable.category_arms, { it.pattern == Pattern.Curl || it.pattern == Pattern.Extend }),
    Legs(R.drawable.category_legs, { it.pattern in setOf(Pattern.Knee, Pattern.Hip, Pattern.Calf, Pattern.Aerobic, Pattern.KneeFlexion, Pattern.KneeExtension) }),
    Core(R.drawable.category_core, { it.pattern == Pattern.Brace || it.pattern == Pattern.TrunkFlexion }),
    Machines(R.drawable.category_machines, { it.gear in setOf(Gear.LegPress, Gear.ChestPress, Gear.RowMachine, Gear.Pulldown, Gear.LegCurl, Gear.LegExtension, Gear.CableRope) }),
    Dumbbells(R.drawable.category_dumbbells, { it.gear == Gear.Bells }),
    Barbells(R.drawable.category_barbells, { it.gear in setOf(Gear.BenchRack, Gear.SquatRack) }),
    Cables(R.drawable.category_cables, { it.gear == Gear.RowMachine || it.gear == Gear.Pulldown || it.gear == Gear.CableRope }),
    Cardio(R.drawable.category_cardio, { it.pattern == Pattern.Aerobic }),
    Bodyweight(R.drawable.category_bodyweight, { it.gear in setOf(Gear.None, Gear.Chair, Gear.Wall, Gear.FlatBench, Gear.PullupBar) });

    companion object {
        val muscles = listOf(Chest, Back, Shoulders, Arms, Legs, Core)
        val equipment = listOf(Machines, Dumbbells, Barbells, Cables, Cardio, Bodyweight)
    }
}

private fun String.searchKey() = lowercase().filter { it.isLetterOrDigit() }

internal fun findExercises(query: String): List<Exercise> {
    val term = query.searchKey()
    if (term.isEmpty()) return emptyList()
    return exercises.filter { e ->
        listOf(e.name, e.primary, e.secondary, e.equipment, e.pattern.label).plus(e.musclesWorked().map { it.muscle.title }).any {
            term in it.searchKey()
        } || Category.entries.any { term in it.name.lowercase() && it.matches(e) }
    }
}

@Composable
internal fun Catalogue(c: Trainer, menu: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf<Category?>(null) }
    val focus = LocalFocusManager.current
    val grid = rememberScrollState()
    fun reset() {
        focus.clearFocus()
        selected = null
        query = ""
    }
    BackHandler(selected != null || query.isNotEmpty()) { reset() }
    Column(Modifier.fillMaxSize().imePadding()) {
        val category = selected
        if (category != null) {
            PageHeader(category.name) { reset() }
        } else {
            Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 72.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = menu) { Glyph(Symbol.Menu) }
                OutlinedTextField(query, { query = it.take(80) }, Modifier.weight(1f),
                    singleLine = true, shape = corner,
                    placeholder = { Text("Exercise or equipment", style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = { Glyph(Symbol.Search, labelled = false) },
                    trailingIcon = if (query.isEmpty()) null else ({
                        IconButton(onClick = { reset() }, modifier = Modifier.semantics {
                            contentDescription = "Clear search"
                        }) { Glyph(Symbol.Dismiss, labelled = false) }
                    }),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }))
            }
        }
        Crossfade(category to query.isNotBlank(), animationSpec = tween(160), label = "Library") { (group, searching) ->
            if (group == null && !searching) {
                Column(Modifier.fillMaxSize().verticalScroll(grid).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    fun select(item: Category) {
                        focus.clearFocus()
                        query = ""
                        selected = item
                    }
                    CategorySection("Muscle groups", Category.muscles, ::select)
                    CategorySection("Equipment", Category.equipment, ::select)
                }
            } else {
                val results = remember(group, query) {
                    if (group == null) findExercises(query) else exercises.filter(group.matches)
                }
                key(query) {
                    LazyColumn(Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)) {
                        if (results.isEmpty()) item {
                            Hint(if (group == null) "No matches. Try another search."
                                else "No exercises in this category yet.")
                        }
                        items(results.chunked(2), key = { it.first().id }) { pair ->
                            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                pair.forEach { e ->
                                    Column(Modifier.weight(1f).fillMaxHeight()
                                        .clickable(role = Role.Button) {
                                            focus.clearFocus()
                                            c.open(e.id, null)
                                        }) {
                                        ExerciseMedia(e, Modifier.fillMaxWidth().aspectRatio(1f), preview = true)
                                        Text(e.name, Modifier.padding(top = 9.dp),
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp))
                                        Spacer(Modifier.weight(1f))
                                        Text(e.listEquipment, Modifier.padding(top = 2.dp),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.onSurfaceVariant)
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategorySection(title: String, groups: List<Category>, select: (Category) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = if (maxWidth.value / LocalDensity.current.fontScale >= 304) 3 else 2
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                groups.chunked(columns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { group ->
                            Column(Modifier.weight(1f).clip(corner)
                                .clickable(role = Role.Button) { select(group) },
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                FitnessThumbnail(group.image, null, Modifier.size(72.dp, 64.dp))
                                Spacer(Modifier.height(4.dp))
                                Text(group.name, textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}
