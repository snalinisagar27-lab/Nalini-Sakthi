package com.example.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface InterviewDao {
    @Query("SELECT * FROM interview_results ORDER BY timestamp DESC")
    fun getAllResults(): Flow<List<InterviewResult>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(result: InterviewResult)

    @Query("DELETE FROM interview_results WHERE id = :id")
    suspend fun deleteResultById(id: Int)
}
