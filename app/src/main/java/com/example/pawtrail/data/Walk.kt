package com.example.pawtrail.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// Defines the walks table. Each walk belongs to one dog (dogId links to the dogs table).
@Entity(
    tableName = "walks",
    foreignKeys = [
        ForeignKey(
            entity = Dog::class,
            parentColumns = ["dogId"],
            childColumns = ["dogId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("dogId")]
)
data class Walk(
    @PrimaryKey(autoGenerate = true) val walkId: Int = 0,
    val dogId: Int,
    val date: Long,
    val durationMinutes: Int,
    val distanceKm: Double,
    val steps: Int,
    val route: String = "",
    val weather: String = "",
    val mood: String,
    val notes: String = ""
)