// Reference: GenAI see prompt 8 and prompt 9 in report
// Reference: GenAI see prompt 10 in report
package com.example.pawtrail.model
import com.example.pawtrail.network.WeatherApi
import com.example.pawtrail.network.toStoredText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.pawtrail.data.Dog
import com.example.pawtrail.data.DogDao
import com.example.pawtrail.data.Walk
import com.example.pawtrail.data.WalkDao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.example.pawtrail.data.WalkDog
import kotlinx.coroutines.flow.Flow

// The walk that has just finished on Live Walk, waiting to be saved.
// The walk that has just finished on Live Walk, waiting to be saved.
data class FinishedWalk(
    val startTime: Long,        // when the walk started, in milliseconds
    val durationSeconds: Long,
    val distanceMeters: Double,
    val route: String,          // the GPS points as text: "lat,lng;lat,lng;..."
    val steps: Int,             // Prompt 12: steps counted on the walk
    val weather: String = ""    // Prompt 14: weather where the walk ended, as "temperature,code"
)

// Based on NoteViewModel from the Week 8 lab.
// Holds the walk that just finished, then saves it with the chosen dogs and their moods.
class WalkViewModel(private val walkDao: WalkDao, dogDao: DogDao) : ViewModel() {

    // SELECT: the dogs to choose from on the Save Walk screen.
    val dogs: StateFlow<List<Dog>> = dogDao.getAll().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // The finished walk waiting to be saved (null when there isn't one).
    private val _finishedWalk = MutableStateFlow<FinishedWalk?>(null)
    val finishedWalk: StateFlow<FinishedWalk?> = _finishedWalk.asStateFlow()

    // Prompt 9: the dogs chosen for this walk and each one's mood, e.g. {1 → "Happy", 2 → "Tired"}.
    // A dog is "selected" if it is in this map.
    // Changed in prompt 10: each chosen dog has a set of mood labels, e.g. {1 → {"Happy", "Barky"}}.
    // A dog is "selected" if it is in this map (its set can be empty).
    private val _dogMoods = MutableStateFlow<Map<Int, Set<String>>>(emptyMap())
    val dogMoods: StateFlow<Map<Int, Set<String>>> = _dogMoods.asStateFlow()

    // Called by Live Walk when Finish is pressed: keep the walk's numbers until it's saved.
    fun finishWalk(durationSeconds: Long, distanceMeters: Double, route: String, steps: Int) {
        _finishedWalk.value = FinishedWalk(
            startTime = System.currentTimeMillis() - durationSeconds * 1000,
            durationSeconds = durationSeconds,
            distanceMeters = distanceMeters,
            route = route,
            steps = steps
        )
        _dogMoods.value = emptyMap() // start with no dogs chosen
        // Prompt 14: look up the weather at the walk's last GPS point, and keep it with the walk.
        // Runs in the background; the Save Walk screen shows it as soon as it arrives.
        val lastPoint = route.substringAfterLast(";").split(",")
        val lat = lastPoint.getOrNull(0)?.toDoubleOrNull()
        val lng = lastPoint.getOrNull(1)?.toDoubleOrNull()
        if (lat != null && lng != null) {
            viewModelScope.launch {
                try {
                    val current = WeatherApi.service.getCurrentWeather(lat, lng).current
                    _finishedWalk.value = _finishedWalk.value?.copy(weather = current.toStoredText())
                } catch (e: Exception) {
                    e.printStackTrace() // no internet: the walk is saved without weather
                }
            }
        }
    }

    // Tap a dog chip → add it (with no moods yet) or remove it if already chosen.
    fun toggleDog(dogId: Int) {
        val current = _dogMoods.value
        _dogMoods.value = if (dogId in current) current - dogId else current + (dogId to emptySet())
    }

    // Changed in prompt 10: tap a mood label → add it to that dog's moods, or remove it if already there.
    fun toggleMood(dogId: Int, mood: String) {
        val moods = _dogMoods.value[dogId] ?: return
        val newMoods = if (mood in moods) moods - mood else moods + mood
        _dogMoods.value = _dogMoods.value + (dogId to newMoods)
    }

    // INSERT: save the walk plus one walk_dogs row per chosen dog, then clear everything.
    fun saveWalk(notes: String) {
        val walk = _finishedWalk.value ?: return
        val dogMoods = _dogMoods.value
        if (dogMoods.isEmpty()) return // a walk must have at least one dog
        viewModelScope.launch {
            walkDao.insertWalkWithDogs(
                Walk(
                    date = walk.startTime,
                    durationMinutes = ((walk.durationSeconds + 30) / 60).toInt(), // nearest minute
                    distanceKm = walk.distanceMeters / 1000,
                    steps = walk.steps,     // Prompt 12: from the step counter
                    route = walk.route,
                    weather = walk.weather, // Prompt 14
                    notes = notes.trim()
                ),
                // Prompt 10: store each dog's moods as text, e.g. "Happy,Barky"
                dogMoods.mapValues { (_, moods) -> moods.joinToString(",") }
            )
            _finishedWalk.value = null
            _dogMoods.value = emptyMap()
        }
    }

    // The user chose not to keep this walk.
    fun discardWalk() {
        _finishedWalk.value = null
        _dogMoods.value = emptyMap()
    }
    // Prompt 11 READ: one walk and its dogs, for Walk Details (live Flows from Room)
    fun getWalk(walkId: Int): Flow<Walk?> = walkDao.getById(walkId)
    fun getWalkDogs(walkId: Int): Flow<List<WalkDog>> = walkDao.getDogsForWalk(walkId)

    // Prompt 11 UPDATE: save the edited dogs, moods and notes. Time, distance and route stay as recorded.
    fun updateWalk(walk: Walk, notes: String, dogMoods: Map<Int, Set<String>>) {
        if (dogMoods.isEmpty()) return // a walk must have at least one dog
        viewModelScope.launch {
            walkDao.updateWalkWithDogs(
                walk.copy(notes = notes.trim()),
                dogMoods.mapValues { (_, moods) -> moods.joinToString(",") }
            )
        }
    }

    // Prompt 11 DELETE: remove the walk (CASCADE removes its walk_dogs rows too)
    fun deleteWalk(walk: Walk) {
        viewModelScope.launch { walkDao.delete(walk) }
    }

    // Tells Android how to create this ViewModel with the DAOs it needs (same as the lab).
    companion object {
        fun factory(walkDao: WalkDao, dogDao: DogDao): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(WalkViewModel::class.java))
                    return WalkViewModel(walkDao, dogDao) as T
                }
            }
    }
}