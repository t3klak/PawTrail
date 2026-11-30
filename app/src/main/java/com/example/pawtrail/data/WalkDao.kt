package com.example.pawtrail.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// Database operations for walks. Newest walks come first.
@Dao
interface WalkDao {
    @Query("SELECT * FROM walks ORDER BY date DESC")
    fun getAll(): Flow<List<Walk>>

    // Changed in prompt 9: walks for one dog now go through the walk_dogs table (JOIN)
    @Query("""
        SELECT walks.* FROM walks
        INNER JOIN walk_dogs ON walks.walkId = walk_dogs.walkId
        WHERE walk_dogs.dogId = :dogId
        ORDER BY walks.date DESC
    """)
    fun getForDog(dogId: Int): Flow<List<Walk>>

    @Query("SELECT * FROM walks WHERE walkId = :id")
    fun getById(id: Int): Flow<Walk?>

    // Prompt 9: every walk-dog link (the home screen uses it to show which dogs were on each walk)
    @Query("SELECT * FROM walk_dogs")
    fun getAllWalkDogs(): Flow<List<WalkDog>>

    // Changed in prompt 9: returns the new walk's id, needed for the walk_dogs rows
    @Insert
    suspend fun insert(walk: Walk): Long

    @Insert
    suspend fun insertWalkDogs(walkDogs: List<WalkDog>)

    // Prompt 9: saves the walk and one walk_dogs row per dog together.
    // @Transaction = all or nothing: if something fails, nothing is half-saved.
    @Transaction
    suspend fun insertWalkWithDogs(walk: Walk, dogMoods: Map<Int, String>) {
        val walkId = insert(walk).toInt()
        insertWalkDogs(dogMoods.map { (dogId, mood) -> WalkDog(walkId, dogId, mood) })
    }

    @Update
    suspend fun update(walk: Walk)

    @Delete
    suspend fun delete(walk: Walk)
}