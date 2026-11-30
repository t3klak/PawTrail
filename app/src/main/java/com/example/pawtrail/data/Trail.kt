// Reference: GenAI see prompt 17 in report
package com.example.pawtrail.data

import androidx.room.Entity
import androidx.room.PrimaryKey

// Defines the trails table: a saved route the user can come back to.
// It's a copy of a walk's route, so deleting the walk doesn't delete the trail.
@Entity(tableName = "trails")
data class Trail(
    @PrimaryKey(autoGenerate = true) val trailId: Int = 0,
    val name: String,
    val route: String,          // "lat,lng;lat,lng;..." copied from the walk
    val distanceKm: Double,
    val durationMinutes: Int,
    val createdAt: Long,        // when it was saved, in milliseconds
    val isFavourite: Boolean = false,
    val sourceWalkId: Int? = null // which walk it came from (stops saving the same walk twice)
)