package dev.resolution02.fitness

import dev.resolution02.fitness.Muscle.*

internal enum class Muscle(
    val title: String, val region: String, val picture: Int, val location: String
) {
    Quads("Quadriceps", "Front of thigh", R.drawable.muscle_quads,
        "Four muscles along the front and sides of your thigh. They straighten your knee."),
    Glutes("Gluteus maximus", "Back of hip", R.drawable.muscle_glutes,
        "The large muscle at the back of your hip. It moves your thigh backward and helps you stand tall."),
    Hamstrings("Hamstrings", "Back of thigh", R.drawable.muscle_hamstrings,
        "Three muscles at the back of your thigh. They bend the knee and help straighten the hip."),
    Calves("Gastrocnemius", "Upper calf", R.drawable.muscle_gastroc,
        "The two rounded parts of your upper calf, just below your knee. This muscle helps lift your heel."),
    Soleus("Soleus", "Deep calf", R.drawable.muscle_soleus,
        "Under the gastrocnemius, down the back of your lower leg. It controls your shin as it moves forward and helps lift your heel."),
    Shin("Tibialis anterior", "Front of shin", R.drawable.muscle_shin,
        "Along the outside edge of your shinbone. It pulls the front of your foot upward."),
    Chest("Pectoralis major", "Front of chest", R.drawable.muscle_pecs,
        "A broad muscle on each side of your chest. It brings your upper arm across your body."),
    Shoulders("Front deltoid", "Front of shoulder", R.drawable.muscle_front_delt,
        "The front part of your shoulder cap. It lifts your upper arm forward."),
    Side("Side deltoid", "Outer shoulder", R.drawable.muscle_side_delt,
        "On the outside of your shoulder. It raises your upper arm out to the side."),
    Rear("Rear deltoid", "Back of shoulder", R.drawable.muscle_rear_delt,
        "The back part of your shoulder cap. It moves your upper arm backward."),
    Biceps("Biceps brachii", "Front of upper arm", R.drawable.muscle_biceps,
        "Between your shoulder and elbow on the front of your arm. It bends your elbow and turns your palm up."),
    Triceps("Triceps brachii", "Back of upper arm", R.drawable.muscle_triceps,
        "Along the back of your upper arm. It straightens your elbow."),
    Grip("Forearm flexors", "Inner forearm", R.drawable.muscle_grip,
        "On the palm side of your forearm. These muscles bend your fingers and wrist."),
    Lats("Latissimus dorsi", "Sides of back", R.drawable.muscle_lats,
        "The broad muscles below your armpits, often called lats. They pull your upper arms down and back."),
    Spinal("Erector spinae", "Along the spine", R.drawable.muscle_spinal,
        "Long muscles on both sides of your spine. They help keep your back upright."),
    Abs("Rectus abdominis", "Front of belly", R.drawable.muscle_abs,
        "Two bands down the front of your belly, from ribs to pelvis. They help keep your lower back from arching."),
    Hip("Iliopsoas", "Front of hip", R.drawable.muscle_hip,
        "Deep at the front of your hip. This hip flexor brings your thigh toward your torso."),
    Traps("Upper trapezius", "Neck to shoulder", R.drawable.muscle_upper_trap,
        "From the back of your neck to the top of your shoulder. It lifts your shoulder blade and helps it turn upward."),
    Middle("Middle trapezius", "Upper back", R.drawable.muscle_mid_trap,
        "Across your upper back between your spine and shoulder blades. It draws the blades toward your spine."),
    Rhomboids("Rhomboids", "Between blades", R.drawable.muscle_rhomboids,
        "Two muscles on each side beneath the trapezius. They draw your shoulder blades together and steady them.")
}

internal data class MuscleUse(val muscle: Muscle, val primary: Boolean, val function: String) {
    val role get() = if (primary) "Primary" else "Supporting"
}

private fun Muscle.main(action: String) = MuscleUse(this, true, action)
private fun Muscle.support(action: String) = MuscleUse(this, false, action)

