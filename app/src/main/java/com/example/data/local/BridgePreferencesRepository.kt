package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.audio.VoiceEngineMode
import com.example.audio.VoiceStylePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.bridgeDataStore: DataStore<Preferences> by preferencesDataStore(name = "musetalk_bridge_prefs")

data class BridgeConfig(
    val baseUrl: String = "http://10.0.2.2:8000",
    val healthPath: String = "/health",
    val avatarsPath: String = "/api/v1/avatars",
    val synthesizePath: String = "/api/v1/synthesize",
    val jobStatusPath: String = "/api/v1/jobs/{job_id}",
    val wsPath: String = "/ws/stream",
    val authToken: String = "",
    val defaultFps: Int = 25,
    val defaultBboxShift: Int = 0,
    val defaultBatchSize: Int = 8,
    val defaultExtraMargin: Int = 10,
    val defaultParsingMode: String = "jaw",
    val darkThemeEnabled: Boolean = true,
    val tiktokRelayUrl: String = "ws://10.0.2.2:8000/ws/{username}",
    val tiktokUsername: String = "",
    val hostPersonaPrompt: String = "Kamu adalah host TikTok Live yang ramah, energik, dan persuasif dalam bahasa Indonesia. Jawab pertanyaan penonton dengan singkat (1-2 kalimat alami untuk langsung diucapkan), sopan, sapa nama penanya, dan arahkan untuk cek keranjang kuning atau tanya detail produk.",
    val autoReplyEnabled: Boolean = true,
    val speakAloudEnabled: Boolean = true,
    val voiceEngineMode: String = VoiceEngineMode.GEMINI_NEURAL.name,
    val geminiVoiceId: String = "Leda",
    val voiceStylePreset: String = VoiceStylePreset.FRIENDLY_HOST.name,
    val localVoiceName: String = "",
    val localPitch: Float = 1.04f,
    val localSpeed: Float = 1.03f,
) {
    fun normalizedBaseUrl(): String = baseUrl.trim().trimEnd('/')

    fun buildHttpUrl(path: String): String {
        val cleanBase = normalizedBaseUrl()
        val cleanPath = if (path.startsWith("/")) path else "/$path"
        return "$cleanBase$cleanPath"
    }

    fun buildWebSocketUrl(): String {
        val cleanBase = normalizedBaseUrl()
        val wsBase = when {
            cleanBase.startsWith("https://", ignoreCase = true) -> "wss://" + cleanBase.removePrefix("https://").removePrefix("HTTPS://")
            cleanBase.startsWith("http://", ignoreCase = true) -> "ws://" + cleanBase.removePrefix("http://").removePrefix("HTTP://")
            cleanBase.startsWith("ws://", ignoreCase = true) || cleanBase.startsWith("wss://", ignoreCase = true) -> cleanBase
            else -> "ws://$cleanBase"
        }
        val cleanWsPath = if (wsPath.startsWith("/")) wsPath else "/$wsPath"
        return "$wsBase$cleanWsPath"
    }

    fun resolveTikTokRelayUrl(usernameOverride: String = tiktokUsername): String {
        val cleanUser = usernameOverride.trim().removePrefix("@")
        val template = tiktokRelayUrl.trim()
        return if (template.contains("{username}")) {
            template.replace("{username}", cleanUser)
        } else if (cleanUser.isNotBlank() && !template.endsWith(cleanUser)) {
            "${template.trimEnd('/')}/$cleanUser"
        } else {
            template
        }
    }
}

class BridgePreferencesRepository(private val context: Context) {

