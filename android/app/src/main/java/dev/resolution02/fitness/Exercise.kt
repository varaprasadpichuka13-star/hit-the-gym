package dev.resolution02.fitness

import dev.resolution02.fitness.Gear.*
import dev.resolution02.fitness.Pattern.*

enum class Gear(val label: String, val gymOnly: Boolean = false) {
    None("No equipment"), LegPress("Leg press", true), ChestPress("Chest press", true),
    RowMachine("Seated row", true), Pulldown("Lat pulldown", true), Treadmill("Treadmill", true),
    Bells("Dumbbells"), Band("Band + rated anchor"), Chair("Stable chair"), Wall("Solid wall"),
    BenchRack("Barbell + bench rack", true), SquatRack("Barbell + power rack", true),
    InclineBench("Adjustable bench"), FlatBench("Stable bench"), PullupBar("Fixed pull-up bar"),
    LegCurl("Seated leg curl", true), LegExtension("Leg extension", true), CableRope("High cable + rope", true)
}

enum class Pattern(val label: String, val muscle: String, val support: String, val caution: String) {
    Knee("Squat", "Quadriceps", "Glutes", "Knee or hip pain"),
    Push("Chest push", "Chest", "Triceps, Shoulders", "Wrist or shoulder pain"),
    Row("Row", "Back", "Biceps, Shoulders", "Shoulder or elbow pain"),
    Hip("Hip extension", "Glutes", "Hamstrings", "Hip or back pain"),
    Pull("Overhead pull", "Back", "Biceps", "Restricted overhead reach"),
    Brace("Trunk control", "Core", "Hips", "Back pain"),
    Press("Shoulder press", "Shoulders", "Triceps", "Shoulder pain or limited reach"),
    Curl("Elbow bend", "Biceps", "Forearms", "Elbow or wrist pain"),
    Extend("Elbow extension", "Triceps", "Shoulders", "Elbow or shoulder pain"),
    Calf("Heel raise", "Calves", "Feet", "Ankle pain or poor balance"),
    Aerobic("Easy cardio", "Legs", "Glutes, Calves", "Balance or walking difficulties"),
    Mobility("Shoulder mobility", "Shoulders", "Back", "Shoulder pain or limited motion"),
    ShoulderRaise("Shoulder raise", "Shoulders", "Upper back", "Shoulder pain or limited motion"),
    KneeFlexion("Knee bend", "Hamstrings", "Calves", "Knee pain"),
    KneeExtension("Knee extension", "Quadriceps", "", "Knee pain"),
    TrunkFlexion("Trunk flexion", "Core", "", "Back pain or a restriction on spinal flexion")
}

const val ACSM = "https://pmc.ncbi.nlm.nih.gov/articles/PMC12965823/"
const val MAYO = "https://www.mayoclinic.org/healthy-lifestyle/fitness/in-depth/weight-training/art-20045842"
const val ACE = "https://www.acefitness.org/resources/everyone/exercise-library/"
const val WHO = "https://www.who.int/europe/news-room/fact-sheets/item/physical-activity/"
const val STOP = "Stop exercising. Seek medical evaluation before returning. For chest discomfort, fainting, unusual breathing difficulty or sudden severe weakness, call local emergency services now."

data class FormPair(val mistake: String, val correction: String)

