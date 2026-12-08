package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bridge_logs")
data class BridgeLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val level: String, // "INFO", "HTTP", "WS", "ERROR"
    val endpoint: String,
    val statusCode: Int? = null,
    val latencyMs: Long? = null,
    val summary: String,
    val detail: String = "",
)
