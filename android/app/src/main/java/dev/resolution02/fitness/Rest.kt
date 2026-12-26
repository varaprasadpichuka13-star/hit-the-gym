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
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun TimerSignal(clock: Countdown) {
    LaunchedEffect(clock) {
        if (clock.start == null) return@LaunchedEffect
        val wait = clock.remaining(tick())
        if (wait == 0L) return@LaunchedEffect
        delay(wait)
        val tone = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 45) }.getOrNull()
        try {
            tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 200)
            delay(300)
        } finally {
            tone?.release()
        }
    }
}

@Composable
fun TimerPage(c: Trainer) {
    Heading(if (c.j.clock.restSince == null) "Rest timer" else "Between sets")
    RestControls(c)
    if (c.j.active != null) Link("Return to workout") { c.show(null) }
}

@Composable
fun RestControls(c: Trainer) {
    val clock = c.j.clock
    val ms by produceState(clock.remaining(tick()), clock) {
        value = clock.remaining(tick())
        while (clock.start != null && value > 0) {
            delay(minOf(value, 250L))
            value = clock.remaining(tick())
        }
    }
    val seconds = (ms + 999) / 1000
    val running = clock.start != null && ms > 0
    fun command(op: ClockOp) = c.act(TrainerAction.Clock(op))
    Column(Modifier.fillMaxWidth().clip(corner).background(colors.surfaceVariant).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Hint(if (seconds == 0L) "Rest over · take longer if needed" else "Rest · ${clock.seconds} seconds")
        Text("%02d:%02d".format(seconds / 60, seconds % 60),
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 48.sp, lineHeight = 60.sp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Choice("−15s", false) { command(ClockOp.Less) }
            Choice("Reset", false) { command(ClockOp.Reset) }
            Choice("+15s", false) { command(ClockOp.More) }
        }
        val paused = c.j.active?.phase == Phase.Paused
        Action(when {
            running -> "Pause"
            ms in 1 until clock.seconds * 1000L -> "Resume"
            else -> "Start timer"
        }, !paused) { command(if (running) ClockOp.Pause else ClockOp.Start) }
        if (paused) Hint("Resume your workout to start the timer.")
    }
}