// Education is separate from the movement patterns used for planning and search.
internal fun Exercise.musclesWorked(): List<MuscleUse> = when (id) {
    "leg" -> listOf(Quads.main("Straighten your knees to push your body away from the plate."),
        Glutes.main("Straightens your hips as you push through your feet."))
    "chair" -> listOf(Quads.main("Straighten your knees to lift you off the chair."),
        Glutes.main("Brings your hips forward as you stand."),
        Abs.support("Keeps your trunk steady as you lean forward and rise."))
    "squat", "goblet" -> listOf(Quads.main("Control the bend in your knees and straighten them as you stand."),
        Glutes.main("Straightens your hips as you rise from the squat."),
        Abs.support(if (id == "goblet") "Helps you resist the forward pull of the dumbbell."
            else "Keeps your torso steady as your hips move down and back."))
    "chest", "wall", "knees", "floor" -> {
        val push = when (id) {
            "chest" -> "press the handles forward"
            "floor" -> "lift the dumbbells above your chest"
            "wall" -> "push away from the wall"
            else -> "push away from the floor"
        }
        listOf(Chest.main("Draws your upper arms toward the middle as you $push."),
            Triceps.support("Straightens your elbows as you $push."),
            Shoulders.support("The front of each shoulder helps move your upper arm forward during the press."))
    }
    "row", "band", "bent" -> listOf(
        Lats.main("Pulls your upper arms back toward your ribs."),
        Rhomboids.main("Draw your shoulder blades together as your elbows move back."),
        Middle.main("Pulls your shoulder blades inward as you finish the row."),
        Biceps.support("Bends your elbows as you pull " + when (id) {
            "row" -> "the cable handle toward your ribs."
            "band" -> "against the band."
            else -> "the dumbbells up toward your ribs."
        }),
        Rear.support("Helps your upper arms move behind your ribs as you pull.")
    ) + if (id == "bent") {
        listOf(Spinal.support("Keeps your torso steady while you row both weights."))
    } else emptyList()
    "lat" -> listOf(Lats.main("Pulls your upper arms down toward your sides."),
        Biceps.support("Bends your elbows as you bring the bar toward your chest."))
    "bridge" -> listOf(Glutes.main("Lifts your hips off the floor and straighten them."),
        Hamstrings.support("Help lift your hips while your heels stay planted."))
    "rdl" -> listOf(Hamstrings.main("Control the forward bend at your hips and help you stand again."),
        Glutes.main("Brings your hips forward as you return to standing."),
        Spinal.support("Keep your spine steady as the weights move down your thighs."))
    "heel" -> listOf(Abs.main("Keeps your hips from tipping as your heel moves away."),
        Hamstrings.support("Bend your knee to slide your heel back toward you."))
    "deadbug" -> listOf(Abs.main("Keeps your lower back from arching as opposite limbs reach away."),
        Hip.support("Controls the lowering leg and brings your knee back above your hip."))
    "press" -> listOf(Shoulders.main("Lifts your upper arms as you press the weights overhead."),
        Side.main("Helps raise your elbows out to the sides as you press."),
        Traps.support("Helps turn your shoulder blades upward as the weights rise."),
        Triceps.support("Straightens your elbows as you press overhead."))
    "curl" -> listOf(Biceps.main("Bends your elbows to lift the dumbbells toward your shoulders."),
        Grip.support("Hold the handles and keep your wrists steady throughout the curl."))
    "triceps" -> listOf(Triceps.main("Straightens your elbows to push the band down."),
        Grip.support("Keep your grip firm as the band pulls upward."))
    "calf" -> listOf(Calves.main("Raises your heels as you press through the balls of your feet."),
        Soleus.main("Helps lift both heels and controls the descent."))
    "walk", "tread" -> listOf(
        Soleus.main("Controls your shin as your body moves over your planted foot."),
        Calves.main("Helps push you forward as your heel lifts."),
        Quads.main("Control the bend in your knee as your foot takes your weight."),
        Glutes.main("Helps straighten your hip as you step onto that leg."),
        Hamstrings.support("Slow your lower leg just before your foot lands."),
        Shin.support("Lifts your toes as your foot swings forward and lowers them after your heel lands."),
        Hip.support("Brings your thigh forward for the next step."))
    "roll" -> listOf(Traps.main("Raises your shoulders at the start of the roll."),
        Middle.support("Draws your shoulders back as you roll."),
        Rhomboids.support("Help guide your shoulder blades toward each other."))
    "barbell_bench_press", "incline_dumbbell_press" -> listOf(
        Chest.main("Moves your upper arms across your chest as you press."),
        Triceps.support("Straightens your elbows."),
        Shoulders.support("Helps lift your upper arms.")
    )
    "pull_up" -> listOf(
        Lats.main("Draws your upper arms down toward your sides."),
        Biceps.support("Bends your elbows."),
        Grip.support("Keeps your hands on the bar.")
    )
    "chest_supported_row" -> listOf(
        Lats.main("Draws your upper arms back."),
        Rhomboids.main("Draws your shoulder blades together."),
        Middle.main("Helps pull your shoulder blades inward."),
        Biceps.support("Bends your elbows.")
    )
    "lateral_raise" -> listOf(
        Side.main("Lifts your upper arms outward."),
        Traps.support("Helps turn your shoulder blades upward.")
    )
    "rear_delt_fly" -> listOf(
        Rear.main("Moves your upper arms outward and back."),
        Middle.support("Draws your shoulder blades together."),
        Rhomboids.support("Helps steady your shoulder blades.")
    )
    "barbell_back_squat", "bulgarian_split_squat" -> listOf(
        Quads.main("Straightens your knees as you rise."),
        Glutes.main("Straightens your hips as you stand."),
        Abs.support("Helps keep your torso steady.")
    )
    "leg_curl" -> listOf(
        Hamstrings.main("Bends your knees against the pad."),
        Calves.support("Helps bend your knees.")
    )
    "leg_extension" -> listOf(
        Quads.main("Straightens your knees against the pad."),
        Abs.support("Helps steady your trunk against the seat.")
    )
    "plank" -> listOf(
        Abs.main("Helps keep your lower back from arching."),
        Glutes.support("Holds your hips steady.")
    )
    "cable_crunch" -> listOf(
        Abs.main("Draws the ribs toward the pelvis."),
        Hip.support("Helps keep the pelvis steady as your trunk moves.")
    )
    else -> error("Missing muscle guide for $id")
}
