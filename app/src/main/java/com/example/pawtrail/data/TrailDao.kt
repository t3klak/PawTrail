// Reference: GenAI see prompt 17 in report
package com.example.pawtrail.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// Database operations for trails. Favourites first, then newest first.
@Dao
interface TrailDao {
    @Query("SELECT * FROM trails ORDER BY isFavourite DESC, createdAt DESC")
    fun getAll(): Flow<List<Trail>>

    // True if this walk has already been saved as a trail
    @Query("SELECT EXISTS(SELECT 1 FROM trails WHERE sourceWalkId = :walkId)")
    fun isWalkSaved(walkId: Int): Flow<Boolean>

    @Insert
    suspend fun insert(trail: Trail)

    @Update
    suspend fun update(trail: Trail)

    @Delete
    suspend fun delete(trail: Trail)
}