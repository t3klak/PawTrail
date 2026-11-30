// Reference: GenAI see prompt 8 in report
package com.example.pawtrail.model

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

// The walk that has just finished on Live Walk, waiting to be saved.
data class FinishedWalk(
    val startTime: Long,        // when the walk started, in milliseconds
    val durationSeconds: Long,
    val distanceMeters: Double,
    val route: String           // the GPS points as text: "lat,lng;lat,lng;..."
)

// Based on NoteViewModel from the Week 8 lab.
// Holds the walk that just finished, then saves it to the database with the chosen dog and mood.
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

    // Called by Live Walk when Finish is pressed: keep the walk's numbers until it's saved.
    fun finishWalk(durationSeconds: Long, distanceMeters: Double, route: String) {
        _finishedWalk.value = FinishedWalk(
            startTime = System.currentTimeMillis() - durationSeconds * 1000,
            durationSeconds = durationSeconds,
            distanceMeters = distanceMeters,
            route = route
        )
    }

    // INSERT: save the finished walk for the chosen dog, then clear it.
    fun saveWalk(dogId: Int, mood: String, notes: String) {
        val walk = _finishedWalk.value ?: return
        viewModelScope.launch {
            walkDao.insert(
                Walk(
                    dogId = dogId,
                    date = walk.startTime,
                    durationMinutes = ((walk.durationSeconds + 30) / 60).toInt(), // nearest minute
                    distanceKm = walk.distanceMeters / 1000,
                    steps = 0, // filled in once the step counter is added
                    route = walk.route,
                    mood = mood,
                    notes = notes.trim()
                )
            )
            _finishedWalk.value = null
        }
    }

    // The user chose not to keep this walk.
    fun discardWalk() {
        _finishedWalk.value = null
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