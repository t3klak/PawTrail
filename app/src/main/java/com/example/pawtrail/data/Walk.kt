package com.example.pawtrail.data

import androidx.room.Entity
import androidx.room.PrimaryKey

// Defines the walks table.
// Changed in prompt 9: dogId and mood moved to the walk_dogs table (WalkDog),
// so a walk can have more than one dog, each with its own mood.
@Entity(tableName = "walks")
data class Walk(
    @PrimaryKey(autoGenerate = true) val walkId: Int = 0,
    val date: Long,
    val durationMinutes: Int,
    val distanceKm: Double,
    val steps: Int,
    val route: String = "",
    val weather: String = "",
    val notes: String = ""
)