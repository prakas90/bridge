package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BridgeDao {
    @Query("SELECT * FROM bridge_jobs ORDER BY createdAt DESC")
    fun observeJobs(): Flow<List<BridgeJobEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJob(job: BridgeJobEntity): Long

    @Update
    suspend fun updateJob(job: BridgeJobEntity)

    @Query("DELETE FROM bridge_jobs WHERE id = :jobId")
    suspend fun deleteJobById(jobId: Long)

    @Query("SELECT * FROM bridge_logs ORDER BY timestamp DESC LIMIT 200")
    fun observeLogs(): Flow<List<BridgeLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: BridgeLogEntity)

    @Query("DELETE FROM bridge_logs")
    suspend fun clearLogs()
}
