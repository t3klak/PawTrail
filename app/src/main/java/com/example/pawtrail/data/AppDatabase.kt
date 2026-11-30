package com.example.pawtrail.data

import androidx.room.Database
import androidx.room.RoomDatabase

// Based on AppDatabase.kt from the Week 8 lab.
// Registers both tables and provides their DAOs.
// Changed in prompt 9: added the walk_dogs table, version 1 → 2
@Database(entities = [Dog::class, Walk::class, WalkDog::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dogDao(): DogDao
    abstract fun walkDao(): WalkDao
}