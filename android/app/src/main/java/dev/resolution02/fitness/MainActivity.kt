package dev.resolution02.fitness

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip

import androidx.compose.ui.graphics.*

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

private val light = lightColorScheme(
    background = Color(0xfffcfcfc), onBackground = Color(0xff1f1f1f),
    primary = Color(0xff2a2c33), onPrimary = Color.White,
    surface = Color.White, onSurface = Color(0xff1f1f1f),
    surfaceVariant = Color(0xfff5f5f5), onSurfaceVariant = Color(0xff666666),
    surfaceContainerHigh = Color.White, outline = Color(0xffe6e6e6), error = Color(0xffa21913)
)
private val night = darkColorScheme(
    background = Color(0xff151715), onBackground = Color(0xfff1f0e9),
    primary = Color(0xffc1d2ba), onPrimary = Color(0xff182216),
    surface = Color(0xff20231f), onSurface = Color(0xfff5f5f5),
    surfaceVariant = Color(0xff1c1f1b), onSurfaceVariant = Color(0xffb0b4aa),
    surfaceContainerHigh = Color(0xff20231f), outline = Color(0xff363b34), error = Color(0xffffaaa3)
)
@OptIn(ExperimentalTextApi::class)
private fun typeface(id: Int) = FontFamily(
    Font(id), Font(id, FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)))
)
private val serif = typeface(R.font.lora)
private val sans = typeface(R.font.dmsans)
private fun style(size: Int, line: Int, title: Boolean = false, regular: Boolean = false) =
    TextStyle(fontFamily = if (title) serif else sans, fontSize = size.sp, lineHeight = line.sp,
        fontWeight = if (regular) FontWeight.Normal else FontWeight.Medium,
        letterSpacing = if (title) (-0.56).sp else 0.sp)
private val fonts = Typography(
    headlineMedium = style(24,32,true), titleLarge = style(18,24,true),
    bodyLarge = style(16,24,regular = true), bodyMedium = style(14,20,regular = true),
    labelLarge = style(15,22), labelMedium = style(12,18)
)
val colors @Composable get() = MaterialTheme.colorScheme
val darkPalette @Composable get() = colors.background == night.background
val selectedFill @Composable get() = if (darkPalette) Color(0xff303c2e) else colors.primary
val selectedInk @Composable get() = if (darkPalette) Color(0xffd8e9cf) else colors.onPrimary
val selectedEdge @Composable get() = if (darkPalette) Color(0xff84977e) else colors.primary
val corner = RoundedCornerShape(12.dp)

class MainActivity : ComponentActivity() {
    private val store by viewModels<ProfileStore>()
    private val training by viewModels<JournalStore>()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val profile by store.current.collectAsState()
            val error by store.failed.collectAsState()
            val saving by store.finishing.collectAsState()
            val dark = profile?.dark ?: false
            LaunchedEffect(dark) {
                val bar = if (dark) SystemBarStyle.dark(0) else SystemBarStyle.light(0,0)
                enableEdgeToEdge(bar, bar)
            }
            MaterialTheme(colorScheme = if (dark) night else light, typography = fonts) {
                Surface(Modifier.fillMaxSize(), color = colors.background) {
                    Box(Modifier.safeDrawingPadding().imePadding(), contentAlignment = Alignment.Center) {
                        // A debug rehearsal never receives a store or a write callback.
                        var preview by remember { mutableStateOf<Profile?>(null) }
                        val draft = preview
                        val p = profile
                        if (p == null) CircularProgressIndicator()
                        else if (BuildConfig.DEBUG && draft != null) {
                            BackHandler(draft.step == Step.Welcome) { preview = null }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Hint("Preview · Answers won’t be saved")
                                Setup(draft, dark, false, Screening()) { next ->
                                    preview = next.takeUnless { it.completed }
                                }
                            }
                        } else if (p.completed) Home(p, store::update, training) { preview = Profile(dark = dark) }
                        else {
                            val journal by training.state.collectAsState()
                            Setup(p, dark, saving, journal?.screen, store::update)
                            CoachButton(CoachContext(p.step.name, p), 80)
                        }
                        if (error) AlertDialog(onDismissRequest = {},
                            title = { Text(if (p == null) "Couldn’t open your profile" else "Changes aren’t saved") },
                            text = { Text("Check your phone’s storage and try again.") },
                            confirmButton = { TextButton(onClick = store::retry) { Text("Retry") } })
                    }
                }
            }
        }
    }
}