    private object Keys {
        val BASE_URL = stringPreferencesKey("base_url")
        val HEALTH_PATH = stringPreferencesKey("health_path")
        val AVATARS_PATH = stringPreferencesKey("avatars_path")
        val SYNTHESIZE_PATH = stringPreferencesKey("synthesize_path")
        val JOB_STATUS_PATH = stringPreferencesKey("job_status_path")
        val WS_PATH = stringPreferencesKey("ws_path")
        val AUTH_TOKEN = stringPreferencesKey("auth_token")
        val DEFAULT_FPS = intPreferencesKey("default_fps")
        val DEFAULT_BBOX_SHIFT = intPreferencesKey("default_bbox_shift")
        val DEFAULT_BATCH_SIZE = intPreferencesKey("default_batch_size")
        val DEFAULT_EXTRA_MARGIN = intPreferencesKey("default_extra_margin")
        val DEFAULT_PARSING_MODE = stringPreferencesKey("default_parsing_mode")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val TIKTOK_RELAY_URL = stringPreferencesKey("tiktok_relay_url")
        val TIKTOK_USERNAME = stringPreferencesKey("tiktok_username")
        val HOST_PERSONA_PROMPT = stringPreferencesKey("host_persona_prompt")
        val AUTO_REPLY_ENABLED = booleanPreferencesKey("auto_reply_enabled")
        val SPEAK_ALOUD_ENABLED = booleanPreferencesKey("speak_aloud_enabled")
        val VOICE_ENGINE_MODE = stringPreferencesKey("voice_engine_mode")
        val GEMINI_VOICE_ID = stringPreferencesKey("gemini_voice_id")
        val VOICE_STYLE_PRESET = stringPreferencesKey("voice_style_preset")
        val LOCAL_VOICE_NAME = stringPreferencesKey("local_voice_name")
        val LOCAL_PITCH = floatPreferencesKey("local_pitch")
        val LOCAL_SPEED = floatPreferencesKey("local_speed")
    }

    val configFlow: Flow<BridgeConfig> = context.bridgeDataStore.data.map { prefs ->
        BridgeConfig(
            baseUrl = prefs[Keys.BASE_URL] ?: "http://10.0.2.2:8000",
            healthPath = prefs[Keys.HEALTH_PATH] ?: "/health",
            avatarsPath = prefs[Keys.AVATARS_PATH] ?: "/api/v1/avatars",
            synthesizePath = prefs[Keys.SYNTHESIZE_PATH] ?: "/api/v1/synthesize",
            jobStatusPath = prefs[Keys.JOB_STATUS_PATH] ?: "/api/v1/jobs/{job_id}",
            wsPath = prefs[Keys.WS_PATH] ?: "/ws/stream",
            authToken = prefs[Keys.AUTH_TOKEN] ?: "",
            defaultFps = prefs[Keys.DEFAULT_FPS] ?: 25,
            defaultBboxShift = prefs[Keys.DEFAULT_BBOX_SHIFT] ?: 0,
            defaultBatchSize = prefs[Keys.DEFAULT_BATCH_SIZE] ?: 8,
            defaultExtraMargin = prefs[Keys.DEFAULT_EXTRA_MARGIN] ?: 10,
            defaultParsingMode = prefs[Keys.DEFAULT_PARSING_MODE] ?: "jaw",
            darkThemeEnabled = prefs[Keys.DARK_THEME] ?: true,
            tiktokRelayUrl = prefs[Keys.TIKTOK_RELAY_URL] ?: "ws://10.0.2.2:8000/ws/{username}",
            tiktokUsername = prefs[Keys.TIKTOK_USERNAME] ?: "",
            hostPersonaPrompt = prefs[Keys.HOST_PERSONA_PROMPT]
                ?: "Kamu adalah host TikTok Live yang ramah, energik, dan persuasif dalam bahasa Indonesia. Jawab pertanyaan penonton dengan singkat (1-2 kalimat alami untuk langsung diucapkan), sopan, sapa nama penanya, dan arahkan untuk cek keranjang kuning atau tanya detail produk.",
            autoReplyEnabled = prefs[Keys.AUTO_REPLY_ENABLED] ?: true,
            speakAloudEnabled = prefs[Keys.SPEAK_ALOUD_ENABLED] ?: true,
            voiceEngineMode = prefs[Keys.VOICE_ENGINE_MODE] ?: VoiceEngineMode.GEMINI_NEURAL.name,
            geminiVoiceId = prefs[Keys.GEMINI_VOICE_ID] ?: "Leda",
            voiceStylePreset = prefs[Keys.VOICE_STYLE_PRESET] ?: VoiceStylePreset.FRIENDLY_HOST.name,
            localVoiceName = prefs[Keys.LOCAL_VOICE_NAME] ?: "",
            localPitch = prefs[Keys.LOCAL_PITCH] ?: 1.04f,
            localSpeed = prefs[Keys.LOCAL_SPEED] ?: 1.03f,
        )
    }

