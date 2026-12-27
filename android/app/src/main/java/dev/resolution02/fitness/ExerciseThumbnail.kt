package dev.resolution02.fitness

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

internal fun exerciseImage(id: String): Int = when (id) {
    "leg" -> R.drawable.exercise_leg
    "chair" -> R.drawable.exercise_chair
    "squat" -> R.drawable.exercise_squat
    "goblet" -> R.drawable.exercise_goblet
    "chest" -> R.drawable.exercise_chest
    "wall" -> R.drawable.exercise_wall
    "knees" -> R.drawable.exercise_knees
    "floor" -> R.drawable.exercise_floor
    "row" -> R.drawable.exercise_row
    "band" -> R.drawable.exercise_band
    "bent" -> R.drawable.exercise_bent
    "lat" -> R.drawable.exercise_lat
    "bridge" -> R.drawable.exercise_bridge
    "rdl" -> R.drawable.exercise_rdl
    "heel" -> R.drawable.exercise_heel
    "deadbug" -> R.drawable.exercise_deadbug
    "press" -> R.drawable.exercise_press
    "curl" -> R.drawable.exercise_curl
    "triceps" -> R.drawable.exercise_triceps
    "calf" -> R.drawable.exercise_calf
    "walk" -> R.drawable.exercise_walk
    "tread" -> R.drawable.exercise_tread
    "roll" -> R.drawable.exercise_roll
    else -> R.drawable.mark
}

@Composable
internal fun ExerciseThumbnail(exercise: Exercise, compact: Boolean = false) {
    FitnessThumbnail(
        exerciseImage(exercise.id),
        if (exerciseStill(exercise.id) != null) "${exercise.name} illustration" else null,
        if (compact) Modifier.size(56.dp) else Modifier.size(72.dp, 64.dp)
    )
}

@Composable
internal fun FitnessThumbnail(resource: Int, description: String?, modifier: Modifier) {
    // Lift the backdrop so charcoal handles and thin cables stay visible at night.
    val paper = if (darkPalette) lerp(colors.surfaceVariant, colors.onBackground, 0.32f)
        else colors.surfaceVariant
    Image(
        painter = painterResource(resource),
        contentDescription = description,
        modifier = modifier.background(paper, corner).padding(2.dp),
        contentScale = ContentScale.Fit
    )
}

internal fun exerciseStill(id: String): Int? = when (id) {
    "leg" -> R.drawable.demo_leg
    "chair" -> R.drawable.demo_chair
    "squat" -> R.drawable.demo_squat
    "goblet" -> R.drawable.demo_goblet
    "chest" -> R.drawable.demo_chest
    "wall" -> R.drawable.demo_wall
    "knees" -> R.drawable.demo_knees
    "floor" -> R.drawable.demo_floor
    "row" -> R.drawable.demo_row
    "band" -> R.drawable.demo_band
    "bent" -> R.drawable.demo_bent
    "lat" -> R.drawable.demo_lat
    "bridge" -> R.drawable.demo_bridge
    "rdl" -> R.drawable.demo_rdl
    "heel" -> R.drawable.demo_heel
    "deadbug" -> R.drawable.demo_deadbug
    "press" -> R.drawable.demo_press
    "curl" -> R.drawable.demo_curl
    "triceps" -> R.drawable.demo_triceps
    "calf" -> R.drawable.demo_calf
    "walk" -> R.drawable.demo_walk
    "tread" -> R.drawable.demo_tread
    "roll" -> R.drawable.demo_roll
    else -> null
}
