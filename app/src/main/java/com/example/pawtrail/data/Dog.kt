package com.example.pawtrail.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo

// Based on Note.kt from the Week 8 lab.
// Defines the dogs table. Each property becomes a column.
@Entity(tableName = "dogs")
data class Dog(
    @PrimaryKey(autoGenerate = true) val dogId: Int = 0,
    val name: String,
    val breed: String,
    val birthYear: Int,
    val dailyGoalMinutes: Int,
    // Prompt 16: which chart colour this dog uses (a position in dogColorOptions, 0–5)
    @ColumnInfo(defaultValue = "0") val colorIndex: Int = 0
)