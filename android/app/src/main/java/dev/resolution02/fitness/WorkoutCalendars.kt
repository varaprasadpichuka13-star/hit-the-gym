package dev.resolution02.fitness

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields

@Composable
private fun DayMark(training: Boolean, ink: Color, phase: Phase?) {
    Canvas(Modifier.size(18.dp)) {
        val u = size.width / 20f
        if (phase == Phase.Completed) {
            drawLine(ink, Offset(2*u, 10*u), Offset(8*u, 16*u), 2*u, StrokeCap.Round)
            drawLine(ink, Offset(8*u, 16*u), Offset(18*u, 4*u), 2*u, StrokeCap.Round)
        } else if (phase == Phase.Active || phase == Phase.Paused || phase == Phase.Partial) {
            drawCircle(ink, 8*u, style = Stroke(2*u))
            drawCircle(ink, 3*u)
        } else if (training) {
            fun line(x: Int, y: Int, end: Int) =
                drawLine(ink, Offset(x*u, y*u), Offset(x*u, end*u), 2*u, StrokeCap.Round)
            drawLine(ink, Offset(u, 10*u), Offset(19*u, 10*u), 2*u)
            line(3, 7, 13)
            line(6, 5, 15)
            line(14, 5, 15)
            line(17, 7, 13)
        } else {
            drawPath(Path().apply {
                moveTo(8*u, 3*u)
                cubicTo(0f, 6*u, 3*u, 18*u, 11*u, 17*u)
                quadraticTo(15*u, 17*u, 17*u, 13*u)
                cubicTo(11*u, 15*u, 6*u, 9*u, 8*u, 3*u)
                close()
            }, ink, style = Stroke(1.6f*u))
        }
    }
}

