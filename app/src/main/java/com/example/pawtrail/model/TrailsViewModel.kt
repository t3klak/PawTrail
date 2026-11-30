// Reference: GenAI see prompt 17 in report
package com.example.pawtrail.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.pawtrail.data.Trail
import com.example.pawtrail.data.TrailDao
import com.example.pawtrail.data.Walk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Based on NoteViewModel from the Week 8 lab.
// Trails: save a walk's route as a trail, favourite it, delete it.
class TrailsViewModel(private val trailDao: TrailDao) : ViewModel() {

    // SELECT: all trails, favourites first
    val trails: StateFlow<List<Trail>> = trailDao.getAll().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Is this walk already a trail? (Walk Details uses it to grey out the button)
    fun isWalkSaved(walkId: Int): Flow<Boolean> = trailDao.isWalkSaved(walkId)

    // INSERT: copy the walk's route, distance and time into a new trail
    fun saveWalkAsTrail(walk: Walk, name: String) {
        viewModelScope.launch {
            trailDao.insert(
                Trail(
                    name = name.trim(),
                    route = walk.route,
                    distanceKm = walk.distanceKm,
                    durationMinutes = walk.durationMinutes,
                    createdAt = System.currentTimeMillis(),
                    sourceWalkId = walk.walkId
                )
            )
        }
    }

    // UPDATE: star / unstar (copy with isFavourite flipped)
    fun toggleFavourite(trail: Trail) {
        viewModelScope.launch { trailDao.update(trail.copy(isFavourite = !trail.isFavourite)) }
    }

    // DELETE: remove the trail (the original walk is kept)
    fun deleteTrail(trail: Trail) {
        viewModelScope.launch { trailDao.delete(trail) }
    }

    // Tells Android how to create this ViewModel with the DAO it needs (same as the lab)
    companion object {
        fun factory(trailDao: TrailDao): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(TrailsViewModel::class.java))
                    return TrailsViewModel(trailDao) as T
                }
            }
    }
}