package dev.resolution02.fitness

import java.time.DayOfWeek.*

/**
 * Exact exercise prescriptions transcribed from the owner's final Notion plans.
 * These are previews only until the plan's remaining safety/session-block review is approved.
 */
private const val REVIEW_PENDING =
    "Warm-up, cooldown, alternatives and equipment-availability review pending"

private fun n(id: String, sets: Int, low: Int, high: Int = low, rest: Int,
              perSide: Boolean = false) =
    Prescription(id, sets, low, high, rest, perSide)

private fun session(title: String, split: Split, vararg items: Prescription) =
    ProgramDay(title, split, items.toList(), pending = REVIEW_PENDING)

private fun beginnerSession(title: String, split: Split, vararg items: Prescription) =
    ProgramDay(title, split, items.toList(),
        pending = "Weeks 1–2: use two sets per exercise and learn technique. From week 3, use the listed sets if recovery is good. $REVIEW_PENDING")

private fun recovery(title: String = "Recovery") = ProgramDay(title)

internal val notionBeginnerProgram = GymProgram("beginner-notion-final-v1", linkedMapOf(
    MONDAY to beginnerSession("Full Body A", Split.Full,
        n("leg",3,10,rest=90), n("chest",3,10,rest=90), n("lat",3,10,rest=90),
        n("rdl",2,10,rest=90), n("lateral_raise",2,12,rest=60), n("curl",2,12,rest=60),
        n("deadbug",2,8,rest=60,perSide=true)),
    TUESDAY to recovery(),
    WEDNESDAY to beginnerSession("Full Body B", Split.Full,
        n("goblet",3,10,rest=90), n("incline_dumbbell_press",3,10,rest=90),
        n("row",3,10,rest=90), n("bridge",2,12,rest=60), n("press",2,10,rest=90),
        n("triceps",2,12,rest=60), n("plank",2,20,rest=60)),
    THURSDAY to recovery(),
    FRIDAY to beginnerSession("Full Body C", Split.Full,
        n("leg",3,12,rest=90), n("floor",3,10,rest=90), n("lat",3,10,rest=90),
        n("leg_curl",2,12,rest=60), n("lateral_raise",2,12,rest=60),
        n("calf",2,15,rest=60), n("deadbug",2,8,rest=60,perSide=true)),
    SATURDAY to recovery("Recovery"),
    SUNDAY to recovery()
))

internal val notionIntermediateProgram = GymProgram("intermediate-notion-final-v1", linkedMapOf(
    MONDAY to session("Upper A", Split.Upper,
        n("chest",3,8,12,120), n("row",3,8,12,120), n("lat",2,8,12,90),
        n("press",3,8,12,120), n("curl",2,10,12,60), n("triceps",2,10,12,60)),
    TUESDAY to session("Lower A", Split.Lower,
        n("goblet",3,8,12,120), n("rdl",3,8,12,120), n("leg",3,10,12,120),
        n("calf",3,12,15,60), n("deadbug",2,10,10,60,true)),
    WEDNESDAY to recovery(),
    THURSDAY to session("Upper B", Split.Upper,
        n("incline_dumbbell_press",3,8,12,120), n("chest_supported_row",3,8,12,120),
        n("lat",3,8,12,90), n("lateral_raise",3,12,15,60),
        n("curl",2,10,12,60), n("triceps",2,10,12,60)),
    FRIDAY to session("Lower B", Split.Lower,
        n("bulgarian_split_squat",3,8,10,120,true), n("leg_curl",3,10,12,90),
        n("leg_extension",2,10,15,90), n("bridge",3,10,12,90),
        n("calf",3,12,15,60), n("plank",2,30,30,60)),
    SATURDAY to recovery(),
    SUNDAY to recovery()
))

internal val notionAdvancedProgram = GymProgram("advanced-notion-final-v1", linkedMapOf(
    MONDAY to session("Push", Split.Pushing,
        n("barbell_bench_press",3,5,8,180), n("incline_dumbbell_press",3,8,12,120),
        n("press",2,8,12,120), n("lateral_raise",3,12,15,60), n("triceps",3,10,15,60)),
    TUESDAY to session("Pull", Split.Pulling,
        n("pull_up",3,6,10,120), n("chest_supported_row",3,8,12,120),
        n("row",2,10,12,90), n("rear_delt_fly",3,12,15,60), n("curl",3,10,12,60)),
    WEDNESDAY to session("Legs", Split.Legs,
        n("barbell_back_squat",3,5,8,180), n("leg",2,10,12,120),
        n("leg_curl",3,10,12,90), n("calf",3,12,15,60), n("plank",3,30,45,60)),
    THURSDAY to recovery(),
    FRIDAY to session("Upper Body", Split.Upper,
        n("chest",3,8,12,120), n("chest_supported_row",3,8,12,120),
        n("lat",3,8,12,90), n("lateral_raise",2,12,15,60),
        n("curl",2,10,12,60), n("triceps",2,10,15,60)),
    SATURDAY to session("Lower Body", Split.Lower,
        n("rdl",3,6,10,180), n("bulgarian_split_squat",2,8,12,120,true),
        n("leg_extension",3,10,15,90), n("leg_curl",2,10,12,90),
        n("calf",3,12,15,60), n("cable_crunch",2,12,15,60)),
    SUNDAY to recovery()
))