data class Exercise(
    val id: String, val name: String, val pattern: Pattern, val gear: Gear,
    val preparation: List<String>, val steps: String, val mistakes: List<FormPair>,
    val level: Experience = Experience.Beginner,
    val demo: String? = null, val review: String = "Awaiting professional review",
    val extraGear: Set<Gear> = emptySet(), val alternativeIds: List<String>? = null
) {
    val setup get() = preparation.joinToString(" ")
    val names get() = mapOf("en" to name)
    val requiredGear get() = (extraGear + gear) - None
    val equipment get() = requiredGear.joinToString(" + ") { it.label }.ifEmpty { None.label }
    val locations get() = if (requiredGear.any { it.gymOnly }) setOf(Location.Gym) else setOf(Location.Home, Location.Gym, Location.Outdoors)
    val primary get() = if (id == "rdl") "Hamstrings" else pattern.muscle
    val secondary get() = if (id == "rdl") "Glutes, Back" else pattern.support
    val difficulty get() = if (level == Experience.Beginner) "Foundation" else if (level == Experience.Advanced) "Advanced technique" else "Practised technique"
    val timed get() = pattern in listOf(Aerobic, Mobility)
    val loaded get() = gear in listOf(Bells, LegPress, ChestPress, RowMachine, Pulldown, BenchRack, SquatRack, LegCurl, LegExtension, CableRope)
    val range get() = when (pattern) {
        Aerobic -> 3..10
        Mobility -> 1..2
        Brace -> 4..8
        Calf, Curl, Extend -> 10..15
        else -> 8..12
    }
    val rest get() = if (timed) 0 else if (pattern == Knee || pattern == Hip) 120 else 90
    val safety get() = "Skip this exercise if you have " +
        (if (id == "knees") "knee, wrist or shoulder pain" else pattern.caution.lowercase()) +
        ". Stop for pain, dizziness or unusual breathlessness."
    val references get() = if (pattern == Aerobic) mapOf(
            "American Heart Association · walking" to "https://www.heart.org/en/healthy-living/exercise-and-physical-activity/walking/every-step-counts",
            "Walking mechanics" to "https://pmc.ncbi.nlm.nih.gov/articles/PMC8361578/")
        else if (timed) mapOf("WHO · activity" to WHO, "ACE · exercise library" to ACE)
        else mapOf("ACSM · resistance training" to ACSM, "Mayo Clinic · technique" to MAYO,
            "ACE · exercise library" to when (id) {
                "lat" -> ACE + "158/seated-lat-pulldown/"
                "leg" -> ACE + "154/seated-leg-press/"
                "chest" -> ACE + "188/seated-chest-press/"
                "bridge" -> ACE + "49/glute-bridge/"
                "squat" -> ACE + "135/bodyweight-squat/"
                else -> ACE
            })
    val alternatives get() = alternativeIds?.map(library::getValue)
        ?: exercises.filter { it.alternativeIds == null && it.pattern == pattern && it.id != id }
    val easier get() = alternatives.filter { it.level == Experience.Beginner && !it.loaded }
    val fallback get() = when {
        timed -> "Slow down or shorten the time."
        loaded || gear == Band -> "Use less resistance or skip."
        else -> "Try fewer reps in a smaller comfortable range, or skip."
    }
}

