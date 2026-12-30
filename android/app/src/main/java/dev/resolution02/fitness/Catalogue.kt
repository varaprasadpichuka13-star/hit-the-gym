package dev.resolution02.fitness

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.*

@Composable
fun ExerciseRow(e: Exercise, subtitle: String, done: Boolean, crossed: Boolean = false, run: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(corner).clickable(role = Role.Button, onClick = run)
        .heightIn(min = 64.dp).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ExerciseThumbnail(e, compact = true)
        Column(Modifier.weight(1f)) {
            Text(e.name, style = MaterialTheme.typography.labelLarge,
                color = if (crossed) colors.onSurfaceVariant else Color.Unspecified,
                textDecoration = if (crossed) androidx.compose.ui.text.style.TextDecoration.LineThrough else null)
            Hint(if (done) "Done · $subtitle" else subtitle)
        }
        Glyph(Symbol.Next, colors.onSurfaceVariant, false)
    }
}

fun Task.summary() = logs.joinToString("  ·  ") {
    "${it.count} $unitLabel" +
        (it.kg?.let { kg -> " × $kg kg" } ?: it.band?.let { b -> " · $b" }.orEmpty())
}.ifEmpty { "No sets logged" }

private val sageInk @Composable get() = if (darkPalette) colors.primary else Color(0xff385f40)
private val sageTint @Composable get() = if (darkPalette) selectedFill else Color(0xffe4eee0)

// A future player owns its controls and can request fullscreen without changing the guide.
internal data class DemoPlayback(
    val fullscreen: Boolean,
    val setFullscreen: (Boolean) -> Unit,
    val speed: Float,
    val toggleSlowMotion: () -> Unit,
    val loop: Boolean = true
)

@Composable
internal fun ExerciseMedia(
    e: Exercise, modifier: Modifier, preview: Boolean = false,
    player: (@Composable BoxScope.(DemoPlayback) -> Unit)? = null
) {
    val paper = if (darkPalette) lerp(colors.surfaceVariant, colors.onBackground, .365f)
        else lerp(colors.surfaceVariant, colors.onBackground, .045f)
    val frame = modifier.clip(corner).background(paper)
    if (player == null) {
        val still = exerciseStill(e.id)
        if (preview || still != null) {
            Image(painterResource(if (preview) exerciseImage(e.id) else requireNotNull(still)),
                if (preview) null else "${e.name} illustration",
                frame.padding(if (preview) 6.dp else 14.dp), contentScale = ContentScale.Fit)
        } else {
            Box(frame, contentAlignment = Alignment.Center) { Hint("Exercise image pending") }
        }
        return
    }
    var full by rememberSaveable(e.id) { mutableStateOf(false) }
    var slow by rememberSaveable(e.id) { mutableStateOf(false) }
    val playback = DemoPlayback(full, { full = it }, if (slow) .5f else 1f, { slow = !slow })
    if (full) Dialog({ full = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(paper)) { player(playback) }
    } else Box(frame) { player(playback) }
}

@Composable
private fun SectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(title, modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
}

@Composable
private fun CommonMistakes(e: Exercise) {
    var open by rememberSaveable(e.id) { mutableStateOf(false) }
    val angle by animateFloatAsState(if (open) -90f else 90f, tween(160), label = "Disclosure")
    HorizontalDivider(color = colors.outline)
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { open = !open }
        .semantics { stateDescription = if (open) "Expanded" else "Collapsed" }
        .heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
        SectionTitle("Common mistakes", Modifier.weight(1f))
        Box(Modifier.rotate(angle)) { Glyph(Symbol.Next, colors.onSurfaceVariant, false) }
    }
    AnimatedVisibility(open, enter = expandVertically(tween(160)) + fadeIn(tween(160)),
        exit = shrinkVertically(tween(160)) + fadeOut(tween(160))) {
        Column(Modifier.padding(bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            e.mistakes.forEachIndexed { index, pair ->
                if (index > 0) HorizontalDivider(color = colors.outline)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    FormLine(pair.mistake, false)
                    FormLine(pair.correction, true)
                }
            }
        }
    }
}