@Composable
fun WeeklyPlan(c: Trainer, viewed: (LocalDate) -> Unit = {}, setup: () -> Unit) {
    val program = gymProgram(c.p.experience)
    if (program == null) {
        Heading("Set up your week")
        Hint("Choose your experience in Fitness Profile to see your weekly plan.")
        Spacer(Modifier.height(16.dp))
        Action("Open Fitness Profile", run = setup)
        return
    }
    val locale = LocalConfiguration.current.locales[0]
    val start = c.today.with(DayOfWeek.MONDAY)
    val week = (0L..6L).map(start::plusDays)
    val eligible = c.eligible
    val weekly = week.associateWith { date ->
        if (eligible) c.j.on(date) else c.j.sessions.singleOrNull { w ->
            w.date == date && w.level == program.level && w.hasProgress &&
                (w.matchesTargets(program.dayFor(date.dayOfWeek, 1, false)) ||
                    w.matchesTargets(program.days.getValue(date.dayOfWeek)))
        }
    }
    val windowWidth = LocalWindowInfo.current.containerSize.width
    val compact = with(LocalDensity.current) { windowWidth < 360.dp.roundToPx() || fontScale > 1.15f }
    var fullSets by rememberSaveable(program.id, c.j.beginnerStart) { mutableStateOf(c.j.beginnerWeek(c.today) >= 3) }
    if (!c.eligible) {
        Heading("${c.p.experience?.name} program preview")
        Hint(c.j.activationIssue(c.p) ?: "Finish Fitness Profile to check your program.")
    }
    var chosen by rememberSaveable(c.today, c.j.signature) {
        mutableStateOf((0L..6L).map { c.today.plusDays(it).dayOfWeek }.first { it in program.gymDays })
    }
    LaunchedEffect(chosen) { viewed(start.with(chosen)) }
    Row(Modifier.fillMaxWidth()) {
        repeat(7) { index ->
            val date = start.plusDays(index.toLong())
            val day = date.dayOfWeek
            val selected = day == chosen
            val draft = program.days.getValue(day)
            val training = weekly[date] != null || !eligible && draft.session
            val phase = weekly[date]?.phase
            val fill by animateColorAsState(if (selected) colors.primary else colors.background, tween(160))
            val ink by animateColorAsState(when {
                selected -> colors.onPrimary
                training -> colors.onBackground
                else -> colors.onSurfaceVariant
            }, tween(160))
            Column(Modifier.weight(1f).padding(horizontal = 1.dp).clip(corner).background(fill)
                .selectable(selected, role = Role.Button) { chosen = day }
                .semantics {
                    contentDescription = day.getDisplayName(TextStyle.FULL, locale)
                    stateDescription = when {
                        phase != null && phase != Phase.Planned -> phase.name
                        training && date > c.today -> "Upcoming · ${draft.title}"
                        training && eligible -> "Workout day · ${weekly[date]?.title}"
                        training -> "Workout preview · ${draft.title}"
                        else -> draft.title
                    }
                }.padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(day.getDisplayName(TextStyle.SHORT, locale).take(if (compact) 2 else 3), color = ink,
                    style = MaterialTheme.typography.labelMedium, maxLines = 1)
                Text(date.dayOfMonth.toString(), color = ink, style = MaterialTheme.typography.labelLarge)
                DayMark(training, ink, phase)
            }
        }
    }
    if (program.level == Experience.Beginner) BeginnerWeekChoice(c)
    HorizontalDivider(Modifier.padding(top = 16.dp), color = colors.outline)
    Crossfade(chosen, animationSpec = tween(160), label = "Weekday") { day ->
        val date = start.plusDays(day.value - 1L)
        val workout = weekly[date]
        val draft = program.dayFor(day, if (fullSets) 3 else 1, fullSets)
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                val title = when {
                    workout != null -> workout.title
                    !c.eligible || !draft.session -> draft.title
                    else -> "Rest day"
                }
                Text(title, Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.titleLarge)
                if (c.eligible && workout != null && !workout.manual) Hint("~${workout.minutes} min")
            }
            if (workout != null) {
                if (workout.finished || workout.phase != Phase.Planned) Hint(
                    if (workout.finished) "Completed" else workout.phase.name
                )
                workout.tasks.forEach { task ->
                    val status = when {
                        task.skipped -> " · Skipped"
                        task.complete -> " · Done"
                        else -> ""
                    }
                    MovementRow(task.exercise, task.instructions + status) { c.open(task.id, date) }
                }
                if (c.eligible && date == c.today && c.j.active == null && workout.phase == Phase.Planned &&
                    workout.tasks.none { it.checked } && c.j.compatibleWorkout(c.p, workout)) Start(c, workout)
            } else if (!c.eligible && draft.session) {
                if (date > c.today) Hint("Upcoming")
                if (program.level == Experience.Beginner) {
                    Hint("Preview sets")
                    ChoiceGroup(listOf(false, true), setOf(fullSets),
                        { if (it) "Week 3+" else "Weeks 1–2" }) { fullSets = it }
                    if (fullSets) Hint("Use these sets only if you’ve recovered well. Otherwise keep two sets.")
                }
                draft.work.forEach { item ->
                    MovementRow(item.exercise, item.instructions) { c.open(item.id, null) }
                }
            }
            if (draft.session) {
                HorizontalDivider(Modifier.padding(top = 12.dp), color = colors.outline)
                Label("Training guidance")
                Hint(program.level.trainingNotes)
                Label("Session target · 60 min")
                Hint(program.timing.description)
                if (!eligible) Hint("Actual time varies. Guided sessions are waiting for approved routines and safety checks.")
            }
        }
    }
    if (c.eligible && c.j.active == null) {
        val choices = week.filter { date ->
            date >= c.today && weekly[date]?.let { !it.hasProgress && c.j.compatibleWorkout(c.p, it) } == true
        }
        if (choices.size >= 2) SwapWorkoutDays(c, choices, weekly)
    }
}

