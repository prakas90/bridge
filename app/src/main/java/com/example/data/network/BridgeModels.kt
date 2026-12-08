package com.example.data.network

data class HealthStatus(
    val reachable: Boolean,
    val status: String,
    val model: String? = null,
    val gpuName: String? = null,
    val vramUsedMb: Int? = null,
    val vramTotalMb: Int? = null,
    val latencyMs: Long = 0L,
    val rawPayload: String = "",
    val errorMessage: String? = null,
)

data class RemoteAvatar(
    val id: String,
    val name: String,
    val thumbnailUrl: String? = null,
    val defaultFps: Int? = null,
)

data class InferenceParams(
    val fps: Int = 25,
    val bboxShift: Int = 0,
    val batchSize: Int = 8,
    val extraMargin: Int = 10,
    val parsingMode: String = "jaw",
)

data class SynthesizeOutcome(
    val success: Boolean,
    val remoteJobId: String? = null,
    val localVideoPath: String? = null,
    val latencyMs: Long = 0L,
    val errorMessage: String? = null,
)

enum class WsConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR,
}

data class LiveStreamTelemetry(
    val state: WsConnectionState = WsConnectionState.DISCONNECTED,
    val framesReceived: Int = 0,
    val bytesSent: Long = 0L,
    val serverFps: Float = 0f,
    val latencyMs: Long = 0L,
    val statusMessage: String = "Idle",
    val errorMessage: String? = null,
)
