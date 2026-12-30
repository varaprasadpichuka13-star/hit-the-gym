package dev.resolution02.fitness

// Short translations of individual cues from Exercise.kt and AddedExercises.kt.
// Equipment and preparation remain in the full exercise guide.
internal fun Exercise.coachCue(language: CoachLanguage): String {
    if (language == CoachLanguage.English) return steps
    fun cue(te: String, mix: String) = if (language == CoachLanguage.Telugu) te else mix
    return when (id) {
        "leg" -> cue("నడుము, వీపు ప్యాడ్‌కి ఆనించి రెండు పాదాలతో నెట్టండి.", "Hips, back pad ki aaninchi rendu feet tho push cheyandi.")
        "chair" -> cue("కొద్దిగా ముందుకు వంగి లేచి నిలబడండి. నెమ్మదిగా కూర్చోండి.", "Konchem munduku vangi stand avvandi. Slow ga kurchondi.")
        "squat", "goblet" -> cue("లేచేటప్పుడు మోకాళ్లు పాదాల వేళ్ల దిశలోనే ఉంచండి.", "Paiki lecheppudu knees ni toes direction lo unchandi.")
        "chest" -> cue("ఊపిరి వదులుతూ ముందుకు నెట్టి, హ్యాండిల్స్‌ని నెమ్మదిగా వెనక్కి తేవండి.", "Exhale chestu munduku push chesi handles slow ga venakki teesukurandi.")
        "wall" -> cue("తల, నడుము, మడమలు ఒకే వరుసలో ఉంచండి.", "Head, hips, heels oke line lo unchandi.")
        "knees" -> cue("మోకాళ్లపై నొప్పి ఉంటే ఆపండి. ఛాతీ, నడుము కలిపి కిందకు దించండి.", "Kneeling lo pain unte aapandi. Chest, hips kalipi lower cheyandi.")
        "floor" -> cue("పైకి నెట్టేటప్పుడు మణికట్టులు మోచేతుల పైన ఉండాలి.", "Press chesetappudu wrists ni elbows paina unchandi.")
        "row", "band", "bent" -> cue("కింది పక్కటెముకల వైపు లాగి నెమ్మదిగా తిరిగి వదలండి.", "Lower ribs vaipu pull chesi slow ga return avvandi.")
        "lat" -> cue("బార్‌ను ముఖం ముందుగా ఛాతీ పైభాగం వైపు లాగండి.", "Bar ni face mundu nunchi upper chest vaipu pull cheyandi.")
        "bridge" -> cue("వీపు వంగేలోపే నడుము ఎత్తడం ఆపి నెమ్మదిగా దించండి.", "Back arch avvakamunde hips lift aapi slow ga dinchandi.")
        "rdl" -> cue("నడుము వెనక్కి జరపండి. వీపు వంగకముందే ఆపండి.", "Hips venakki push cheyandi. Back round avvakamunde aapandi.")
        "heel" -> cue("నడుము కదలకుండా ఒక్కో మడమను జరిపి వెనక్కి తేవండి.", "Hips steady ga unchi okko heel slide chesi venakki teesukurandi.")
        "deadbug" -> cue("వీపు వంచకుండా ఒక చేయి, ఎదురుకాలిని నెమ్మదిగా దించండి.", "Back arch cheyakunda oka arm, opposite leg slow ga dinchandi.")
        "press" -> cue("వెనక్కి వంగకుండా సౌకర్యంగా ఉన్నంత వరకే పైకి నెట్టండి.", "Venakki vangakunda comfortable range lone press cheyandi.")
        "curl" -> cue("మోచేతులు పక్కనే ఉంచి బరువులు ఎత్తండి. నెమ్మదిగా దించండి.", "Elbows pakkane unchi weights lift chesi slow ga dinchandi.")
        "triceps" -> cue("చేతులు చాపి మోచేతులు నెమ్మదిగా వంచండి.", "Arms straight chesi elbows slow ga bend cheyandi.")
        "calf" -> cue("రెండు మడమలూ నెమ్మదిగా ఎత్తి, కాసేపు ఆగి దించండి.", "Rendu heels slow ga lift chesi pause ichi dinchandi.")
        "walk" -> cue("హాయిగా మాట్లాడగలిగే వేగంతో నడవండి.", "Easy ga matladagalige pace lo nadavandi.")
        "tread" -> cue("బెల్ట్ మధ్యలో నడవండి. దిగే ముందు వేగం తగ్గించి బెల్ట్ ఆపండి.", "Belt middle lo nadavandi. Dige mundu slow chesi belt aapandi.")
        "roll" -> cue("భుజాలు మెల్లగా ఎత్తి వెనక్కి తిప్పి వదలండి.", "Shoulders mellaga lift chesi venakki roll chesi relax avvandi.")
        "barbell_bench_press" -> cue("రాక్ భద్రతా సపోర్టులు, శిక్షణ పొందిన సహాయకుడు తప్పనిసరి.", "Rack safeties, trained spotter tappanisari.")
        "incline_dumbbell_press" -> cue("డంబెల్స్ పైకి నెట్టి సౌకర్యంగా ఉన్నంత వరకే నెమ్మదిగా దించండి.", "Dumbbells press chesi comfortable range lo slow ga dinchandi.")
        "pull_up" -> cue("మోచేతులు కిందకు లాగుతూ పైకి లేవండి. నెమ్మదిగా దిగండి.", "Elbows kindaki pull chestu paiki lechi slow ga digandi.")
        "chest_supported_row" -> cue("బరువులు దించేటప్పుడు ఛాతీ ప్యాడ్‌కి ఆనించి ఉంచండి.", "Weights dinchetappudu chest pad ki aaninchi unchandi.")
        "lateral_raise" -> cue("చేతులు సౌకర్యంగా ఉన్నంత వరకే పక్కలకు ఎత్తి నెమ్మదిగా దించండి.", "Arms comfortable range lo sides ki lift chesi slow ga dinchandi.")
        "rear_delt_fly" -> cue("చేతులు పక్కలకు కదిపేటప్పుడు మోచేతుల వంపు మార్చకండి.", "Arms sides ki move chestu elbows bend marchakandi.")
        "barbell_back_squat" -> cue("పాదాలు నేలకు ఆనించి నడుము, మోకాళ్లు కలిపి వంచండి.", "Feet planted ga unchi hips, knees kalipi bend cheyandi.")
        "bulgarian_split_squat" -> cue("పైకి లేచేటప్పుడు ముందు పాదంతో నేలను నెట్టండి.", "Paiki lecheppudu front foot tho floor ni push cheyandi.")
        "leg_curl" -> cue("నడుము ఎత్తకుండా నెమ్మదిగా మొదటి స్థానానికి రండి.", "Hips lift cheyakunda slow ga starting position ki randi.")
        "leg_extension" -> cue("సౌకర్యంగా ఉన్నంత వరకే మోకాళ్లు చాపి ప్యాడ్ నెమ్మదిగా దించండి.", "Comfortable range lone knees extend chesi pad slow ga dinchandi.")
        "plank" -> cue("శరీరం నిటారుగా ఉంచి మామూలుగా శ్వాస తీసుకోండి. ఆ స్థితి నిలవకపోతే దిగండి.", "Body straight ga unchi normal ga breathe cheyandi. Form maintain avvakapothe digandi.")
        "cable_crunch" -> cue("నడుము కదలకుండా పక్కటెముకలను కటి వైపు తీసుకురండి.", "Hips steady ga unchi ribs ni pelvis vaipu teesukurandi.")
        else -> cue("వ్యాయామ గైడ్ చూడండి.", "Exercise guide chudandi.")
    }
}