@Composable
private fun SwapWorkoutDays(c: Trainer, dates: List<LocalDate>, week: Map<LocalDate, Workout?>) {
    var open by rememberSaveable { mutableStateOf(false) }
    Link("Swap Workout Days") { open = true }
    if (!open) return
    var first by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var second by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var scope by rememberSaveable { mutableStateOf(SwapScope.ThisWeek) }
    val a = dates.firstOrNull { it == first }
    val b = dates.firstOrNull { it == second && it != a }
    val issue = if (a != null && b != null) c.j.swapIssue(a, b, c.today, scope) else null
    val label: (LocalDate) -> String = { "${it.short()} · ${week[it]?.title.orEmpty()}" }
    AlertDialog(onDismissRequest = { open = false }, title = { Text("Swap Workout Days") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Label("First workout")
            ChoiceGroup(dates, setOfNotNull(a), label) { first = it }
            if (a != null) {
                Label("Second workout")
                ChoiceGroup(dates - a, setOfNotNull(b), label) { second = it }
            }
            ChoiceGroup(SwapScope.entries, setOf(scope),
                { if (it == SwapScope.ThisWeek) "This week only" else "Every week" }) { scope = it }
            issue?.let { Hint(it, true) }
        }
    }, confirmButton = {
        TextButton(enabled = a != null && b != null && issue == null, onClick = {
            c.act(TrainerAction.Swap(requireNotNull(b), scope), requireNotNull(a))
            open = false
        }) { Text("Confirm swap") }
    }, dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } })
}

@Composable
private fun MovementRow(exercise: Exercise, detail: String, open: (() -> Unit)? = null) {
    val action = if (open == null) Modifier else Modifier.clickable(role = Role.Button, onClick = open)
    Row(Modifier.fillMaxWidth().clip(corner).then(action).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        ExerciseThumbnail(exercise)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(exercise.name, style = MaterialTheme.typography.labelLarge)
            Hint(detail)
        }
        if (open != null) Glyph(Symbol.Next, colors.onSurfaceVariant, labelled = false)
    }
}

// No use of Journal.on(), template durations or time between log timestamps here.
// A dated entry with neither a checkmark nor a logged set is not activity.
internal val Task.recorded get() = checked || logs.isNotEmpty()
internal val Workout.finished get() = phase == Phase.Completed ||
    (phase == Phase.Planned && tasks.any { !it.skipped } && tasks.all { it.skipped || it.complete })

internal class HistorySummary(sessions: List<Workout>, today: LocalDate) {
    val days = sessions.filter { it.date <= today && it.tasks.any(Task::recorded) }.associateBy { it.date }
    val completed = days.values.count(Workout::finished)
    val loggedMinutes = days.values.sumOf { workout ->
        workout.tasks.filter { it.exercise.timed }.sumOf { task -> task.logs.sumOf { it.count.toLong() } }
    }
    val minutesLabel = if (days.isNotEmpty() && loggedMinutes == 0L) "—" else loggedMinutes.toString()
}

@Composable
private fun RowScope.Statistic(value: String, label: String) {
    Column(Modifier.weight(1f).semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium)
        Text(label, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant)
    }
}

