package com.example.pawtrail.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// Based on NoteDao.kt from the Week 8 lab.
@Dao
interface DogDao {
    @Query("SELECT * FROM dogs ORDER BY name")
    fun getAll(): Flow<List<Dog>>

    @Query("SELECT * FROM dogs WHERE dogId = :id")
    fun getById(id: Int): Flow<Dog?>

    @Insert
    suspend fun insert(dog: Dog)

    @Update
    suspend fun update(dog: Dog)

    @Delete
    suspend fun delete(dog: Dog)
}