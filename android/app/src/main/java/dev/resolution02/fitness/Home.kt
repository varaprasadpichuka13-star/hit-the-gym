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
import kotlinx.coroutines.flow.catch
import java.time.format.DateTimeFormatter

private val tabs = listOf(Symbol.Today, Symbol.Food, Symbol.Category, Symbol.Timer)
private enum class MenuPage(val title: String) {
    Profile("Fitness Profile"), Weekly("Weekly plan"), History("Workout history"), Appearance("Appearance")
}

@Composable
fun Home(p: Profile, change: Change, store: JournalStore, preview: () -> Unit) {
    val journal by store.state.collectAsState()
    val problem by store.problem.collectAsState()
    val saving by store.busy.collectAsState()
    val date = localDay()
    var detail by rememberSaveable { mutableStateOf<String?>(null) }
    var source by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var tab by rememberSaveable { mutableStateOf(Symbol.Today) }
    var picked by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var page by rememberSaveable { mutableStateOf<MenuPage?>(null) }
    var record by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var viewedDay by remember(page, date) { mutableStateOf(date) }
    val pages = rememberSaveableStateHolder()
    val weeklyScroll = rememberSaveable(page, saver = ScrollState.Saver) { ScrollState(0) }
    val j = journal
    if (problem != null) AlertDialog(onDismissRequest = {}, title = { Text("Check your workout") },
        text = { Text(problem.orEmpty()) }, confirmButton = {
            TextButton(onClick = { store.reload() }) { Text("Reload") }
        })
    if (j == null) {
        CircularProgressIndicator()
        return
    }
    var trail by rememberSaveable { mutableStateOf(emptyList<String>()) }
    fun backFromExercise() {
        detail = trail.lastOrNull()
        trail = trail.dropLast(1)
    }
    val trainer = Trainer(p, j, date, store, change, { id, day ->
        detail?.let { trail = trail + it }
        detail = id
        source = day
    },
        { picked = it; tab = Symbol.Today })
    LaunchedEffect(page) {
        if (page == null) pages.removeState(MenuPage.Weekly.name)
    }
    TimerSignal(j.clock)
    // Wait until profile editing ends so multiple changes produce one saved week.
    LaunchedEffect(page, p, j, saving, problem, date) {
        if (page != MenuPage.Profile && !saving && problem == null && j.active == null &&
            j.canActivate(p) && !trainer.eligible) trainer.act(TrainerAction.Generate)
    }
    BackHandler(detail != null || page != null || menuOpen || tab != Symbol.Today) {
        when {
            detail != null -> backFromExercise()
            page != null -> { record = null; page = null }
            menuOpen -> menuOpen = false
            else -> tab = Symbol.Today
        }
    }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (detail != null) {
            val workout = source?.let(j::on)
            key(detail) { ExercisePage(trainer, library.getValue(detail!!), workout, ::backFromExercise) }
        } else if (page == MenuPage.Profile) {
            FitnessProfile(p, change, trainer) { page = null }
        } else if (page == MenuPage.Weekly || page == MenuPage.History) {
            Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
                PageHeader(page!!.title) { record = null; page = null }
                key(page) {
                    val scroll = if (page == MenuPage.Weekly) weeklyScroll else rememberScrollState()
                    Column(Modifier.weight(1f).verticalScroll(scroll)
                        .padding(horizontal = 20.dp, vertical = 8.dp)) {
                        if (page == MenuPage.Weekly) pages.SaveableStateProvider(MenuPage.Weekly.name) {
                            WeeklyPlan(trainer, viewed = { viewedDay = it }) { page = MenuPage.Profile }
                        }
                        else History(trainer, record) { viewedDay = it }
                    }
                }
            }
        } else if (page == MenuPage.Appearance) {
            Appearance(p.dark == true, { change(p.copy(dark = it)) }) { page = null }
        } else if (menuOpen) {
            MenuScreen({ page = it }, preview) { menuOpen = false }
        } else {
            if (tab != Symbol.Category) Header(tab == Symbol.Today, date, picked, { picked = it }) { menuOpen = true }
            Box(Modifier.weight(1f).widthIn(max = 560.dp).fillMaxWidth()) {
                pages.SaveableStateProvider(tab.name) {
                    when (tab) {
                        Symbol.Category -> Catalogue(trainer) { menuOpen = true }
                        Symbol.Food -> ScrollPage { Heading("Food") }
                        Symbol.Timer -> ScrollPage { TimerPage(trainer) }
                        else -> key(date, picked, j.active?.index, j.active?.phase, j.clock.restSince) {
                            ScrollPage {
                                TodayPage(trainer, picked ?: date, {
                                    menuOpen = true
                                    page = MenuPage.Profile
                                }, {
                                    menuOpen = true
                                    page = MenuPage.Weekly
                                })
                            }
                        }
                    }
                }
            }
            BottomTabs(tab) { tab = it }
        }
    }
    val screen = when {
        detail != null -> "Exercise"
        page != null -> page!!.title
        menuOpen -> "Menu"
        else -> tab.name
    }
    val day = when (screen) {
        "Exercise" -> source ?: date
        "Today" -> picked ?: date
        "Weekly plan", "Workout history" -> viewedDay
        else -> date
    }
    val checklist = remember(store) { store.checklist.catch { /* Leave the count unknown on read failure. */ } }
    val marks by checklist.collectAsState(initial = null)
    CoachButton(CoachContext(screen, p, j, day, date, detail, marks), if (menuOpen || detail != null) 12 else 76)
}