@Composable
private fun FormLine(text: String, correct: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(24.dp).semantics {
            contentDescription = if (correct) "Correction" else "Mistake"
        }, contentAlignment = Alignment.Center) {
            if (correct) Text("✓", color = sageInk, style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clearAndSetSemantics {})
            else Glyph(Symbol.Dismiss, colors.error, false)
        }
        Text(text, style = if (correct) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.labelLarge,
            color = if (correct) colors.onSurface else colors.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MusclesWorked(e: Exercise) {
    val uses = remember(e.id) { e.musclesWorked() }
    var selected by rememberSaveable(e.id) { mutableStateOf<Muscle?>(null) }
    val type = MaterialTheme.typography
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val scale = LocalDensity.current.fontScale
        val columns = ((maxWidth.value + 10) / (118 * scale + 10)).toInt().coerceIn(1, 3)
            .coerceAtMost(uses.size)
        val cardWidth = (maxWidth - 10.dp * (columns - 1)) / columns
        val list = rememberLazyListState()
        Column {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Muscles worked", Modifier.weight(1f))
                if (uses.size > columns) {
                    // A one-pixel remainder can leave the previous card at the viewport edge.
                    val first by remember(list, columns, uses.size) {
                        derivedStateOf {
                            val layout = list.layoutInfo
                            val nearest = layout.visibleItemsInfo.minByOrNull {
                                kotlin.math.abs(it.offset - layout.viewportStartOffset)
                            }
                            (nearest?.index ?: 0).coerceIn(0, uses.size - columns) + 1
                        }
                    }
                    Text(if (columns == 1) "$first of ${uses.size}"
                        else "$first–${first + columns - 1} of ${uses.size}",
                        style = type.labelMedium, color = colors.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(state = list, flingBehavior = rememberSnapFlingBehavior(list, SnapPosition.Start),
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(uses, key = { it.muscle.name }) { use ->
                    Column(Modifier.width(cardWidth).clickable(role = Role.Button,
                        onClickLabel = "Learn about ${use.muscle.title}") { selected = use.muscle }) {
                        FitnessThumbnail(use.muscle.picture, null, Modifier.fillMaxWidth().height(92.dp))
                        Spacer(Modifier.height(5.dp))
                        MuscleLabel(use)
                    }
                }
            }
        }
    }
    val use = uses.firstOrNull { it.muscle == selected } ?: return
    val muscle = use.muscle
    val close = { selected = null }
    ModalBottomSheet(onDismissRequest = close,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.background, contentColor = colors.onBackground,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.outline) }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(use.role, style = type.labelMedium, color = sageInk)
                    Text(muscle.title, Modifier.semantics { heading() }, style = type.headlineMedium)
                }
                IconButton(onClick = close) { Glyph(Symbol.Dismiss) }
            }
            Spacer(Modifier.height(12.dp))
            FitnessThumbnail(muscle.picture, null, Modifier.fillMaxWidth().height(216.dp))
            Text("Location and function", Modifier.padding(top = 18.dp, bottom = 4.dp),
                style = type.labelMedium, color = colors.onSurfaceVariant)
            Text(muscle.location, style = type.bodyLarge)
            Text("In this exercise", Modifier.padding(top = 16.dp, bottom = 4.dp),
                style = type.labelMedium, color = colors.onSurfaceVariant)
            Text(use.function, style = type.bodyLarge)
        }
    }
}

