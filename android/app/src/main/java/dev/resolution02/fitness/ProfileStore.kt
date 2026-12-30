package dev.resolution02.fitness

import android.app.Application
import androidx.datastore.preferences.core.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import java.io.IOException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val step = stringPreferencesKey("step")
private val complete = booleanPreferencesKey("complete")
private val theme = booleanPreferencesKey("dark")
private val dismissed = booleanPreferencesKey("profile_reminder_dismissed")
private val age = intPreferencesKey("age")
private val height = doublePreferencesKey("height_cm")
private val weight = doublePreferencesKey("weight_kg")
private val imperialHeight = booleanPreferencesKey("inches")
private val imperialWeight = booleanPreferencesKey("pounds")
private val goals = stringSetPreferencesKey("goals")
private val goalText = stringPreferencesKey("goal_other")
private val targets = stringSetPreferencesKey("target_muscles")
private val experience = stringPreferencesKey("experience")
private val places = stringSetPreferencesKey("places")
private val placeText = stringPreferencesKey("place_other")
private val days = intPreferencesKey("days")
private val workoutMinutes = intPreferencesKey("workout_minutes")

fun Preferences.readProfile() = Profile(
    profileReminderDismissed = this[dismissed] ?: false,
    step = when {
        this[complete] == true -> Step.Home
        // The old last page collected availability. Keep it and resume at the new question.
        this[step] == "Routine" -> Step.Muscles
        else -> Step.entries.find { it.name == this[step] } ?: Step.Welcome
    },
    targets = TargetMuscle.entries.filterTo(mutableSetOf()) { it.name in this[targets].orEmpty() },
    dark = this[theme], age = this[age], cm = this[height], kg = this[weight],
    inches = this[imperialHeight] ?: false, pounds = this[imperialWeight] ?: false,
    goals = this[goals].orEmpty().mapTo(mutableSetOf(), Goal::valueOf),
    goalText = this[goalText].orEmpty(),
    experience = this[experience]?.let(Experience::valueOf),
    locations = this[places].orEmpty().mapTo(mutableSetOf(), Location::valueOf),
    placeText = this[placeText].orEmpty(), days = this[days], workoutMinutes = this[workoutMinutes]
)

fun MutablePreferences.writeProfile(p: Profile) {
    fun <T> put(key: Preferences.Key<T>, value: T?) {
        if (value == null) remove(key) else this[key] = value
    }
    this[step] = p.step.name
    this[complete] = p.completed
    put(theme, p.dark)
    this[dismissed] = p.profileReminderDismissed
    put(age, p.age)
    put(height, p.cm)
    put(weight, p.kg)
    put(imperialHeight, p.inches)
    put(imperialWeight, p.pounds)
    this[goals] = p.goals.map { it.name }.toSet()
    put(goalText, p.goalText.takeIf { Goal.Other in p.goals && it.isNotBlank() })
    put(targets, p.targets.map { it.name }.toSet().ifEmpty { null })
    put(experience, p.experience?.name)
    this[places] = p.locations.map { it.name }.toSet()
    put(placeText, p.placeText.takeIf { Location.Other in p.locations && it.isNotBlank() })
    put(days, p.days)
    put(workoutMinutes, p.workoutMinutes)
}

class FitnessApplication : Application() {
    val profileDisk by lazy { PreferenceDataStoreFactory.create {
        File(noBackupFilesDir, "profile.preferences_pb")
    } }
    val checklistDisk by lazy { PreferenceDataStoreFactory.create {
        File(noBackupFilesDir, "checklist.preferences_pb")
    } }
    val journalDisk by lazy { PreferenceDataStoreFactory.create {
        File(noBackupFilesDir, "training.preferences_pb")
    } }
}

class ProfileStore(app: Application) : AndroidViewModel(app) {
    private val disk = (app as FitnessApplication).profileDisk
    val current = MutableStateFlow<Profile?>(null)
    val failed = MutableStateFlow(false)
    val finishing = MutableStateFlow(false)
    private val saves = Channel<Profile>(Channel.CONFLATED)
    private var pending: Profile? = null

    init {
        load()
        viewModelScope.launch {
            for (snapshot in saves) {
                try {
                    disk.edit { it.writeProfile(snapshot) }
                    if (snapshot.completed && finishing.value) {
                        current.value = snapshot
                        finishing.value = false
                    }
                    failed.value = false
                } catch (_: IOException) {
                    failed.value = true
                }
            }
        }
    }

    private fun load() = viewModelScope.launch {
        try {
            current.value = disk.data.first().readProfile()
            failed.value = false
        } catch (_: IOException) {
            failed.value = true
        }
    }

    fun retry() {
        failed.value = false
        pending?.let { saves.trySend(it) } ?: load()
    }

    fun update(p: Profile) {
        if (finishing.value) return
        pending = p
        if (p.completed && current.value?.completed == false) finishing.value = true
        else current.value = p
        saves.trySend(p)
    }
}
