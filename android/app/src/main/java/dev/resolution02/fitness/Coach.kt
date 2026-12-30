package dev.resolution02.fitness

import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

enum class CoachLanguage { Telugu, English, Tenglish;
    fun say(en: String, te: String, mix: String) = when (this) {
        English -> en
        Telugu -> te
        Tenglish -> mix
    }
}

data class Turn(val question: String, val answer: String)

data class CoachContext(
    val screen: String, val profile: Profile, val journal: Journal = Journal(),
    val date: LocalDate = LocalDate.now(), val today: LocalDate = LocalDate.now(),
    val exercise: String? = null, val marks: Set<String>? = null
) {
    fun request(language: CoachLanguage, question: String, history: List<Turn>): CoachRequest {
        val say = language::say
        val program = gymProgram(profile.experience)
        val eligible = journal.matches(profile)
        val plan = if (eligible) journal.on(date) else null
        val preview = if (!eligible) program?.days?.get(date.dayOfWeek) else null
        val items = plan?.tasks?.map { it.exercise to it.instructions }
            ?: preview?.work.orEmpty().map { it.exercise to it.instructions }
        val session = journal.sessions.singleOrNull { it.date == date && date <= today }
        val logged = session?.count ?: 0
        val records = session?.tasks.orEmpty().filter(Task::recorded)
        val historyScreen = screen == "Workout history"
        val recent = date in today.minusDays(7)..today
        fun marked(i: Int) = marks?.contains("$date/${program?.id}/$i/${items[i].first.id}")?.takeIf { recent }
        val checked = marks?.let { set -> items.indices.count { i ->
            "$date/${program?.id}/$i/${items[i].first.id}" in set
        } }
        val tag = date.short()
        val byName = library.values.sortedByDescending { it.name.length }
        fun mentioned(text: String) = byName.firstOrNull { text.contains(it.name, ignoreCase = true) }
        val topic = mentioned(question) ?: library[exercise] ?: history.lastOrNull()?.let {
            mentioned(it.question) ?: byName.firstOrNull { e -> it.answer.startsWith(e.name) }
        }
        val week = screen == "Weekly plan" || Regex("week|వారం|vaaram", RegexOption.IGNORE_CASE).containsMatchIn(question)
        val schedule = if (week && program != null) (0L..6L).map { offset ->
            val day = date.with(java.time.DayOfWeek.MONDAY).plusDays(offset)
            val title = if (eligible) journal.on(day)?.title else program.days[day.dayOfWeek]?.title
            day.short() + " · " + (title ?: say("Rest day", "విశ్రాంతి రోజు", "Rest day"))
        } else emptyList()
        val goals = profile.goals.filter { it != Goal.Other }
        val options = linkedMapOf(
            "help" to say("Ask about your plan, progress or an exercise you’ve opened.",
                "మీ ప్లాన్, పురోగతి లేదా తెరిచిన వ్యాయామం గురించి అడగండి.",
                "Mee plan, progress leda open chesina exercise gurinchi adagandi."),
            "unknown" to say("I can’t confirm that from your plan or guides. Which exercise are you looking at?",
                "మీ ప్లాన్‌లో ఆ సమాచారం లేదు. ఏ వ్యాయామం గురించి అడుగుతున్నారు?",
                "Mee plan lo aa info ledu. Ye exercise gurinchi adugutunnaru?"),
            "safety" to say(STOP,
                "వ్యాయామం ఆపండి. తిరిగి ప్రారంభించే ముందు వైద్యుడిని సంప్రదించండి. ఛాతి నొప్పి, మూర్ఛ, శ్వాస ఇబ్బంది లేదా అకస్మాత్తుగా తీవ్రమైన బలహీనత ఉంటే వెంటనే స్థానిక అత్యవసర సేవలకు కాల్ చేయండి.",
                "Exercise aapandi. Malli start chese mundu doctor ni kalavandi. Chest discomfort, fainting, breathing difficulty leda sudden severe weakness unte ventane local emergency services ki call cheyandi."),
            "progress" to buildString {
                append("$tag · ")
                if (!historyScreen && checked != null && items.isNotEmpty() && recent) {
                    append("$checked/${items.size} " + say("checked", "పూర్తిగా గుర్తించారు", "tick chesaru") + " · ")
                }
                append(say("$logged sets logged.", "$logged సెట్లు నమోదు చేశారు.", "$logged sets log chesaru."))
                if (historyScreen || screen == "Today") records.forEach { task ->
                    append("\n${task.exercise.name} · ")
                    append(if (task.logs.isEmpty()) say("Checked off", "గుర్తించారు", "Tick chesaru")
                        else task.logs.joinToString(", ") { it.count.toString() } + " " + task.unitLabel)
                }
                if (historyScreen && records.isEmpty()) append(" " + say("No activity recorded.",
                    "ఆ రోజు వ్యాయామం నమోదు కాలేదు.", "Aa roju activity record avvaledu."))
            },
            "plan" to when {
                historyScreen -> say("Open Weekly plan for your schedule.", "షెడ్యూల్ కోసం Weekly plan చూడండి.",
                    "Schedule kosam Weekly plan chudandi.")
                !profile.completed || program == null -> say("Choose your level in Fitness Profile to see your week.",
                    "మీ వారపు ప్లాన్ కోసం Fitness Profile లో స్థాయి ఎంచుకోండి.", "Fitness Profile lo mee level select cheyandi.")
                else -> "$tag · " + (plan?.title ?: preview?.title ?: say("Rest day", "విశ్రాంతి రోజు", "Rest day")) +
                    (if (preview?.session == true) say(" (preview only)", " (ప్రివ్యూ మాత్రమే)", " (preview maatrame)") else "") +
                    items.joinToString(", ", prefix = if (items.isEmpty()) "" else "\n") { it.first.name }
            }
        )
        if (schedule.isNotEmpty()) {
            options["plan"] = options.getValue("plan") + "\n" + schedule.joinToString("\n")
        }
        options["recovery"] = say(
            "Rest days give your muscles time to recover. Follow your plan’s rest days and the breaks listed for each exercise.",
            "కండరాలు కోలుకోవడానికి విశ్రాంతి అవసరం. మీ ప్లాన్‌లోని విశ్రాంతి రోజులు, సెట్ల మధ్య సూచించిన విరామాలు పాటించండి.",
            "Muscles recover avvadaniki rest avasaram. Mee plan lo rest days, sets madhya ichina breaks follow avvandi.")
        val warning = journal.screen.warning(profile)
        options["profile"] = listOfNotNull(profile.experience?.name,
            goals.joinToString { it.label }.ifEmpty { null },
            journal.screen.time(profile)?.let { "$it min" }).joinToString(" · ").ifBlank {
            say("Your fitness preferences aren’t set yet.", "మీ ఫిట్‌నెస్ వివరాలు ఇంకా నమోదు చేయలేదు.",
                "Mee fitness preferences inka set cheyaledu.")
        }
        val canGuide = warning == null && journal.screen.ready(profile) && journal.screen.checked == today &&
            journal.active?.let { it.date == today && eligible } != false
        options["limits"] = if (warning != null) say(warning, "శిక్షణ ఆపి నిపుణుల సలహా తీసుకోండి.",
            "Training pause chesi expert advice teesukondi.") else say(
            "Check your training and health answers in Fitness Profile first.",
            "ముందు Fitness Profile లో శిక్షణ, ఆరోగ్య వివరాలు తనిఖీ చేయండి.",
            "Mundu Fitness Profile lo training, health answers check cheyandi.")
        val guides = JSONArray()
        fun Exercise.groups(primary: Boolean) = musclesWorked().filter { it.primary == primary }
            .joinToString { it.muscle.title }
        for (e in library.values) {
            if (topic != null && topic != e) continue
            guides.put(JSONObject().put("id", e.id).put("name", e.name))
            options["muscles.${e.id}"] = "${e.name}\n" + say("Main muscle", "ప్రధాన కండరం", "Main muscle") +
                 " · ${e.groups(true)}\n" + e.groups(false).let { support ->
                    if (support.isEmpty()) "" else say("Supporting", "సహాయక కండరాలు", "Support") + " · $support\n"
                } + say("Equipment", "పరికరాలు", "Equipment") + " · ${e.equipment}"
            if (canGuide && e == topic && e.level <= (profile.experience ?: Experience.Beginner) &&
                journal.screen.available(profile).containsAll(e.requiredGear)) {
                options["form.${e.id}"] = "${e.name} · " + say("Form", "విధానం", "Form tips") + "\n" + e.coachCue(language) +
                    if (language == CoachLanguage.English) e.mistakes.firstOrNull()?.let {
                        "\nAvoid: ${it.mistake} ${it.correction}"
                    }.orEmpty() else ""
                val task = plan?.tasks?.singleOrNull { it.id == e.id }
                if (!historyScreen && date == today && task != null && !task.complete && !task.skipped && journal.compatibleWorkout(profile, plan) &&
                    plan.phase in listOf(Phase.Active, Phase.Planned, Phase.Paused)) {
                    options["target.${e.id}"] = "$tag · ${e.name}\n${task.instructions}"
                }
            }
        }
        val data = JSONObject().put("language", language.name).put("question", question)
            .put("screen", screen).put("date", date.toString())
            .put("dayOffset", date.toEpochDay() - today.toEpochDay())
            .put("level", profile.experience?.name?.takeIf { week })
            .put("schedule", JSONArray(schedule).takeIf { schedule.isNotEmpty() })
            .put("progress", options["progress"]?.takeIf { historyScreen || screen == "Today" || screen == "Exercise" })
            .put("plan", options["plan"]?.takeIf { !historyScreen && (week || screen == "Today") })
            .put("assigned", if (screen == "Today") JSONArray(items.mapIndexed { i, item ->
                val task = session?.tasks?.firstOrNull { it.id == item.first.id }
                JSONObject().put("id", item.first.id).put("checked", marked(i))
                    .put("completed", task?.complete ?: false).put("skipped", task?.skipped ?: false)
                    .put("setsLogged", task?.logs?.size ?: 0)
            }) else null)
            .put("recorded", if (historyScreen) JSONArray(records.map { task ->
                JSONObject().put("exercise", task.exercise.name).put("unit", task.unitLabel)
                    .put("sets", JSONArray(task.logs.map { it.count })).put("checked", task.checked)
            }) else null)
            .put("catalogue", guides).put("focus", topic?.id).put("muscle", topic?.groups(true))
            .put("supporting", topic?.groups(false)).put("equipment", topic?.equipment)
            .put("steps", topic?.steps).put("setup", topic?.setup)
            .put("mistakes", topic?.let { JSONArray(it.mistakes.map { pair ->
                JSONObject().put("avoid", pair.mistake).put("correction", pair.correction)
            }) })
            .put("target", options["target.${topic?.id}"])
            // Recovery is answered locally. Keep the deployed v3 response vocabulary.
            .put("allowed", JSONArray(options.keys.filterNot { it == "recovery" }))
            .put("history", JSONArray(history.takeLast(4).map {
                JSONObject().put("question", it.question).put("answer", it.answer.take(400))
            }))
        return CoachRequest(data, options, warning != null)
    }
}