val exercises = listOf(
    Exercise("leg", "Seated leg press", Knee, LegPress,
        listOf(
            "Adjust the seat so your hips and back rest against the pad.",
            "Check the safety stops and select a light load.",
            "Plant both feet flat on the plate with knees bent."
        ),
        "Keep your hips and back against the pad. Press through both feet, then bend your knees slowly to return.",
        listOf(
            FormPair("Heels lift off the plate", "Keep both feet flat and shorten the return."),
            FormPair("Knees snap straight", "Slow the press before your knees lock."),
            FormPair("Hips roll off the pad", "Stop bending your knees before your hips lift.")
        )),
    Exercise("chair", "Chair sit-to-stand", Knee, Chair,
        listOf(
            "Brace a firm, non-rolling chair against a wall.",
            "Sit near the front edge and reach your arms forward.",
            "Place both feet flat under your knees."
        ),
        "Lean slightly forward. Push the floor away and stand tall. Sit back down slowly.",
        listOf(
            FormPair("Dropping onto the chair", "Push your hips back and lower slowly to the seat."),
            FormPair("Knees fall inward as you rise", "Point each knee in the same direction as your toes.")
        )),
    Exercise("squat", "Bodyweight squat", Knee, None,
        listOf(
            "Stand on level ground with feet comfortably apart.",
            "Balance your weight across both feet.",
            "Reach your arms forward for balance."
        ),
        "Bend hips and knees together. Keep your heels down and knees in line with your toes as you stand.",
        listOf(
            FormPair("Heels rise as you squat", "Keep your heels planted and squat less deeply."),
            FormPair("Back rounds at the bottom", "Stop lowering while you can still hold your back steady.")
        )),
    Exercise("goblet", "Goblet squat", Knee, Bells,
        listOf(
            "Stand with feet comfortably apart.",
            "Hold one light dumbbell upright with both hands.",
            "Bring it close to your chest with elbows down."
        ),
        "Bend your knees and lower your hips. Keep your knees in line with your toes as you stand.",
        listOf(
            FormPair("Dumbbell drifts forward", "Keep the weight close to your chest as you lower."),
            FormPair("Chest collapses toward the floor", "Use a lighter dumbbell and keep your chest lifted.")
        ), Experience.Intermediate),
    Exercise("chest", "Machine chest press", Push, ChestPress,
        listOf(
            "Adjust the seat so the handles line up with mid-chest.",
            "Choose a light load and plant both feet.",
            "Rest your back on the pad and grip the handles."
        ),
        "Press forward while breathing out. Bring the handles back slowly to a comfortable stop.",
        listOf(
            FormPair("Shoulders rise toward your ears", "Relax your shoulders as you press forward."),
            FormPair("Elbows travel far behind your body", "End the return when your elbows reach your sides.")
        )),
    Exercise("wall", "Wall push-up", Push, Wall,
        listOf(
            "Face a solid wall on a non-slip floor.",
            "Place both palms at chest height, just wider than your shoulders.",
            "Step back slightly and line up your head, hips and heels."
        ),
        "Keep head, hips and heels in line. Bend your elbows to lower your chest toward the wall, then push away.",
        listOf(
            FormPair("Elbows point straight out to the sides", "Angle your elbows slightly down as you approach the wall."),
            FormPair("Hips sag toward the wall", "Tighten your belly and move your body as one piece.")
        )),
    Exercise("knees", "Knee push-up", Push, None,
        listOf(
            "Kneel on a cushioned floor.",
            "Set your hands just wider than your shoulders and lift your feet.",
            "Shift forward until your shoulders, hips and knees line up."
        ),
        "Stop if kneeling hurts. Try a wall push-up for less resistance. Lower your chest and hips together, then press back up.",
        listOf(
            FormPair("Chin reaches the floor first", "Look down and lower your chest between your hands."),
            FormPair("Hips stay behind as your chest drops", "Move your hips and shoulders down together.")
        )),
    Exercise("floor", "Dumbbell floor press", Push, Bells,
        listOf(
            "Lie on your back with knees bent and feet flat.",
            "Hold light dumbbells beside your chest.",
            "Rest your upper arms on the floor with wrists above elbows."
        ),
        "Press over your chest, wrists over elbows. Lower until upper arms gently touch down.",
        listOf(
            FormPair("Upper arms bounce off the floor", "Touch down softly and pause before pressing again."),
            FormPair("Wrists bend backward under the weights", "Keep your knuckles pointing up and wrists straight.")
        ), Experience.Intermediate),
    Exercise("row", "Seated cable row", Row, RowMachine,
        listOf(
            "Select a light load and sit facing the cable.",
            "Plant both feet on the supports and keep your knees bent.",
            "Sit tall and hold both grips with palms facing each other."
        ),
        "Pull the handle toward your lower ribs and draw your shoulder blades together. Reach forward slowly without rocking.",
        listOf(
            FormPair("Rocking back to pull the cable", "Keep your chest still and use less weight."),
            FormPair("Plates crash together on the return", "Slow the return before the plates touch.")
        )),
    Exercise("band", "Standing band row", Row, Band,
        listOf(
            "Check the band for tears.",
            "Use a rated chest-height anchor, never a makeshift one.",
            "Test the anchor with a gentle pull.",
            "Face the anchor with one handle in each hand and both arms extended."
        ),
        "Pull both handles evenly toward your lower ribs. Straighten your arms slowly as the band shortens.",
        listOf(
            FormPair("Leaning backward against the band", "Stand tall and step closer to reduce tension."),
            FormPair("Band snaps your hands forward", "Keep your grip and slowly straighten both arms.")
        )),
    Exercise("bent", "Dumbbell row", Row, Bells,
        listOf(
            "Hold a light dumbbell in each hand.",
            "Soften your knees and bend forward from your hips.",
            "Keep your back steady and let the weights hang below your shoulders."
        ),
        "Draw both weights toward your lower ribs. Pause, then lower slowly.",
        listOf(
            FormPair("Swinging the weights up", "Pause at your ribs before lowering each weight."),
            FormPair("Back rounds as you reach down", "Keep your torso still and lower only your arms.")
        ), Experience.Intermediate),
    Exercise("lat", "Lat pulldown", Pull, Pulldown,
        listOf(
            "Face the weight stack and select a light load.",
            "Take an overhand grip just wider than your shoulders.",
            "Sit with feet flat and the pad snug over your thighs.",
            "Lean back slightly so the bar clears your face on its way to your upper chest."
        ),
        "Lean back slightly. Draw your elbows down so the bar passes in front of your face toward your upper chest. Let it rise slowly.",
        listOf(
            FormPair("Pulling the bar behind your head", "Bring the bar in front toward your upper chest."),
            FormPair("Swinging backward to start the pull", "Hold your torso steady and lead with your elbows.")
        )),
    Exercise("bridge", "Glute bridge", Hip, None,
        listOf(
            "Lie on your back with arms by your sides.",
            "Bend both knees and set your feet flat, hip-width apart.",
            "Rest your head and shoulders on the floor."
        ),
        "Press through your feet and lift your hips gently. Pause before your back arches. Lower slowly.",
        listOf(
            FormPair("Pushing through your neck", "Relax your neck and press your feet into the floor."),
            FormPair("Lower back arches at the top", "Stop when your shoulders, hips and knees form a line.")
        )),
    Exercise("rdl", "Dumbbell Romanian deadlift", Hip, Bells,
        listOf(
            "Learn the hip bend with a coach before using weights.",
            "Stand tall with a light dumbbell against each thigh.",
            "Soften your knees and keep your head in line with your back."
        ),
        "Push your hips back and slide the weights along your thighs. Keep your head in line with your back. Stop before your back rounds. Drive hips forward to stand.",
        listOf(
            FormPair("Reaching for the floor by rounding your back", "Keep the weights close to your legs and stop before your back rounds."),
            FormPair("Leaning backward at the top", "Finish standing tall with shoulders over hips.")
        ), Experience.Intermediate),
    Exercise("heel", "Alternating heel slide", Brace, None,
        listOf(
            "Lie on your back on a surface where your heels can slide.",
            "Bend both knees and place your feet flat.",
            "Rest your arms at your sides and gently tighten your belly."
        ),
        "Slide one heel away and back without tipping your hips. Switch sides and count each slide.",
        listOf(
            FormPair("Lower back arches as your heel slides out", "Shorten the slide and keep your hips still."),
            FormPair("Heel lifts away from the floor", "Keep the heel in contact as you draw your foot back.")
        )),
    Exercise("deadbug", "Dead bug", Brace, None,
        listOf(
            "Lie on your back and point your arms toward the ceiling.",
            "Raise your knees above your hips with shins level.",
            "Gently tighten your belly and relax your neck."
        ),
        "Slowly lower one arm and the opposite leg without arching your back. Return, switch sides and count each reach.",
        listOf(
            FormPair("Lower back lifts during the reach", "Reach less far and keep your back steady."),
            FormPair("Arm and leg on the same side move together", "Pair your left arm with your right leg, then switch.")
        ), Experience.Intermediate),
    Exercise("press", "Dumbbell shoulder press", Press, Bells,
        listOf(
            "Stand with feet comfortably apart.",
            "Hold light dumbbells at shoulder height, palms facing each other.",
            "Keep wrists above elbows and ribs over hips."
        ),
        "Press up as far as you comfortably can without leaning back. Lower the weights slowly to shoulder height.",
        listOf(
            FormPair("Leaning back to push the weights up", "Use lighter weights and keep your ribs over your hips."),
            FormPair("Forcing the weights higher as your ribs lift", "End the press at a comfortable height.")
        ), Experience.Intermediate),
    Exercise("curl", "Dumbbell curl", Curl, Bells,
        listOf(
            "Stand tall with a light dumbbell in each hand.",
            "Let your arms hang with palms facing forward.",
            "Set your elbows close to your sides."
        ),
        "Keep elbows beside you. Bend them to raise both weights. Lower slowly.",
        listOf(
            FormPair("Swinging your hips to lift the weights", "Use lighter dumbbells and keep your torso still."),
            FormPair("Wrists curl toward your shoulders", "Keep wrists straight as you bend your elbows.")
        )),
    Exercise("triceps", "Band pressdown", Extend, Band,
        listOf(
            "Check the band for damage and secure it to a rated high anchor.",
            "Test the anchor gently and stand clear of the band’s recoil path.",
            "Hold both ends with your elbows bent beside your ribs."
        ),
        "Straighten the arms smoothly against the band. Let the elbows bend slowly.",
        listOf(
            FormPair("Elbows swing forward on the return", "Keep upper arms beside your ribs and bend only your elbows."),
            FormPair("Letting go while the band is stretched", "Ease the tension fully before releasing your grip.")
        ), Experience.Intermediate),
    Exercise("calf", "Supported calf raise", Calf, Wall,
        listOf(
            "Face a solid wall on level ground.",
            "Set both feet flat and comfortably apart.",
            "Rest your hands lightly on the wall for balance."
        ),
        "Rise slowly onto the balls of both feet. Pause, then lower heels gently.",
        listOf(
            FormPair("Bouncing off your heels", "Pause at the bottom before raising your heels again."),
            FormPair("Ankles roll outward", "Spread pressure evenly across the balls of both feet.")
        )),
    Exercise("walk", "Easy walk", Aerobic, None,
        listOf(
            "Choose a clear, level route with firm footing.",
            "Stand tall and look ahead along the path.",
            "Relax your shoulders and let your arms hang freely."
        ),
        "Walk at a pace that lets you talk comfortably. Slow down before stopping.",
        listOf(
            FormPair("Reaching too far forward with each step", "Shorten your stride so each foot lands closer to you."),
            FormPair("Walking too fast to talk", "Slow down until you can speak comfortably.")
        )),
    Exercise("tread", "Treadmill walk", Aerobic, Treadmill,
        listOf(
            "Find the stop button and safety key before starting.",
            "Stand on the side rails and clip the safety key to your clothing.",
            "Hold the handrails and start at the lowest speed.",
            "Step onto the middle of the belt and look ahead. Choose a pace that lets you talk."
        ),
        "Walk near the middle of the belt at a pace that lets you talk. Slow down and stop the belt before stepping off.",
        listOf(
            FormPair("Watching your feet as you walk", "Look straight ahead and keep your steps short."),
            FormPair("Stepping off a moving belt", "Slow the belt to a full stop before stepping off.")
        )),
    Exercise("roll", "Shoulder rolls", Mobility, None,
        listOf(
            "Stand with both feet planted.",
            "Look straight ahead with your chin level.",
            "Let your arms hang and relax your shoulders."
        ),
        "Lift shoulders gently, roll back and release. Move slowly and take breaks.",
        listOf(
            FormPair("Head circles with your shoulders", "Keep your gaze forward and move only your shoulders."),
            FormPair("Forcing large shoulder circles", "Use small, comfortable circles and pause between rolls.")
        ))
) + addedExercises
val library = exercises.associateBy { it.id }
