package com.example.pawtrail.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import android.content.Context
import androidx.room.Room

// Based on AppDatabase.kt from the Week 8 lab.
// Registers the tables and provides their DAOs.
// Changed in prompt 9: added the walk_dogs table, version 1 → 2
// Changed in prompt 16: added dogs.colorIndex, version 2 → 3
// Changed in prompt 17: added the trails table, version 3 → 4
@Database(entities = [Dog::class, Walk::class, WalkDog::class, Trail::class], version = 4, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dogDao(): DogDao
    abstract fun walkDao(): WalkDao
    abstract fun trailDao(): TrailDao // Prompt 17

    // Prompt 20: one database for the whole app. MainActivity and the background reminder
    // both call getDatabase(), so they share the same instance instead of opening two.
    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "pawtrail_database"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4) // prompts 16 + 17
                    .fallbackToDestructiveMigration(dropAllTables = true) // prompt 9
                    .build()
                    .also { INSTANCE = it }
            }
    }
}

// Prompt 16: upgrades an existing version 2 database to version 3 without losing any data.
// It adds the new column to the dogs table; existing dogs get colour 0.
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE dogs ADD COLUMN colorIndex INTEGER NOT NULL DEFAULT 0")
    }
}
// Prompt 17: upgrades version 3 to 4 by creating the trails table (existing data is kept).
// The columns must match Trail.kt exactly, or Room refuses to open the database.
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS trails (
                trailId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                name TEXT NOT NULL,
                route TEXT NOT NULL,
                distanceKm REAL NOT NULL,
                durationMinutes INTEGER NOT NULL,
                createdAt INTEGER NOT NULL,
                isFavourite INTEGER NOT NULL,
                sourceWalkId INTEGER
            )
            """.trimIndent()
        )
    }
}