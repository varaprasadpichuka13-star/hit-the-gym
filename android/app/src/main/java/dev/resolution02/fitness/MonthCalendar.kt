package dev.resolution02.fitness

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthCalendar(today: LocalDate, chosen: LocalDate, onPick: (LocalDate) -> Unit, dismiss: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val firstDay = WeekFields.of(locale).firstDayOfWeek
    var offset by rememberSaveable { mutableLongStateOf(0L) }
    val month = YearMonth.from(chosen).plusMonths(offset)
    val leading = (month.atDay(1).dayOfWeek.value - firstDay.value + 7) % 7
    val fullDate = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale)

    ModalBottomSheet(onDismissRequest = dismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.background, contentColor = colors.onBackground,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.outline) }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(start = 12.dp, end = 12.dp, bottom = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale)),
                    Modifier.weight(1f).padding(start = 8.dp).semantics {
                        heading()
                        liveRegion = LiveRegionMode.Polite
                    }, style = MaterialTheme.typography.headlineMedium)
                for (direction in listOf(-1, 1)) {
                    IconButton(onClick = { offset += direction }, modifier = Modifier.semantics {
                        contentDescription = if (direction < 0) "Previous month" else "Next month"
                    }) {
                        Box(Modifier.rotate(if (direction < 0) 180f else 0f)) {
                            Glyph(Symbol.Next, labelled = false)
                        }
                    }
                }
            }
            Row(Modifier.padding(vertical = 12.dp)) {
                repeat(7) { index ->
                    Text(firstDay.plus(index.toLong()).getDisplayName(TextStyle.NARROW_STANDALONE, locale),
                        Modifier.weight(1f), textAlign = TextAlign.Center, color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium)
                }
            }
            repeat((leading + month.lengthOfMonth() + 6) / 7) { week ->
                Row {
                    repeat(7) { column ->
                        val day = week * 7 + column - leading + 1
                        if (day !in 1..month.lengthOfMonth()) {
                            Spacer(Modifier.weight(1f))
                        } else {
                            val date = month.atDay(day)
                            val active = date == chosen
                            Box(Modifier.weight(1f).heightIn(min = 48.dp)
                                .selectable(active, role = Role.Button) { onPick(date) }
                                .semantics {
                                    contentDescription = date.format(fullDate)
                                    if (date == today) stateDescription = "Today"
                                }, contentAlignment = Alignment.Center) {
                                if (active) Spacer(Modifier.size(36.dp).background(colors.primary, CircleShape))
                                else if (date == today) Spacer(Modifier.size(36.dp).border(1.dp, colors.primary, CircleShape))
                                Text(day.toString(), Modifier.clearAndSetSemantics {},
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) colors.onPrimary else colors.onBackground)
                            }
                        }
                    }
                }
            }
        }
    }
}
