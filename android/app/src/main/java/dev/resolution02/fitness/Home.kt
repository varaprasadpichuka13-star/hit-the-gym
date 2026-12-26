package dev.resolution02.fitness

import android.content.*
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val tabs = listOf(Symbol.Today, Symbol.Category, Symbol.Timer)
private enum class MenuPage(val title: String) {
    Profile("Fitness Profile"), Appearance("Appearance")
}

@Composable
fun Home(p: Profile, change: Change, store: JournalStore) {
    val journal by store.state.collectAsState()
    val problem by store.problem.collectAsState()
    val saving by store.busy.collectAsState()
    val date = localDay()
    var search by rememberSaveable { mutableStateOf(false) }
    var detail by rememberSaveable { mutableStateOf<String?>(null) }
    var source by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var tab by rememberSaveable { mutableStateOf(Symbol.Today) }
    var picked by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var page by rememberSaveable { mutableStateOf<MenuPage?>(null) }
    val pages = rememberSaveableStateHolder()
    val j = journal
    if (problem != null) AlertDialog(onDismissRequest = {}, title = { Text("Check your workout") },
        text = { Text(problem.orEmpty()) }, confirmButton = {
            TextButton(onClick = { store.reload() }) { Text("Reload") }
        })
    if (j == null) {
        CircularProgressIndicator()
        return
    }
    val trainer = Trainer(p, j, date, store, change, { id, day -> detail = id; source = day },
        { picked = it; tab = Symbol.Today })
    TimerSignal(j.clock)
    LaunchedEffect(j.through, date, menuOpen, j.signature, j.active?.date, saving) {
        if (!saving && !menuOpen && j.screen.ready(p) && j.signature == j.screen.key(p) &&
            j.active == null && (j.through?.isBefore(date.plusDays(7)) == true || j.needsReturnCheck(date)))
            trainer.act(TrainerAction.Generate)
    }
    BackHandler(detail != null || page != null || menuOpen || tab != Symbol.Today) {
        when {
            detail != null -> detail = null
            page != null -> page = null
            menuOpen -> menuOpen = false
            else -> tab = Symbol.Today
        }
    }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (detail != null) {
            ExercisePage(trainer, library.getValue(detail!!), source?.let(j::on)) { detail = null }
        } else if (page == MenuPage.Profile) {
            FitnessProfile(p, change, trainer) { page = null }
        } else if (page == MenuPage.Appearance) {
            Appearance(p.dark == true, { change(p.copy(dark = it)) }) { page = null }
        } else if (menuOpen) {
            MenuScreen({ page = it }) { menuOpen = false }
        } else {
            Header(tab == Symbol.Today, date, picked, { picked = it }, {
                tab = Symbol.Category
                search = !search
            }) { menuOpen = true }
            Box(Modifier.weight(1f).widthIn(max = 560.dp).fillMaxWidth()) {
                pages.SaveableStateProvider(tab.name) {
                    when (tab) {
                        Symbol.Category -> Catalogue(trainer, search)
                        Symbol.Timer -> ScrollPage { TimerPage(trainer) }
                        else -> key(picked, j.active?.index, j.active?.phase, j.clock.restSince) {
                            ScrollPage {
                                TodayPage(trainer, picked ?: date)
                                if (p.showProfileReminder) {
                                    Spacer(Modifier.height(16.dp))
                                    ProfileReminder({ page = MenuPage.Profile }) {
                                        change(p.copy(profileReminderDismissed = true))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            BottomTabs(tab) { tab = it }
        }
    }
}

@Composable
private fun Header(showDate: Boolean, date: LocalDate, picked: LocalDate?, select: (LocalDate?) -> Unit,
                   search: () -> Unit, openMenu: () -> Unit) {
    Row(Modifier.widthIn(max = 560.dp).fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = openMenu) { Glyph(Symbol.Menu) }
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            if (showDate) DateHeading(date, picked, select)
        }
        IconButton(onClick = search) { Glyph(Symbol.Search) }
        IconButton(enabled = false, onClick = {}) { Glyph(Symbol.Notifications, colors.onSurfaceVariant) }
    }
}

@Composable
private fun localDay(): LocalDate {
    val context = LocalContext.current
    val lifecycle = (LocalActivity.current as LifecycleOwner).lifecycle
    var date by remember { mutableStateOf(LocalDate.now()) }
    DisposableEffect(context, lifecycle) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) { date = LocalDate.now() }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) date = LocalDate.now()
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            context.unregisterReceiver(receiver)
        }
    }
    return date
}

