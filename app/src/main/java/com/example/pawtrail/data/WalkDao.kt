package com.example.pawtrail.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// Database operations for walks. Newest walks come first.
@Dao
interface WalkDao {
    @Query("SELECT * FROM walks ORDER BY date DESC")
    fun getAll(): Flow<List<Walk>>

    @Query("SELECT * FROM walks WHERE dogId = :dogId ORDER BY date DESC")
    fun getForDog(dogId: Int): Flow<List<Walk>>

    @Query("SELECT * FROM walks WHERE walkId = :id")
    fun getById(id: Int): Flow<Walk?>

    @Insert
    suspend fun insert(walk: Walk)

    @Update
    suspend fun update(walk: Walk)

    @Delete
    suspend fun delete(walk: Walk)
}