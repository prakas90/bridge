package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bridge_jobs")
data class BridgeJobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: String, // "BATCH_AUDIO", "BATCH_TTS", "LIVE_WS"
    val avatarLabel: String,
    val audioLabel: String,
    val serverUrl: String,
    val status: String, // "UPLOADING", "PROCESSING", "COMPLETED", "FAILED"
    val remoteJobId: String? = null,
    val localVideoPath: String? = null,
    val fps: Int = 25,
    val bboxShift: Int = 0,
    val batchSize: Int = 8,
    val latencyMs: Long = 0L,
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)
