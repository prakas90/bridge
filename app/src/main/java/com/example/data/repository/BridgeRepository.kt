package com.example.data.repository

import android.net.Uri
import com.example.data.local.BridgeConfig
import com.example.data.local.BridgeDao
import com.example.data.local.BridgeJobEntity
import com.example.data.local.BridgeLogEntity
import com.example.data.local.BridgePreferencesRepository
import com.example.data.network.HealthStatus
import com.example.data.network.InferenceParams
import com.example.data.network.MuseTalkBridgeClient
import com.example.data.network.RemoteAvatar
import com.example.data.network.SynthesizeOutcome
import com.example.data.network.WebSocketBridgeSession
import java.io.File
import kotlinx.coroutines.flow.Flow

class BridgeRepository(
    private val dao: BridgeDao,
    private val preferences: BridgePreferencesRepository,
    private val client: MuseTalkBridgeClient,
) {
    val configFlow: Flow<BridgeConfig> = preferences.configFlow
    val jobsFlow: Flow<List<BridgeJobEntity>> = dao.observeJobs()
    val logsFlow: Flow<List<BridgeLogEntity>> = dao.observeLogs()

    suspend fun saveConfig(config: BridgeConfig) = preferences.saveConfig(config)

    suspend fun updateInferenceDefaults(params: InferenceParams) {
        preferences.updateInferenceDefaults(
            fps = params.fps,
            bboxShift = params.bboxShift,
            batchSize = params.batchSize,
            extraMargin = params.extraMargin,
            parsingMode = params.parsingMode,
        )
    }

    suspend fun updateTikTokHostSettings(
        relayUrl: String,
        username: String,
        personaPrompt: String,
        autoReply: Boolean,
        speakAloud: Boolean,
    ) {
        preferences.updateTikTokHostSettings(
            relayUrl = relayUrl,
            username = username,
            personaPrompt = personaPrompt,
            autoReply = autoReply,
            speakAloud = speakAloud,
        )
    }

    suspend fun updateVoiceSettings(
        engineMode: String,
        geminiVoiceId: String,
        stylePreset: String,
        localVoiceName: String,
        localPitch: Float,
        localSpeed: Float,
    ) {
        preferences.updateVoiceSettings(
            engineMode = engineMode,
            geminiVoiceId = geminiVoiceId,
            stylePreset = stylePreset,
            localVoiceName = localVoiceName,
            localPitch = localPitch,
            localSpeed = localSpeed,
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) = preferences.setDarkTheme(enabled)

    suspend fun checkHealth(config: BridgeConfig): HealthStatus {
        return client.checkHealth(config) { level, endpoint, code, latency, summary, detail ->
            dao.insertLog(
                BridgeLogEntity(
                    level = level,
                    endpoint = endpoint,
                    statusCode = code,
                    latencyMs = latency,
                    summary = summary,
                    detail = detail,
                ),
            )
        }
    }

    suspend fun fetchAvatars(config: BridgeConfig): Result<List<RemoteAvatar>> {
        return client.fetchAvatars(config) { level, endpoint, code, latency, summary, detail ->
            dao.insertLog(
                BridgeLogEntity(
                    level = level,
                    endpoint = endpoint,
                    statusCode = code,
                    latencyMs = latency,
                    summary = summary,
                    detail = detail,
                ),
            )
        }
    }

    suspend fun runSynthesisJob(
        config: BridgeConfig,
        avatarUri: Uri?,
        remoteAvatarId: String?,
        avatarLabel: String,
        audioFile: File?,
        audioUri: Uri?,
        ttsText: String?,
        audioLabel: String,
        params: InferenceParams,
    ): SynthesizeOutcome {
        val mode = if (!ttsText.isNullOrBlank() && audioFile == null && audioUri == null) "BATCH_TTS" else "BATCH_AUDIO"
        val jobId = dao.insertJob(
            BridgeJobEntity(
                mode = mode,
                avatarLabel = avatarLabel,
                audioLabel = audioLabel,
                serverUrl = config.normalizedBaseUrl(),
                status = "UPLOADING",
                fps = params.fps,
                bboxShift = params.bboxShift,
                batchSize = params.batchSize,
            ),
        )

        val outcome = client.synthesizeBatch(
            config = config,
            avatarUri = avatarUri,
            remoteAvatarId = remoteAvatarId,
            audioFile = audioFile,
            audioUri = audioUri,
            ttsText = ttsText,
            params = params,
            onStageUpdate = { stage ->
                dao.updateJob(
                    BridgeJobEntity(
                        id = jobId,
                        mode = mode,
                        avatarLabel = avatarLabel,
                        audioLabel = audioLabel,
                        serverUrl = config.normalizedBaseUrl(),
                        status = stage,
                        fps = params.fps,
                        bboxShift = params.bboxShift,
                        batchSize = params.batchSize,
                    ),
                )
            },
            onLog = { level, endpoint, code, latency, summary, detail ->
                dao.insertLog(
                    BridgeLogEntity(
                        level = level,
                        endpoint = endpoint,
                        statusCode = code,
                        latencyMs = latency,
                        summary = summary,
                        detail = detail,
                    ),
                )
            },
        )

        dao.updateJob(
            BridgeJobEntity(
                id = jobId,
                mode = mode,
                avatarLabel = avatarLabel,
                audioLabel = audioLabel,
                serverUrl = config.normalizedBaseUrl(),
                status = if (outcome.success) "COMPLETED" else "FAILED",
                remoteJobId = outcome.remoteJobId,
                localVideoPath = outcome.localVideoPath,
                fps = params.fps,
                bboxShift = params.bboxShift,
                batchSize = params.batchSize,
                latencyMs = outcome.latencyMs,
                errorMessage = outcome.errorMessage,
            ),
        )
        return outcome
    }

    suspend fun logEvent(
        level: String,
        endpoint: String,
        summary: String,
        detail: String = "",
    ) {
        dao.insertLog(
            BridgeLogEntity(
                level = level,
                endpoint = endpoint,
                summary = summary,
                detail = detail,
            ),
        )
    }

    suspend fun deleteJob(job: BridgeJobEntity) {
        job.localVideoPath?.let { path ->
            runCatching { File(path).delete() }
        }
        dao.deleteJobById(job.id)
    }

    suspend fun clearLogs() = dao.clearLogs()

    fun createWebSocketSession(): WebSocketBridgeSession = client.openLiveSession()
}
