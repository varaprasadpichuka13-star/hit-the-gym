package dev.resolution02.fitness

import android.app.Application
import android.os.SystemClock
import androidx.datastore.preferences.core.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

fun tick() = Tick(System.currentTimeMillis(), SystemClock.elapsedRealtime())

private fun obj(vararg fields: Pair<String, Any?>) = JSONObject().apply {
    fields.forEach { (key, value) ->
        if (value != null) put(key, when (value) {
            is Collection<*> -> JSONArray().apply { value.forEach { put(it) } }
            is Enum<*>, is LocalDate -> value.toString()
            else -> value
        })
    }
}
private fun JSONObject.str(key: String) = if (has(key)) getString(key) else null
private fun <T> JSONObject.list(key: String, parse: (JSONObject) -> T) = getJSONArray(key).let { a ->
    List(a.length()) { parse(a.getJSONObject(it)) }
}
private fun JSONObject.strings(key: String) = getJSONArray(key).let { a -> List(a.length()) { a.getString(it) } }
private fun JSONObject.equipment() = strings("gear").mapTo(mutableSetOf(), Gear::valueOf)

internal fun Journal.encode(): String = obj("version" to 1, "revision" to revision, "signature" to signature,
    "alternate" to alternate, "changes" to changes, "beginner_start" to beginnerStart,
    "screen" to with(screen) { obj("activity" to activity, "gear" to gear.map { it.name },
        "minutes" to minutes, "place" to place, "days" to days.map { it.name },
        "goal" to emphasis, "checked" to checked,
        "flags" to flags.map { obj("id" to it.key, "answer" to it.value) }) },
    "timer" to with(clock) { obj("seconds" to seconds, "left" to left, "wall" to start?.wall,
        "elapsed" to start?.elapsed, "since" to restSince) },
    "sessions" to sessions.map(::encodeWorkout), "weekly" to weekly.map(::encodeWorkout)).toString()

private fun encodeWorkout(w: Workout) =
        obj("day" to w.date, "split" to w.split, "level" to w.level, "goal" to w.goal, "site" to w.site,
            "gear" to w.gear.map { it.name }, "budget" to w.budget, "phase" to w.phase, "light" to w.light,
            "index" to w.index, "edits" to w.edits, "ready" to w.readiness,
            "title" to w.plannedTitle, "estimate" to w.estimated, "manual" to w.manual,
            "tasks" to w.tasks.map { t ->
                obj("id" to t.id, "sets" to t.sets, "low" to t.low, "high" to t.high, "rest" to t.rest,
                    "skip" to t.skipped, "checked" to t.checked, "per_side" to t.perSide, "block" to t.block, "logs" to t.logs.map {
                        obj("count" to it.count, "kg" to it.kg, "band" to it.band, "effort" to it.effort,
                            "form" to it.controlled, "at" to it.at, "rest" to it.restSeconds)
                    })
            })

internal fun decode(raw: String): Journal = with(JSONObject(raw)) {
    require(getInt("version") == 1)
    val s = with(getJSONObject("screen")) {
        Screening(list("flags") { Flag.valueOf(it.getString("id")) to it.getBoolean("answer") }.toMap(),
            str("activity")?.let(ActivityLevel::valueOf), equipment(), str("minutes")?.toInt(),
            str("place")?.let(Location::valueOf), strings("days").mapTo(mutableSetOf(), DayOfWeek::valueOf),
            str("goal")?.let(Goal::valueOf), str("checked")?.let(LocalDate::parse))
    }
    val timer = with(getJSONObject("timer")) {
        Countdown(getInt("seconds"), getLong("left"), str("wall")?.let { Tick(it.toLong(), getLong("elapsed")) },
            str("since")?.toLong())
    }
    val days = list("sessions", ::decodeWorkout)
    require(days.distinctBy { it.date }.size == days.size && days.count { it.ongoing } <= 1)
    // Older versions pre-filled three weeks. Retain records, earlier dates and explicit edits.
    val today = LocalDate.now()
    val records = if (!has("through")) days else days.filter {
        it.date < today || it.hasProgress || it.edits.isNotEmpty()
    }
    Journal(s, records, getString("signature"), strings("changes"), timer, getLong("revision"),
        if (has("weekly")) list("weekly", ::decodeWorkout) else emptyList(), optBoolean("alternate"),
        str("beginner_start")?.let(LocalDate::parse))
}

