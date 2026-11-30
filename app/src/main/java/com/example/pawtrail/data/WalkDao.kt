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

    // Prompt 11: the dogs (and their moods) on one walk, for Walk Details
    @Query("SELECT * FROM walk_dogs WHERE walkId = :walkId")
    fun getDogsForWalk(walkId: Int): Flow<List<WalkDog>>

    // Prompt 19: this dog's rows in walk_dogs (gives its mood on each walk)
    @Query("SELECT * FROM walk_dogs WHERE dogId = :dogId")
    fun getWalkDogsForDog(dogId: Int): Flow<List<WalkDog>>

    // Prompt 11: remove a walk's dog links (used when editing)
    @Query("DELETE FROM walk_dogs WHERE walkId = :walkId")
    suspend fun deleteWalkDogs(walkId: Int)

    // Changed in prompt 9: returns the new walk's id, needed for the walk_dogs rows
    @Insert
    suspend fun insert(walk: Walk): Long

    @Insert
    suspend fun insertWalkDogs(walkDogs: List<WalkDog>)
    // Prompt 11: UPDATE a walk and replace its dogs/moods, all or nothing.
    // Easiest way to change the dogs: delete the old links, insert the new ones.
    @Transaction
    suspend fun updateWalkWithDogs(walk: Walk, dogMoods: Map<Int, String>) {
        update(walk)
        deleteWalkDogs(walk.walkId)
        insertWalkDogs(dogMoods.map { (dogId, mood) -> WalkDog(walk.walkId, dogId, mood) })
    }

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