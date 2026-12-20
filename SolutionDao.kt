package com.solverai.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SolutionDao {
    @Query("SELECT * FROM solutions ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<SolutionEntity>>

    @Query("SELECT * FROM solutions WHERE id = :id")
    suspend fun getById(id: Long): SolutionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SolutionEntity): Long

    @Query("UPDATE solutions SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Delete
    suspend fun delete(entity: SolutionEntity)

    @Query("DELETE FROM solutions")
    suspend fun clearAll()
}
