package com.example.pawtrail.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// Based on AppDatabase.kt from the Week 8 lab.
// Registers the tables and provides their DAOs.
// Changed in prompt 9: added the walk_dogs table, version 1 → 2
// Changed in prompt 16: added dogs.colorIndex, version 2 → 3
@Database(entities = [Dog::class, Walk::class, WalkDog::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dogDao(): DogDao
    abstract fun walkDao(): WalkDao
}

// Prompt 16: upgrades an existing version 2 database to version 3 without losing any data.
// It adds the new column to the dogs table; existing dogs get colour 0.
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE dogs ADD COLUMN colorIndex INTEGER NOT NULL DEFAULT 0")
    }
}