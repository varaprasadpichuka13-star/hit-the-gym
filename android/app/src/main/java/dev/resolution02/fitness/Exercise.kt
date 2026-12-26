package dev.resolution02.fitness

import dev.resolution02.fitness.Gear.*
import dev.resolution02.fitness.Pattern.*

enum class Gear(val label: String, val gymOnly: Boolean = false) {
    None("No equipment"), LegPress("Leg press", true), ChestPress("Chest press", true),
    RowMachine("Seated row", true), Pulldown("Lat pulldown", true), Treadmill("Treadmill", true),
    Bells("Dumbbells"), Band("Band + rated anchor"), Chair("Stable chair"), Wall("Solid wall")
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
    Mobility("Shoulder mobility", "Shoulders", "Back", "Shoulder pain or limited motion")
}

const val ACSM = "https://pmc.ncbi.nlm.nih.gov/articles/PMC12965823/"
const val MAYO = "https://www.mayoclinic.org/healthy-lifestyle/fitness/in-depth/weight-training/art-20045842"
const val ACE = "https://www.acefitness.org/resources/everyone/exercise-library/"
const val WHO = "https://www.who.int/europe/news-room/fact-sheets/item/physical-activity/"
const val STOP = "Stop exercising. Seek medical evaluation before returning. For chest discomfort, fainting, unusual breathing difficulty or sudden severe weakness, call local emergency services now."

data class Exercise(
    val id: String, val name: String, val pattern: Pattern, val gear: Gear,
    val setup: String, val steps: String, val avoid: String,
    val level: Experience = Experience.Beginner,
    val demo: String? = null, val review: String = "Awaiting professional review"
) {
    val names get() = mapOf("en" to name)
    val locations get() = if (gear.gymOnly) setOf(Location.Gym) else setOf(Location.Home, Location.Gym, Location.Outdoors)
    val primary get() = if (id == "rdl") "Hamstrings" else pattern.muscle
    val secondary get() = if (id == "rdl") "Glutes, Back" else pattern.support
    val difficulty get() = if (level == Experience.Beginner) "Foundation" else "Practised technique"
    val timed get() = pattern in listOf(Aerobic, Mobility)
    val loaded get() = gear in listOf(Bells, LegPress, ChestPress, RowMachine, Pulldown)
    val range get() = when (pattern) {
        Aerobic -> 3..10
        Mobility -> 1..2
        Brace -> 4..8
        Calf, Curl, Extend -> 10..15
        else -> 8..12
    }
    val rest get() = if (timed) 0 else if (pattern == Knee || pattern == Hip) 120 else 90
    val safety get() = "Avoid with ${pattern.caution.lowercase()}. Stop for pain, dizziness or unusual breathlessness."
    val references get() = if (timed) mapOf("WHO · activity" to WHO, "ACE · exercise library" to ACE)
        else mapOf("ACSM · resistance training" to ACSM, "Mayo Clinic · technique" to MAYO,
            "ACE · exercise library" to when (id) {
                "bridge" -> ACE + "49/glute-bridge/"
                "squat" -> ACE + "135/bodyweight-squat/"
                else -> ACE
            })
    val alternatives get() = exercises.filter { it.pattern == pattern && it.id != id }
    val easier get() = alternatives.filter { it.level == Experience.Beginner && !it.loaded }
    val fallback get() = when {
        timed -> "Slow down or shorten the time."
        loaded || gear == Band -> "Use less resistance or skip."
        else -> "Try fewer reps in a smaller comfortable range, or skip."
    }
}

