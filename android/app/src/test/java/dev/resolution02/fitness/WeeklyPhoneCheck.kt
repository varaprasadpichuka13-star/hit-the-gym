package dev.resolution02.fitness

import java.io.File
import java.time.DayOfWeek.*
import java.time.LocalDate

// Test-only entry point for Android's runtime, using the installed APK and a temporary
// shell-owned directory. It never opens the application stores or changes user answers.
object WeeklyPhoneCheck {
    @JvmStatic fun main(args: Array<String>) {
        val date = LocalDate.parse(args[1])
        val folder = File(args[2])
        require(folder.canonicalPath.startsWith("/data/local/tmp/fitness-week-"))
        require(date.dayOfWeek == MONDAY)
        for (level in Experience.entries) {
            val program = requireNotNull(gymProgram(level))
            val screening = Screening(Flag.entries.associateWith { false }, ActivityLevel.Trained,
                Gear.entries.toSet() - Gear.None, 60, days = program.gymDays)
            val profile = Profile(step = Step.Home, age = 30, days = program.gymDays.size, experience = level,
                goals = setOf(Goal.Strength), locations = setOf(Location.Gym))
            val file = File(folder, level.name)
            if (args[0] == "save") {
                for (flag in Flag.entries) {
                    check(!screening.copy(flags = screening.flags - flag).ready(profile))
                    check(!screening.copy(flags = screening.flags + (flag to true)).ready(profile))
                }
                val j = Journal(screening)
                check(!j.canActivate(profile))
                val entry = TrainerAction.Record(8, 10.0, null, Effort.Good, true)
                val partial = j.applyConfirmed(profile, Proposal(j.revision, date,
                    TrainerAction.ManualSet(0, entry), date), date, Tick(1000, 1000))
                check(file.createNewFile())
                file.writeText(partial.encode())
                println("$level screening and save OK")
            } else {
                val saved = decode(file.readText())
                check(!saved.matches(profile) && saved.weekly.isEmpty())
                val partial = requireNotNull(saved.on(date))
                check(partial.phase == Phase.Partial && partial.current.logs.single().kg == 10.0)
                check(partial.matchesTargets(program.dayFor(MONDAY, 1, false)))
                check(saved.on(date.plusWeeks(520)) == null)
                for (day in values()) {
                    val diary = saved.manualDay(profile, date.with(day))
                    check((day in program.gymDays) == (diary != null))
                }
                println("$level reload, preview and recovery OK")
            }
        }
    }
}