typealias Change = (Profile) -> Unit

@Composable
private fun Setup(p: Profile, dark: Boolean, saving: Boolean, screening: Screening?, change: Change) {
    val step = p.step
    var attempted by remember(step) { mutableStateOf(false) }
    val middle = step != Step.Welcome && !p.completed
    val focus = LocalFocusManager.current
    val offset = with(LocalDensity.current) { 16.dp.roundToPx() }
    fun go(next: Profile) {
        focus.clearFocus()
        change(next)
    }
    fun back() = go(p.copy(step = Step.entries[step.ordinal - 1]))
    BackHandler(middle) { back() }
    Column(Modifier.widthIn(max = 560.dp).fillMaxSize().padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
            if (middle) IconButton(onClick = { back() }) { Glyph(Symbol.Back) }
            else Spacer(Modifier.size(48.dp))
            Spacer(Modifier.weight(1f))
            if (middle) {
                Row(Modifier.semantics { contentDescription = "Step ${step.ordinal} of 4" },
                    horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(4) {
                        Box(Modifier.size(20.dp,4.dp).clip(CircleShape)
                            .background(if (it < step.ordinal) colors.primary else colors.outline))
                    }
                }
                Spacer(Modifier.weight(1f))
            }
            TextButton(onClick = { go(p.advance(true)) }, enabled = !saving,
                contentPadding = PaddingValues(4.dp),
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) { Text("Skip") }
        }
        AnimatedContent(targetState = p, contentKey = { it.step }, modifier = Modifier.weight(1f),
            transitionSpec = {
                val dir = if (targetState.step > initialState.step) 1 else -1
                (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { offset * dir })
                    .togetherWith(fadeOut(tween(110)))
            }, label = "Setup") { page ->
            val scroll = rememberScrollState()
            Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(vertical = 16.dp),
                verticalArrangement = if (page.step == Step.Welcome) Arrangement.Center else Arrangement.Top) {
                when (page.step) {
                    Step.Welcome -> {
                        Image(painterResource(if (dark) R.drawable.mark_dark else R.drawable.mark), null, Modifier.size(72.dp).align(Alignment.CenterHorizontally))
                        Spacer(Modifier.height(28.dp))
                        Text("Your fitness journey\nstarts here.", Modifier.fillMaxWidth(),
                            style = style(30,38,true), textAlign = TextAlign.Center)
                        Spacer(Modifier.height(12.dp))
                        Text("Set your goals and find a routine\nthat fits your day.", Modifier.fillMaxWidth(),
                            color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
                    }
                    Step.About -> Measurements(page, change)
                    Step.Goals -> Goals(page, change)
                    Step.Muscles -> MuscleTargets(page, change)
                    Step.Level -> ExperienceChoices(page, screening, change)
                    Step.Home -> Unit
                }
                // Allow the last control to scroll clear of the floating assistant.
                if (page.step != Step.Welcome) Spacer(Modifier.height(48.dp))
            }
        }
        if (!p.completed) {
            val missing = if (attempted) p.missingAnswers else emptyList()
            if (missing.isNotEmpty()) {
                val prefix = if (step == Step.About) "Select your" else "Select"
                val fields = if (missing.size == 3) "age, height and weight" else missing.joinToString(" and ")
                Text("$prefix $fields or tap Skip.",
                    Modifier.padding(end = 48.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodyMedium, color = colors.error)
            }
            Button(onClick = {
                val next = p.advance()
                if (next.step == step) {
                    focus.clearFocus()
                    attempted = true
                } else go(next)
            }, enabled = !saving,
                modifier = Modifier.padding(vertical = 16.dp).fillMaxWidth().heightIn(min = 56.dp)) {
                Text(if (step == Step.Welcome || step == Step.Level) "Get Started" else "Continue")
            }
        }
    }
}

@Composable
fun Heading(text: String) {
    Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
    Spacer(Modifier.height(12.dp))
}