@Composable
private fun RowScope.DateHeading(date: LocalDate, picked: LocalDate?, select: (LocalDate?) -> Unit) {
    val shown = picked ?: date
    LaunchedEffect(date, picked) {
        if (picked == date) select(null)
    }
    val month = shown.format(DateTimeFormatter.ofPattern("MMM"))
    var calendar by rememberSaveable { mutableStateOf(false) }
    if (calendar) MonthCalendar(date, shown, onPick = {
        select(it.takeUnless { day -> day == date })
        calendar = false
    }) { calendar = false }
    Row(Modifier.weight(1f, fill = false).clip(corner).clickable(role = Role.Button, onClickLabel = "Open calendar") { calendar = true }
        .heightIn(min = 48.dp).padding(horizontal = 8.dp).semantics { heading() },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(contentAlignment = Alignment.BottomCenter) {
            Text(shown.dayOfMonth.toString(), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.width(16.dp).height(2.dp).background(colors.primary, CircleShape))
        }
        Text(month, style = MaterialTheme.typography.titleLarge, color = colors.onSurfaceVariant)
    }
    if (shown != date) {
        TextButton(onClick = { select(null) }, modifier = Modifier.heightIn(min = 48.dp)
            .semantics { contentDescription = "Return to today" }) {
            Text("Today", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun BottomTabs(active: Symbol, select: (Symbol) -> Unit) {
    HorizontalDivider(color = colors.outline)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val slot = maxWidth / tabs.size
        val x by animateDpAsState(slot * tabs.indexOf(active), tween(240), label = "Tab position")
        Spacer(Modifier.offset(x = x + slot / 2 - 16.dp).size(32.dp, 3.dp).background(colors.primary, CircleShape))
        Row(Modifier.fillMaxWidth().selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
            tabs.forEach { tab ->
                val current = tab == active
                val ink by animateColorAsState(if (current) colors.primary else colors.onSurfaceVariant,
                    tween(160), label = "Tab color")
                Column(Modifier.weight(1f).selectable(current, role = Role.Tab, onClick = { select(tab) })
                    .heightIn(min = 68.dp).padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)) {
                    Glyph(tab, ink, labelled = false)
                    Text(tab.name, style = MaterialTheme.typography.labelMedium, color = ink)
                }
            }
        }
    }
}

@Composable
private fun ProfileReminder(open: () -> Unit, dismiss: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(corner).background(colors.surfaceVariant)
        .clickable(role = Role.Button, onClick = open).heightIn(min = 56.dp).padding(start = 16.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text("Complete your fitness profile", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
        IconButton(onClick = dismiss) { Glyph(Symbol.Dismiss, colors.onSurfaceVariant) }
    }
}

@Composable
fun PageHeader(title: String, back: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = back) { Glyph(Symbol.Back) }
        Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
private fun FitnessProfile(p: Profile, change: Change, trainer: Trainer, back: () -> Unit) {
    Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
        PageHeader(MenuPage.Profile.title, back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp)) {
            Measurements(p, change)
            HorizontalDivider(Modifier.padding(vertical = 20.dp), color = colors.outline)
            Goals(p, change)
            HorizontalDivider(Modifier.padding(vertical = 24.dp), color = colors.outline)
            Routine(p, change)
            HorizontalDivider(Modifier.padding(vertical = 20.dp), color = colors.outline)
            Expand("Training preferences & health") { ScreeningFields(trainer, all = true) }
        }
    }
}

@Composable
private fun MenuScreen(open: (MenuPage) -> Unit, back: () -> Unit) {
    Column(Modifier.widthIn(max = 560.dp).fillMaxSize().verticalScroll(rememberScrollState())) {
        PageHeader("Menu", back)
        MenuPage.entries.forEachIndexed { index, page ->
            if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = colors.outline)
            Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = { open(page) })
                .heightIn(min = 60.dp).padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(page.title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                Glyph(Symbol.Next, colors.onSurfaceVariant, labelled = false)
            }
        }
    }
}

@Composable
private fun Appearance(dark: Boolean, setDark: (Boolean) -> Unit, back: () -> Unit) {
    Column(Modifier.widthIn(max = 560.dp).fillMaxSize().verticalScroll(rememberScrollState())) {
        PageHeader(MenuPage.Appearance.title, back)
        Column(Modifier.selectableGroup()) {
            listOf(false, true).forEach { option ->
                Row(Modifier.fillMaxWidth().selectable(dark == option, role = Role.RadioButton,
                    onClick = { if (dark != option) setDark(option) }).heightIn(min = 52.dp)
                    .padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (option) "Dark" else "Light", Modifier.weight(1f))
                    RadioButton(selected = dark == option, onClick = null)
                }
            }
        }
    }
}