private fun decodeWorkout(w: JSONObject): Workout {
        val tasks = w.list("tasks") { t ->
            val logs = t.list("logs") {
                Attempt(it.getInt("count"), it.str("kg")?.toDouble(), it.str("band"),
                    Effort.valueOf(it.getString("effort")), it.getBoolean("form"),
                    it.getLong("at"), it.str("rest")?.toLong())
            }
            Task(library.getValue(t.getString("id")).id, t.getInt("sets"), t.getInt("low"),
                t.getInt("high"), t.getInt("rest"), logs, t.getBoolean("skip"), t.optBoolean("checked"), t.optBoolean("per_side"), t.str("block")?.let(SessionBlock::valueOf))
        }
        return Workout(LocalDate.parse(w.getString("day")), Split.valueOf(w.getString("split")),
            Experience.valueOf(w.getString("level")), Goal.valueOf(w.getString("goal")),
            Location.valueOf(w.getString("site")), w.equipment(), w.getInt("budget"), tasks,
            Phase.valueOf(w.getString("phase")), w.getBoolean("light"), w.getInt("index"),
            w.strings("edits"), w.str("ready"), w.str("title"), w.optBoolean("estimate"), w.optBoolean("manual")).also { require(it.index in tasks.indices) }
}

private val journalKey = stringPreferencesKey("journal_v1")

class JournalStore(app: Application) : AndroidViewModel(app) {
    private val disk = (app as FitnessApplication).journalDisk
    private val checklistDisk = (app as FitnessApplication).checklistDisk
    private val checklistKey = stringSetPreferencesKey("plan_checks_v1")
    val checklist = checklistDisk.data.map { it[checklistKey].orEmpty() }
    val checklistError = MutableStateFlow(false)

    fun togglePlanItem(key: String) {
        viewModelScope.launch {
            try {
                checklistDisk.edit { prefs ->
                    val checked = prefs[checklistKey].orEmpty()
                    prefs[checklistKey] = if (key in checked) checked - key else checked + key
                }
                checklistError.value = false
            } catch (ex: Exception) {
                if (ex is CancellationException) throw ex
                checklistError.value = true
            }
        }
    }

    val state = MutableStateFlow<Journal?>(null)
    val busy = MutableStateFlow(false)
    val problem = MutableStateFlow<String?>(null)
    init { reload() }

    fun reload() = viewModelScope.launch {
        problem.value = null
        try {
            state.value = withContext(Dispatchers.IO) { disk.data.first()[journalKey]?.let(::decode) ?: Journal() }
        } catch (ex: Exception) {
            if (ex is CancellationException) throw ex
            problem.value = "Couldn’t read workouts. Your saved file was left intact."
        }
    }

    fun submit(p: Profile, request: Proposal) = save { before ->
        before.applyConfirmed(p, request, LocalDate.now(), tick())
    }

    fun edit(s: Screening) = save { before ->
        val next = before.copy(screen = s.copy(checked = LocalDate.now()))
        if (true in s.flags.values && before.active != null)
            next.applyConfirmed(Profile(), Proposal(before.revision, before.active!!.date,
                TrainerAction.Pain, LocalDate.now()), LocalDate.now(), tick()).copy(screen = next.screen)
        else next
    }

    private fun save(change: (Journal) -> Journal) {
        val before = state.value ?: return
        if (busy.value || problem.value != null) return
        busy.value = true
        viewModelScope.launch {
            try {
                val after = change(before).copy(revision = before.revision + 1)
                state.value = withContext(Dispatchers.IO) {
                    val updated = disk.edit { prefs ->
                        check((prefs[journalKey]?.let(::decode)?.revision ?: 0L) == before.revision)
                        prefs[journalKey] = after.encode()
                    }
                    decode(updated[journalKey]!!).also { check(it == after) }
                }
            } catch (ex: Exception) {
                if (ex is CancellationException) throw ex
                problem.value = if (ex is IllegalArgumentException || ex is NoSuchElementException)
                    "That change doesn’t fit your current plan. Review the session or finish the work already logged."
                else "Couldn’t verify the save. Check phone storage and reload before continuing."
            } finally {
                busy.value = false
            }
        }
    }
}
