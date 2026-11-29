package com.example.pawtrail.data

import androidx.room.Database
import androidx.room.RoomDatabase

// Based on AppDatabase.kt from the Week 8 lab.
// Registers both tables and provides their DAOs.
@Database(entities = [Dog::class, Walk::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dogDao(): DogDao
    abstract fun walkDao(): WalkDao
}