    suspend fun saveConfig(config: BridgeConfig) {
        context.bridgeDataStore.edit { prefs ->
            prefs[Keys.BASE_URL] = config.baseUrl.trim()
            prefs[Keys.HEALTH_PATH] = config.healthPath.trim()
            prefs[Keys.AVATARS_PATH] = config.avatarsPath.trim()
            prefs[Keys.SYNTHESIZE_PATH] = config.synthesizePath.trim()
            prefs[Keys.JOB_STATUS_PATH] = config.jobStatusPath.trim()
            prefs[Keys.WS_PATH] = config.wsPath.trim()
            prefs[Keys.AUTH_TOKEN] = config.authToken.trim()
            prefs[Keys.DEFAULT_FPS] = config.defaultFps
            prefs[Keys.DEFAULT_BBOX_SHIFT] = config.defaultBboxShift
            prefs[Keys.DEFAULT_BATCH_SIZE] = config.defaultBatchSize
            prefs[Keys.DEFAULT_EXTRA_MARGIN] = config.defaultExtraMargin
            prefs[Keys.DEFAULT_PARSING_MODE] = config.defaultParsingMode
            prefs[Keys.DARK_THEME] = config.darkThemeEnabled
            prefs[Keys.TIKTOK_RELAY_URL] = config.tiktokRelayUrl.trim()
            prefs[Keys.TIKTOK_USERNAME] = config.tiktokUsername.trim()
            prefs[Keys.HOST_PERSONA_PROMPT] = config.hostPersonaPrompt.trim()
            prefs[Keys.AUTO_REPLY_ENABLED] = config.autoReplyEnabled
            prefs[Keys.SPEAK_ALOUD_ENABLED] = config.speakAloudEnabled
            prefs[Keys.VOICE_ENGINE_MODE] = config.voiceEngineMode
            prefs[Keys.GEMINI_VOICE_ID] = config.geminiVoiceId
            prefs[Keys.VOICE_STYLE_PRESET] = config.voiceStylePreset
            prefs[Keys.LOCAL_VOICE_NAME] = config.localVoiceName
            prefs[Keys.LOCAL_PITCH] = config.localPitch
            prefs[Keys.LOCAL_SPEED] = config.localSpeed
        }
    }

    suspend fun updateInferenceDefaults(
        fps: Int,
        bboxShift: Int,
        batchSize: Int,
        extraMargin: Int,
        parsingMode: String,
    ) {
        context.bridgeDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_FPS] = fps
            prefs[Keys.DEFAULT_BBOX_SHIFT] = bboxShift
            prefs[Keys.DEFAULT_BATCH_SIZE] = batchSize
            prefs[Keys.DEFAULT_EXTRA_MARGIN] = extraMargin
            prefs[Keys.DEFAULT_PARSING_MODE] = parsingMode
        }
    }

    suspend fun updateTikTokHostSettings(
        relayUrl: String,
        username: String,
        personaPrompt: String,
        autoReply: Boolean,
        speakAloud: Boolean,
    ) {
        context.bridgeDataStore.edit { prefs ->
            prefs[Keys.TIKTOK_RELAY_URL] = relayUrl.trim()
            prefs[Keys.TIKTOK_USERNAME] = username.trim()
            prefs[Keys.HOST_PERSONA_PROMPT] = personaPrompt.trim()
            prefs[Keys.AUTO_REPLY_ENABLED] = autoReply
            prefs[Keys.SPEAK_ALOUD_ENABLED] = speakAloud
        }
    }

    suspend fun updateVoiceSettings(
        engineMode: String,
        geminiVoiceId: String,
        stylePreset: String,
        localVoiceName: String,
        localPitch: Float,
        localSpeed: Float,
    ) {
        context.bridgeDataStore.edit { prefs ->
            prefs[Keys.VOICE_ENGINE_MODE] = engineMode
            prefs[Keys.GEMINI_VOICE_ID] = geminiVoiceId
            prefs[Keys.VOICE_STYLE_PRESET] = stylePreset
            prefs[Keys.LOCAL_VOICE_NAME] = localVoiceName
            prefs[Keys.LOCAL_PITCH] = localPitch
            prefs[Keys.LOCAL_SPEED] = localSpeed
        }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.bridgeDataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = enabled
        }
    }
}