// Never render provider prose or execute an action. Even a compromised response
// can only select a fact from this request's local snapshot.
class CoachRequest(val data: JSONObject, private val answers: Map<String, String>, val blocked: Boolean) {
    private val question = data.getString("question").lowercase()
    val urgent = Regex("pain|hurt|injur|dizz|faint|breath|weakness|noppi|nopi|నొప్పి|గాయం|శ్వాస|తల తిరు|surgery|chest discomfort|gunde|oopiri").containsMatchIn(question)
    val recovery = Regex("recovery|recover|rest day|విశ్రాంతి|కోలుకోవ|rest enduku").containsMatchIn(question)
    fun answer(key: String): String = answers.getValue(when {
        urgent || key == "safety" -> "safety"
        blocked && key != "progress" -> "limits"
        recovery -> "recovery"
        key in answers -> key
        key.startsWith("form.") -> "limits"
        else -> "unknown"
    })
    fun mock(): String {
        val id = data.optString("focus")
        return when {
            Regex("profile|goal|level|లక్ష్యం").containsMatchIn(question) -> "profile"
            Regex("progress|logged|check|పురోగతి|history|recorded|చేశా").containsMatchIn(question) -> "progress"
            data.optString("screen") == "Workout history" && id.isBlank() -> "progress"
            Regex("plan|today|ఈ రోజు|ivala|week|వారం").containsMatchIn(question) -> "plan"
            Regex("sets|reps|rest").containsMatchIn(question) -> "target.$id"
            Regex("form|how|ela|ఎలా|mistake|technique").containsMatchIn(question) -> "form.$id"
            id.isNotBlank() -> "muscles.$id"
            else -> "help"
        }
    }
}
