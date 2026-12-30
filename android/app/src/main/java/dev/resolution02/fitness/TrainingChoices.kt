package dev.resolution02.fitness

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

// A representative isolated view for each group, from the existing anatomical atlas.
internal val TargetMuscle.illustration get() = when (this) {
    TargetMuscle.Chest -> Muscle.Chest
    TargetMuscle.Triceps -> Muscle.Triceps
    TargetMuscle.Lats -> Muscle.Lats
    TargetMuscle.Biceps -> Muscle.Biceps
    TargetMuscle.Shoulders -> Muscle.Side
    TargetMuscle.Abs -> Muscle.Abs
    TargetMuscle.Forearms -> Muscle.Grip
    TargetMuscle.Traps -> Muscle.Traps
    TargetMuscle.Glutes -> Muscle.Glutes
    TargetMuscle.Quads -> Muscle.Quads
    TargetMuscle.Hamstrings -> Muscle.Hamstrings
    TargetMuscle.Calves -> Muscle.Calves
}

// Warm the neutral figure and shift coral towards orange using the red-green difference.
// Only these thumbnails are tinted. Preserve the atlas shading, alpha and highlight masks.
private val ivory = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
    1.04f, 0f, 0f, 0f, 13f,
    .29f, .71f, 0f, 0f, 10f,
    -.36f, .36f, .91f, 0f, 5f,
    0f, 0f, 0f, 1f, 0f
)))

@Composable
internal fun MuscleTargets(p: Profile, change: Change) {
    SetupTitle(p, "Target Muscle Groups", "Which muscle groups do you want to focus on?")
    if (p.completed && p.targets.isEmpty()) Hint("Not set")
    Hint("Choose one or more areas you want to develop.")
    Spacer(Modifier.height(12.dp))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TargetMuscle.entries.forEach { target ->
            val checked = target in p.targets
            val ink = if (checked) selectedInk else colors.onSurface
            val fill by animateColorAsState(if (checked) selectedFill else colors.background, tween(160))
            Row(Modifier.fillMaxWidth().clip(corner).background(fill)
                .border(1.dp, if (checked) selectedEdge else colors.outline, corner)
                .toggleable(checked, role = Role.Checkbox) { change(p.toggle(target)) }
                .heightIn(min = 64.dp).padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(60.dp, 56.dp).clip(corner).background(colors.surfaceVariant),
                    contentAlignment = Alignment.Center) {
                    // The hip view is full length. Frame the hip at the same scale as the thigh views.
                    val zoom = if (target == TargetMuscle.Glutes) 1.8f else 1f
                    Image(painterResource(target.illustration.picture), null,
                        Modifier.size(56.dp).graphicsLayer(scaleX = zoom, scaleY = zoom), colorFilter = ivory)
                }
                Text(target.name, Modifier.weight(1f), color = ink, style = MaterialTheme.typography.labelLarge)
                FocusMark(checked)
            }
        }
    }
}

// A thin add ring fills and the two strokes settle into a check.
@Composable
private fun FocusMark(checked: Boolean) {
    val progress by animateFloatAsState(if (checked) 1f else 0f, tween(180), label = "Muscle selection")
    val edge by animateColorAsState(if (checked) selectedInk else colors.onSurfaceVariant, tween(160))
    val mark by animateColorAsState(if (checked) selectedFill else colors.onSurfaceVariant, tween(160))
    Canvas(Modifier.size(26.dp)) {
        val u = size.width / 26
        drawCircle(edge, 11.5f * u, style = Stroke(1.5f * u))
        drawCircle(edge, 11.5f * u * progress)
        fun point(x: Float, y: Float) = Offset(x * u, y * u)
        val joint = point(13 - 2 * progress, 13 + 4 * progress)
        drawLine(mark, point(8f, 13f), joint, 2 * u, StrokeCap.Round)
        drawLine(mark, joint, point(18 + progress, 13 - 4 * progress), 2 * u, StrokeCap.Round)
        if (progress < 1f) drawLine(mark, point(13f, 8 + 5 * progress),
            point(13f, 18 - 5 * progress), 2 * u, StrokeCap.Round, alpha = 1 - progress)
    }
}

private val Experience.description get() = when (this) {
    Experience.Beginner -> "New to strength training or still learning exercise technique."
    Experience.Intermediate -> "Comfortable with regular workouts and established exercise technique."
    Experience.Advanced -> "Experienced with consistent resistance training and established lifting technique."
}

internal fun GymProgram.availabilityNote(p: Profile, screen: Screening): String? {
    val conflict = (p.days != null && p.days != 0 && p.days != gymDays.size) ||
        (screen.days.isNotEmpty() && screen.days != gymDays)
    val required = gymDays.joinToString(", ") { it.name.take(3).lowercase().replaceFirstChar(Char::uppercase) }
    return when {
        conflict -> "Your availability doesn’t match. This plan needs $required. The schedule stays fixed."
        p.days == null || p.days == 0 || screen.days.isEmpty() ->
            "$required · $GYM_TARGET_MINUTES min per workout"
        else -> null
    }
}

internal fun Profile.recommendation(screen: Screening): GymProgram? =
    if (screen.warning(this) != null || age == null || age !in ages) null else gymProgram(experience)

private fun guidance(goal: Goal?) = when (goal) {
    Goal.Consistency -> "Use the same gym days each week. Keep recovery days free."
    Goal.Strength -> "Track your lifts. Keep the prescribed reps and rests."
    Goal.Muscle -> "Track your sets and reps. Keep the planned recovery days."
    Goal.Fitness -> "Follow the whole week, including recovery days."
    Goal.Lose -> "Track workout consistency alongside changes in weight."
    Goal.Other, null -> null
}

@Composable
internal fun ExperienceChoices(p: Profile, screen: Screening?, change: Change) {
    SetupTitle(p, "Your Experience", "How experienced are you with workouts?")
    if (p.completed && p.experience == null) {
        Hint("Not set")
        Hint("Choose your experience to see your weekly plan.")
    }
    val program = screen?.let { p.recommendation(it) }
    val preview = if (screen != null && screen.warning(p) == null) gymProgram(p.experience) else null
    Column(Modifier.selectableGroup().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Experience.entries.forEach { level ->
            val active = level == p.experience
            val ink = if (active) selectedInk else colors.onSurface
            Row(Modifier.fillMaxWidth().clip(corner).background(if (active) selectedFill else colors.background)
                .border(1.dp, if (active) selectedEdge else colors.outline, corner)
                .selectable(active, role = Role.RadioButton) { change(p.copy(experience = level)) }
                .heightIn(min = 56.dp).padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RadioButton(active, onClick = null, colors = RadioButtonDefaults.colors(
                    selectedColor = ink, unselectedColor = colors.onSurfaceVariant))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(level.name.uppercase(), color = ink, style = MaterialTheme.typography.labelLarge)
                    if (active && preview != null) {
                        val label = if (program == null) "Program preview" else "Recommended"
                        Text("$label · ${preview.gymDays.size} days/week",
                            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            color = ink, style = MaterialTheme.typography.labelLarge)
                    }
                    Text(level.description, color = if (active) ink else colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
    if (p.experience == null) return
    if (screen == null) {
        Hint("Waiting for your saved training checks.")
        return
    }
    if (program == null) {
        Hint(screen.warning(p) ?: "Set your age in About You to see your recommendation.", true)
        return
    }
    Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        program.availabilityNote(p, screen)?.let { Hint(it) }
        guidance(screen.goal(p))?.let { Hint(it) }
    }
}