@Composable
fun History(c: Trainer, initial: LocalDate?, viewed: (LocalDate) -> Unit = {}) {
    val stats = remember(c.j.sessions, c.today) { HistorySummary(c.j.sessions, c.today) }
    var selected by rememberSaveable(initial) { mutableStateOf(initial ?: stats.days.keys.maxOrNull() ?: c.today) }
    LaunchedEffect(selected) { viewed(selected) }
    val month = YearMonth.from(selected)
    val locale = LocalConfiguration.current.locales[0]
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Statistic(stats.completed.toString(), "Completed")
        VerticalDivider(Modifier.height(32.dp), color = colors.outline)
        Statistic(stats.minutesLabel, "Logged minutes")
        VerticalDivider(Modifier.height(32.dp), color = colors.outline)
        Statistic(stats.days.size.toString(), "Active days")
    }
    HorizontalDivider(Modifier.padding(top = 12.dp, bottom = 8.dp), color = colors.outline)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale)),
            Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        for (offset in listOf(-1L, 1L)) {
            IconButton(onClick = {
                val target = month.plusMonths(offset)
                selected = stats.days.keys.filter { YearMonth.from(it) == target }.maxOrNull()
                    ?: if (target == YearMonth.from(c.today)) c.today else target.atDay(1)
            }, modifier = Modifier.semantics {
                contentDescription = if (offset < 0) "Previous month" else "Next month"
            }) {
                Box(Modifier.rotate(if (offset < 0) 180f else 0f)) { Glyph(Symbol.Next, labelled = false) }
            }
        }
    }
    Crossfade(month, animationSpec = tween(160), label = "History month") { visible ->
        ActivityCalendar(visible, selected, c.today, stats.days.keys) { selected = it }
    }
    HorizontalDivider(Modifier.padding(top = 8.dp, bottom = 16.dp), color = colors.outline)
    if (stats.days.isEmpty()) {
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text("No workouts yet", style = MaterialTheme.typography.titleLarge)
            Hint("Check off an exercise on Today to start.")
        }
        return
    }
    Crossfade(selected, animationSpec = tween(160), label = "Activity date") { date ->
        val workout = stats.days[date]
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(date.format(DateTimeFormatter.ofPattern("EEE, d MMM", locale)),
                    Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                if (workout != null) Hint(when {
                    workout.finished -> "Completed"
                    workout.phase == Phase.Stopped -> "Stopped"
                    workout.phase == Phase.Paused -> "Paused"
                    workout.date == c.today && (workout.ongoing || workout.phase == Phase.Planned) -> "In progress"
                    else -> "Partly done"
                })
            }
            if (workout == null) Hint("No activity recorded")
            else workout.tasks.filter(Task::recorded).forEach { task ->
                MovementRow(task.exercise, if (task.logs.isEmpty()) "Checked off" else task.summary()) {
                    c.open(task.id, date)
                }
            }
        }
    }
}

@Composable
private fun ActivityCalendar(month: YearMonth, chosen: LocalDate, today: LocalDate,
                             activity: Set<LocalDate>, pick: (LocalDate) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val first = WeekFields.of(locale).firstDayOfWeek
    val leading = (month.atDay(1).dayOfWeek.value - first.value + 7) % 7
    val label = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale)
    Column {
        Row(Modifier.padding(vertical = 6.dp)) {
            repeat(7) { index ->
                Text(first.plus(index.toLong()).getDisplayName(TextStyle.NARROW_STANDALONE, locale),
                    Modifier.weight(1f), textAlign = TextAlign.Center, color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium)
            }
        }
        repeat((leading + month.lengthOfMonth() + 6) / 7) { week ->
            Row {
                repeat(7) { column ->
                    val n = week * 7 + column - leading + 1
                    if (n !in 1..month.lengthOfMonth()) Spacer(Modifier.weight(1f))
                    else {
                        val date = month.atDay(n)
                        val selected = date == chosen
                        val logged = date in activity
                        val fill by animateColorAsState(if (selected) colors.primary else Color.Transparent, tween(160))
                        val ink by animateColorAsState(if (selected) colors.onPrimary else colors.onBackground, tween(160))
                        Box(Modifier.weight(1f).heightIn(min = 48.dp).clip(corner)
                            .selectable(selected, role = Role.Button) { pick(date) }
                            .semantics {
                                contentDescription = date.format(label)
                                stateDescription = if (logged) "Workout recorded" else "No activity"
                            }, contentAlignment = Alignment.Center) {
                            val edge = if (date == today && !selected) Modifier.border(1.dp, colors.primary, CircleShape) else Modifier
                            Box(Modifier.size(38.dp).then(edge).background(fill, CircleShape),
                                contentAlignment = Alignment.Center) {
                                Text(n.toString(), Modifier.clearAndSetSemantics {},
                                    color = ink, style = MaterialTheme.typography.labelLarge)
                                if (logged) Spacer(Modifier.align(Alignment.BottomCenter)
                                    .padding(bottom = 4.dp).size(5.dp).background(ink, CircleShape))
                            }
                        }
                    }
                }
            }
        }
    }
}