@Composable
private fun Header(showDate: Boolean, date: LocalDate, picked: LocalDate?, select: (LocalDate?) -> Unit,
                   openMenu: () -> Unit) {
    Row(Modifier.widthIn(max = 560.dp).fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = openMenu) { Glyph(Symbol.Menu) }
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            if (showDate) DateHeading(date, picked, select)
        }
        IconButton(enabled = false, onClick = {}) { Glyph(Symbol.Search, colors.onSurfaceVariant) }
        IconButton(enabled = false, onClick = {}) { Glyph(Symbol.Notifications, colors.onSurfaceVariant) }
        Spacer(Modifier.width(56.dp))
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
fun PageHeader(title: String, reserveAssistant: Boolean = true, back: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = back) { Glyph(Symbol.Back) }
        Text(title, Modifier.padding(end = if (reserveAssistant) 60.dp else 0.dp).semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
private fun FitnessProfile(p: Profile, change: Change, trainer: Trainer, back: () -> Unit) {
    Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
        PageHeader(MenuPage.Profile.title, back = back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp)) {
            Measurements(p, change)
            HorizontalDivider(Modifier.padding(vertical = 20.dp), color = colors.outline)
            Goals(p, change)
            HorizontalDivider(Modifier.padding(vertical = 24.dp), color = colors.outline)
            MuscleTargets(p, change)
            HorizontalDivider(Modifier.padding(vertical = 24.dp), color = colors.outline)
            ExperienceChoices(p, trainer.j.screen, change)
            HorizontalDivider(Modifier.padding(vertical = 24.dp), color = colors.outline)
            Routine(p, change)
            HorizontalDivider(Modifier.padding(vertical = 20.dp), color = colors.outline)
            Expand("Training preferences & health") { ScreeningFields(trainer) }
        }
    }
}

@Composable
private fun MenuScreen(open: (MenuPage) -> Unit, preview: () -> Unit, back: () -> Unit) {
    Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
        PageHeader("Menu", back = back)
        Column(Modifier.verticalScroll(rememberScrollState())) {
            if (BuildConfig.DEBUG) {
                Box(Modifier.padding(horizontal = 20.dp)) { Link("Preview onboarding", preview) }
            }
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
}

@Composable
private fun Appearance(dark: Boolean, setDark: (Boolean) -> Unit, back: () -> Unit) {
    Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
        PageHeader(MenuPage.Appearance.title, back = back)
        Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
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
