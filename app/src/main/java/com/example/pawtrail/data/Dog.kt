package com.example.pawtrail.data

import androidx.room.Entity
import androidx.room.PrimaryKey

// Based on Note.kt from the Week 8 lab.
// Defines the dogs table. Each property becomes a column.
@Entity(tableName = "dogs")
data class Dog(
    @PrimaryKey(autoGenerate = true) val dogId: Int = 0,
    val name: String,
    val breed: String,
    val birthYear: Int,
    val dailyGoalMinutes: Int
)