@Composable
private fun MuscleLabel(use: MuscleUse) {
    Text(use.muscle.title, style = MaterialTheme.typography.labelLarge)
    Text(use.muscle.region, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
    Text(use.role, style = MaterialTheme.typography.labelMedium,
        color = if (use.primary) sageInk else colors.onSurfaceVariant)
}

internal val Exercise.listEquipment: String
    get() = if (extraGear.isNotEmpty()) equipment else when (gear) {
        Gear.LegPress, Gear.ChestPress -> "Machine"
        Gear.RowMachine, Gear.Pulldown -> "Cable machine"
        Gear.Treadmill -> "Cardio machine"
        Gear.Band -> "Resistance band"
        Gear.Bells -> if (id == "goblet") "One dumbbell" else "Dumbbell pair"
        else -> gear.label
    }

private val Exercise.equipmentNote: String?
    get() = when (id) {
        "chair" -> "Firm chair against a wall"
        "band" -> "Resistance band with a chest-height anchor"
        "triceps" -> "Resistance band with a high anchor"
        "goblet" -> "One dumbbell"
        "calf" -> "Solid wall for balance"
        else -> null
    }

@Composable
fun ExercisePage(c: Trainer, e: Exercise, w: Workout?, back: () -> Unit) {
    val options = e.alternatives
    val task = w?.tasks?.firstOrNull { it.id == e.id }
    val type = MaterialTheme.typography
    Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
        PageHeader(e.name, back = back)
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
            Column(Modifier.padding(horizontal = 20.dp)) {
                ExerciseMedia(e, Modifier.fillMaxWidth().heightIn(max = 376.dp).aspectRatio(1.04f))
                Spacer(Modifier.height(14.dp))
                if (e.pattern == Pattern.Aerobic) {
                    Text("Regular brisk walking can build stamina and improve heart and lung fitness.",
                        Modifier.padding(bottom = 12.dp), style = type.bodyMedium, color = colors.onSurfaceVariant)
                }
                MusclesWorked(e)
                (e.equipmentNote ?: e.equipment.takeIf { e.requiredGear.isNotEmpty() })?.let {
                    Text(it, Modifier.padding(top = 12.dp), style = type.bodyMedium,
                        color = colors.onSurfaceVariant)
                }
                if (task != null && c.eligible) {
                    Text(task.instructions, Modifier.padding(top = 12.dp),
                        style = type.labelLarge, color = colors.primary)
                }
                HorizontalDivider(Modifier.padding(vertical = 14.dp), color = colors.outline)
                SectionTitle("Before you start")
                e.preparation.forEachIndexed { i, line ->
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.sizeIn(minWidth = 24.dp, minHeight = 24.dp)
                            .background(sageTint, CircleShape),
                            contentAlignment = Alignment.Center) {
                            Text("${i + 1}", style = type.labelMedium, color = sageInk)
                        }
                        Text(line, style = type.bodyLarge)
                    }
                }
                Text(e.safety, Modifier.padding(top = 10.dp, bottom = 12.dp),
                    color = colors.onSurfaceVariant, style = type.bodyMedium)
                CommonMistakes(e)
                if (options.isNotEmpty()) {
                    HorizontalDivider(color = colors.outline)
                    SectionTitle("Alternative exercises", Modifier.padding(top = 16.dp, bottom = 10.dp))
                }
            }
            if (options.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                options.forEach { alt ->
                    Column(Modifier.width(136.dp)
                        .clickable(role = Role.Button) { c.open(alt.id, w?.date) }) {
                        ExerciseMedia(alt, Modifier.fillMaxWidth().height(116.dp), preview = true)
                        Text(alt.name, Modifier.padding(top = 6.dp), style = type.labelLarge)
                    }
                }
            }
            val past = c.j.previous(e.id, w?.date ?: c.today.plusDays(1))
            if (past.isNotEmpty() || !task?.logs.isNullOrEmpty()) Column(
                Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                if (task != null && task.logs.isNotEmpty()) {
                    Label("Recorded sets")
                    task.logs.forEach { log ->
                        Hint(task.copy(logs = listOf(log)).summary() + " · ${log.effort.label}" +
                            if (log.restSeconds != null) " · Rest ${log.restSeconds}s" else "")
                    }
                }
                if (past.isNotEmpty()) Expand("Previous performance") {
                    past.forEach { (day, record) -> Text("${day.date.short()} · ${record.summary()}") }
                }
            }
        }
    }
}