val exercises = listOf(
    Exercise("leg", "Seated leg press", Knee, LegPress,
        "Ask staff to set the seat and stops. Start light with feet flat on the plate.",
        "Keep hips and back supported. Press smoothly, then bend your knees as far as comfortable.",
        "Lifting your heels, snapping knees straight or letting hips roll up."),
    Exercise("chair", "Chair sit-to-stand", Knee, Chair,
        "Brace a firm, non-rolling chair against a wall. Sit near the front, feet flat.",
        "Lean slightly forward. Push the floor away and stand tall. Sit back down slowly.",
        "Dropping onto the seat or letting knees fall inward."),
    Exercise("squat", "Bodyweight squat", Knee, None,
        "Stand on level ground, feet comfortably apart. Reach your arms forward for balance.",
        "Bend hips and knees together. Keep feet planted and stand back up smoothly.",
        "Forcing depth or lifting your heels."),
    Exercise("goblet", "Goblet squat", Knee, Bells,
        "Hold one light dumbbell close to your chest with both hands.",
        "Sit between your hips. Track knees over toes, then push up through your feet.",
        "Rounding your back or letting the weight drift forward.", Experience.Intermediate),
    Exercise("chest", "Machine chest press", Push, ChestPress,
        "Set the handles near mid-chest. Rest your back on the pad, feet down.",
        "Press forward while breathing out. Bring the handles back slowly to a comfortable stop.",
        "Shrugging or pulling your elbows too far behind you."),
    Exercise("wall", "Wall push-up", Push, Wall,
        "Face a solid wall with palms at chest height. Step back slightly on a non-slip floor.",
        "Keep head, hips and heels in line. Bend your elbows toward the wall and gently push away.",
        "Flaring elbows wide or dropping your hips."),
    Exercise("knees", "Knee push-up", Push, None,
        "Kneel on a cushioned floor, palms just wider than shoulders. Use a wall instead if kneeling hurts or this feels hard.",
        "Keep a straight line from shoulders to knees. Lower your chest a short distance and press back.",
        "Leading with your chin or sagging at the waist."),
    Exercise("floor", "Dumbbell floor press", Push, Bells,
        "Lie on your back, knees bent, with light dumbbells beside your chest and elbows on the floor.",
        "Press over your chest, wrists over elbows. Lower until upper arms gently touch down.",
        "Bouncing your arms or bending wrists back.", Experience.Intermediate),
    Exercise("row", "Seated cable row", Row, RowMachine,
        "Set a light load. Plant feet on supports and hold the handle with a tall torso.",
        "Draw elbows toward your ribs. Pause briefly, then extend arms under control.",
        "Rocking backward or jerking the handle."),
    Exercise("band", "Standing band row", Row, Band,
        "Use an intact band on a rated chest-height anchor. Test it gently first. Never improvise an anchor.",
        "Stand steady and pull elbows back beside your ribs. Ease forward without losing control.",
        "Leaning back or letting the band snap."),
    Exercise("bent", "Dumbbell row", Row, Bells,
        "With light dumbbells, soften knees and tip forward from the hips. Keep your spine steady.",
        "Draw both weights toward your lower ribs. Pause, then lower slowly.",
        "Swinging the weights or rounding the back.", Experience.Intermediate),
    Exercise("lat", "Lat pulldown", Pull, Pulldown,
        "Ask staff to fit the thigh pad. Use a comfortable overhand grip and light resistance.",
        "Pull elbows down toward your sides and bring the bar toward your upper chest. Return slowly.",
        "Pulling behind the neck or swinging backward."),
    Exercise("bridge", "Glute bridge", Hip, None,
        "Lie on your back, knees bent and feet flat, arms resting by your sides.",
        "Press through your feet and lift your hips gently. Pause before your back arches. Lower slowly.",
        "Pushing through your neck or overextending your back."),
    Exercise("rdl", "Dumbbell Romanian deadlift", Hip, Bells,
        "Only after coached hinge practice. Stand tall, knees soft, light dumbbells by your thighs.",
        "Move your hips back, keeping weights close. Stop before your back rounds. Drive hips forward to stand.",
        "Chasing depth or leaning back at the top.", Experience.Intermediate),
    Exercise("heel", "Alternating heel slide", Brace, None,
        "Lie on your back, knees bent, feet flat on a smooth surface.",
        "Gently tighten your middle. Slide one heel away and back without moving your pelvis. Alternate. Count each slide.",
        "Holding your breath or arching your lower back."),
    Exercise("deadbug", "Dead bug", Brace, None,
        "Lie on your back with arms up and knees bent above hips.",
        "Reach one arm and the opposite leg away slowly. Return, switch and count each reach.",
        "Losing back control or reaching too far.", Experience.Intermediate),
    Exercise("press", "Dumbbell shoulder press", Press, Bells,
        "Stand steady with light dumbbells at shoulder height, palms facing each other.",
        "Press up within comfortable reach. Keep ribs down and slowly lower.",
        "Arching your back or forcing the overhead position.", Experience.Intermediate),
    Exercise("curl", "Dumbbell curl", Curl, Bells,
        "Stand tall with light dumbbells by your sides, palms forward.",
        "Keep elbows beside you. Bend them to raise both weights. Lower slowly.",
        "Swinging your body or bending your wrists."),
    Exercise("triceps", "Band pressdown", Extend, Band,
        "Check the band and a rated high anchor. Stand clear of the recoil path, elbows by your sides.",
        "Straighten the arms smoothly against the band. Let the elbows bend slowly.",
        "Moving your shoulders or releasing the band under tension.", Experience.Intermediate),
    Exercise("calf", "Supported calf raise", Calf, Wall,
        "Face a solid wall. Rest hands on it for balance, feet flat on level ground.",
        "Rise slowly onto the balls of both feet. Pause, then lower heels gently.",
        "Bouncing or rolling onto the outside of the feet."),
    Exercise("walk", "Easy walk", Aerobic, None,
        "Choose a clear, level route with secure footing.",
        "Walk at a pace that lets you talk comfortably. Slow down before stopping.",
        "Rushing or taking strides that feel forced."),
    Exercise("tread", "Treadmill walk", Aerobic, Treadmill,
        "Learn the stop control, clip on the safety key and start at the lowest speed with staff help.",
        "Take short natural steps. Keep a conversational pace and slow to a stop before stepping off.",
        "Looking down or stepping off a moving belt."),
    Exercise("roll", "Shoulder rolls", Mobility, None,
        "Stand comfortably with arms relaxed.",
        "Lift shoulders gently, roll back and release. Move slowly and take breaks.",
        "Forcing large circles or tensing your neck.")
)
val library = exercises.associateBy { it.id }
