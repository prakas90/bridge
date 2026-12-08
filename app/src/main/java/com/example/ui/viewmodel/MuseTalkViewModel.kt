package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.LiveHostAiResponder
import com.example.audio.AudioCaptureManager
import com.example.audio.LiveSpeechSpeaker
import com.example.audio.LocalVoiceOption
import com.example.audio.SpeechSettings
import com.example.audio.SpokenWordPulse
import com.example.audio.VoiceCatalog
import com.example.audio.VoiceEngineMode
import com.example.audio.VoiceStylePreset
import com.example.data.local.BridgeConfig
import com.example.data.local.BridgeJobEntity
import com.example.data.local.BridgeLogEntity
import com.example.data.local.BridgePreferencesRepository
import com.example.data.local.MuseTalkDatabase
import com.example.data.network.HealthStatus
import com.example.data.network.InferenceParams
import com.example.data.network.LiveStreamTelemetry
import com.example.data.network.MuseTalkBridgeClient
import com.example.data.network.RemoteAvatar
import com.example.data.network.TikTokEventType
import com.example.data.network.TikTokLiveBridgeClient
import com.example.data.network.TikTokLiveEvent
import com.example.data.network.TikTokRelayStatus
import com.example.data.network.WsConnectionState
import com.example.data.repository.BridgeRepository
import com.example.ui.components.AvatarBehavior
import com.example.ui.components.AvatarGesturePulse
import com.example.ui.components.VirtualAvatarStyle
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StudioMode {
    BATCH_RENDER,
    LIVE_WEBSOCKET,
}

enum class AudioInputMode {
    MICROPHONE,
    AUDIO_FILE,
    BRIDGE_TTS,
}

enum class ReplyStatus {
    PENDING,
    GENERATING,
    REPLIED,
    FAILED,
}

data class TikTokCommentItem(
    val event: TikTokLiveEvent,
    val replyStatus: ReplyStatus = ReplyStatus.PENDING,
    val aiReply: String? = null,
    val errorMessage: String? = null,
)

data class LiveHostUiState(
    val comments: List<TikTokCommentItem> = emptyList(),
    val isCleanStageMode: Boolean = false,
    val lastAiError: String? = null,
    val totalRepliesSpoken: Int = 0,
    val useAnimatedAvatar: Boolean = true,
    val selectedAvatarStyle: VirtualAvatarStyle = VirtualAvatarStyle.NOVA,
    val selectedBehavior: AvatarBehavior = AvatarBehavior.AUTO,
    val gesturePulse: AvatarGesturePulse = AvatarGesturePulse(),
)

data class StudioUiState(
    val studioMode: StudioMode = StudioMode.BATCH_RENDER,
    val avatarUri: Uri? = null,
    val avatarLabel: String = "Default Studio Avatar",
    val selectedRemoteAvatar: RemoteAvatar? = null,
    val audioInputMode: AudioInputMode = AudioInputMode.MICROPHONE,
    val recordedAudioFile: File? = null,
    val selectedAudioUri: Uri? = null,
    val audioLabel: String = "No audio captured",
    val ttsText: String = "",
    val wsTtsPrompt: String = "",
    val params: InferenceParams = InferenceParams(),
    val isSynthesizing: Boolean = false,
    val statusBannerMessage: String? = null,
    val lastError: String? = null,
    val completedJobToPlay: BridgeJobEntity? = null,
)

class MuseTalkViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext: Context = application.applicationContext
    private val repository: BridgeRepository
    private val audioManager = AudioCaptureManager(appContext)
    private val speechSpeaker = LiveSpeechSpeaker(appContext)
    private val aiResponder = LiveHostAiResponder()
    private val tiktokClient = TikTokLiveBridgeClient()
    private val wsSession by lazy { repository.createWebSocketSession() }

    init {
        val db = MuseTalkDatabase.getInstance(appContext)
        val prefs = BridgePreferencesRepository(appContext)
        val client = MuseTalkBridgeClient(appContext)
        repository = BridgeRepository(db.bridgeDao(), prefs, client)
    }

    val config: StateFlow<BridgeConfig> = repository.configFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BridgeConfig(),
    )

    val jobs: StateFlow<List<BridgeJobEntity>> = repository.jobsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val logs: StateFlow<List<BridgeLogEntity>> = repository.logsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    private val _healthStatus = MutableStateFlow<HealthStatus?>(null)
    val healthStatus: StateFlow<HealthStatus?> = _healthStatus.asStateFlow()

    private val _isCheckingHealth = MutableStateFlow(false)
    val isCheckingHealth: StateFlow<Boolean> = _isCheckingHealth.asStateFlow()

    private val _remoteAvatars = MutableStateFlow<List<RemoteAvatar>>(emptyList())
    val remoteAvatars: StateFlow<List<RemoteAvatar>> = _remoteAvatars.asStateFlow()

    private val _isLoadingAvatars = MutableStateFlow(false)
    val isLoadingAvatars: StateFlow<Boolean> = _isLoadingAvatars.asStateFlow()

    private val _studioState = MutableStateFlow(StudioUiState())
    val studioState: StateFlow<StudioUiState> = _studioState.asStateFlow()

    private val _liveHostState = MutableStateFlow(LiveHostUiState())
    val liveHostState: StateFlow<LiveHostUiState> = _liveHostState.asStateFlow()

    val tiktokRelayStatus: StateFlow<TikTokRelayStatus> = tiktokClient.status
    val isTtsReady: StateFlow<Boolean> = speechSpeaker.isReady
    val isHostSpeaking: StateFlow<Boolean> = speechSpeaker.isSpeaking
    val isSynthesizingVoice: StateFlow<Boolean> = speechSpeaker.isSynthesizingVoice
    val activeSpokenText: StateFlow<String> = speechSpeaker.activeUtteranceText
    val spokenWordPulse: StateFlow<SpokenWordPulse> = speechSpeaker.wordPulse
    val availableLocalVoices: StateFlow<List<LocalVoiceOption>> = speechSpeaker.availableLocalVoices
    val voiceEngineStatus: StateFlow<String?> = speechSpeaker.voiceEngineStatus

    val isRecordingWav: StateFlow<Boolean> = audioManager.isRecording
    val isStreamingMic: StateFlow<Boolean> = audioManager.isStreaming
    val micRmsLevel: StateFlow<Float> = audioManager.rmsLevel
    val recordingDurationMs: StateFlow<Long> = audioManager.recordingDurationMs
    val isPlayingAudioPreview: StateFlow<Boolean> = audioManager.isPlayingPreview

    val wsTelemetry: StateFlow<LiveStreamTelemetry> by lazy { wsSession.telemetry }
    val latestLiveBitmap: StateFlow<Bitmap?> by lazy { wsSession.latestFrame }

    private val conversationHistory = mutableListOf<String>()

    init {
        viewModelScope.launch {
            val initial = repository.configFlow.first()
            _studioState.update {
                it.copy(
                    params = InferenceParams(
                        fps = initial.defaultFps,
                        bboxShift = initial.defaultBboxShift,
                        batchSize = initial.defaultBatchSize,
                        extraMargin = initial.defaultExtraMargin,
                        parsingMode = initial.defaultParsingMode,
                    ),
                )
            }
        }

        viewModelScope.launch {
            tiktokClient.events.collect { incoming ->
                handleIncomingTikTokEvent(incoming)
            }
        }
    }

    private fun handleIncomingTikTokEvent(event: TikTokLiveEvent) {
        val newItem = TikTokCommentItem(event = event, replyStatus = ReplyStatus.PENDING)
        _liveHostState.update { state ->
            state.copy(comments = (listOf(newItem) + state.comments).take(80))
        }
        when (event.type) {
            TikTokEventType.GIFT -> triggerAvatarGesture(AvatarBehavior.GIFT_EXCITED)
            TikTokEventType.FOLLOW -> triggerAvatarGesture(AvatarBehavior.WAVE_HI)
            TikTokEventType.COMMENT -> triggerAvatarGesture(AvatarBehavior.READ_COMMENTS)
            TikTokEventType.LIKE -> Unit
        }
        if (config.value.autoReplyEnabled && event.type != TikTokEventType.LIKE) {
            replyToComment(event.id)
        }
    }

    fun submitViewerCommentForHost(nickname: String, commentText: String) {
        val cleanText = commentText.trim()
        if (cleanText.isEmpty()) return
        val cleanNick = nickname.trim().ifBlank { "penonton_live" }
        val event = TikTokLiveEvent(
            id = "manual_${System.currentTimeMillis()}",
            type = TikTokEventType.COMMENT,
            nickname = cleanNick,
            username = cleanNick.lowercase().replace(" ", "_"),
            content = cleanText,
        )
        handleIncomingTikTokEvent(event)
    }

    fun replyToComment(eventId: String) {
        val item = _liveHostState.value.comments.firstOrNull { it.event.id == eventId } ?: return
        if (item.replyStatus == ReplyStatus.GENERATING) return

        updateCommentItem(eventId) {
            it.copy(replyStatus = ReplyStatus.GENERATING, errorMessage = null)
        }

        viewModelScope.launch {
            try {
                val activeConfig = config.value
                val result = aiResponder.generateLiveReply(
                    event = item.event,
                    personaPrompt = activeConfig.hostPersonaPrompt,
                    recentHistory = conversationHistory.toList(),
                )
                result.onSuccess { reply ->
                    conversationHistory.add("${item.event.nickname}: ${item.event.content}")
                    conversationHistory.add("Host: $reply")
                    if (conversationHistory.size > 12) {
                        conversationHistory.removeAt(0)
                        conversationHistory.removeAt(0)
                    }

                    updateCommentItem(eventId) {
                        it.copy(replyStatus = ReplyStatus.REPLIED, aiReply = reply, errorMessage = null)
                    }
                    _liveHostState.update {
                        it.copy(
                            lastAiError = null,
                            totalRepliesSpoken = it.totalRepliesSpoken + 1,
                        )
                    }
                    if (item.event.type == TikTokEventType.COMMENT) {
                        triggerAvatarGesture(AvatarBehavior.NOD_AGREE)
                    }

                    if (activeConfig.speakAloudEnabled) {
                        val settings = buildSpeechSettings(activeConfig)
                        val autoStyle = if (settings.stylePreset == VoiceStylePreset.AUTO_BY_EXPRESSION) {
                            when (item.event.type) {
                                TikTokEventType.GIFT -> "very excited, thrilled, grateful cheerful host"
                                TikTokEventType.FOLLOW -> "bubbly, warm, welcoming cheerful host"
                                else -> "warm, natural, friendly Indonesian conversational host"
                            }
                        } else null
                        speechSpeaker.enqueueSpeak(
                            text = reply,
                            settings = settings,
                            styleOverride = autoStyle,
                        )
                    }
                    if (wsTelemetry.value.state == WsConnectionState.CONNECTED) {
                        wsSession.sendTtsPrompt(reply)
                    }
                }.onFailure { err ->
                    val errMsg = err.localizedMessage ?: "Gagal menghasilkan balasan AI."
                    updateCommentItem(eventId) {
                        it.copy(replyStatus = ReplyStatus.FAILED, errorMessage = errMsg)
                    }
                    _liveHostState.update { it.copy(lastAiError = errMsg) }
                    repository.logEvent("ERROR", "Firebase AI Logic", "Live host AI reply error", errMsg)
                }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun speakTextNow(text: String) {
        if (text.isBlank()) return
        speechSpeaker.enqueueSpeak(
            text = text,
            settings = buildSpeechSettings(config.value),
            flushQueue = true,
        )
        if (wsTelemetry.value.state == WsConnectionState.CONNECTED) {
            wsSession.sendTtsPrompt(text)
        }
    }

    fun previewVoiceSample(voiceIdOverride: String? = null) {
        val current = config.value
        val resolvedVoiceId = voiceIdOverride ?: current.geminiVoiceId
        val option = VoiceCatalog.findGeminiVoice(resolvedVoiceId)
        val settings = buildSpeechSettings(current.copy(geminiVoiceId = resolvedVoiceId))
        speechSpeaker.enqueueSpeak(
            text = option.sampleLine,
            settings = settings,
            flushQueue = true,
        )
    }

    fun saveVoiceSettings(
        engineMode: VoiceEngineMode,
        geminiVoiceId: String,
        stylePreset: VoiceStylePreset,
        localVoiceName: String,
        localPitch: Float,
        localSpeed: Float,
    ) {
        viewModelScope.launch {
            repository.updateVoiceSettings(
                engineMode = engineMode.name,
                geminiVoiceId = geminiVoiceId,
                stylePreset = stylePreset.name,
                localVoiceName = localVoiceName,
                localPitch = localPitch,
                localSpeed = localSpeed,
            )
        }
    }

    private fun buildSpeechSettings(cfg: BridgeConfig): SpeechSettings {
        val engine = runCatching { VoiceEngineMode.valueOf(cfg.voiceEngineMode) }
            .getOrDefault(VoiceEngineMode.GEMINI_NEURAL)
        val style = runCatching { VoiceStylePreset.valueOf(cfg.voiceStylePreset) }
            .getOrDefault(VoiceStylePreset.FRIENDLY_HOST)
        return SpeechSettings(
            engineMode = engine,
            geminiVoiceId = cfg.geminiVoiceId.ifBlank { "Leda" },
            stylePreset = style,
            localVoiceName = cfg.localVoiceName,
            localPitch = cfg.localPitch,
            localSpeed = cfg.localSpeed,
        )
    }

    fun stopHostSpeech() {
        speechSpeaker.stopSpeaking()
    }

    fun toggleTikTokRelayConnection(relayUrlInput: String, usernameInput: String) {
        val state = tiktokRelayStatus.value.state
        if (state == WsConnectionState.CONNECTED || state == WsConnectionState.CONNECTING) {
            tiktokClient.disconnect()
            return
        }

        viewModelScope.launch {
            val current = config.value
            repository.updateTikTokHostSettings(
                relayUrl = relayUrlInput,
                username = usernameInput,
                personaPrompt = current.hostPersonaPrompt,
                autoReply = current.autoReplyEnabled,
                speakAloud = current.speakAloudEnabled,
            )
            val resolvedUrl = current.copy(
                tiktokRelayUrl = relayUrlInput,
                tiktokUsername = usernameInput,
            ).resolveTikTokRelayUrl(usernameInput)

            tiktokClient.connect(
                relayWsUrl = resolvedUrl,
                bearerToken = current.authToken,
            ) { level, endpoint, summary, detail ->
                viewModelScope.launch {
                    repository.logEvent(level, endpoint, summary, detail)
                }
            }
        }
    }

    fun saveTikTokHostSettings(
        relayUrl: String,
        username: String,
        personaPrompt: String,
        autoReply: Boolean,
        speakAloud: Boolean,
    ) {
        viewModelScope.launch {
            repository.updateTikTokHostSettings(
                relayUrl = relayUrl,
                username = username,
                personaPrompt = personaPrompt,
                autoReply = autoReply,
                speakAloud = speakAloud,
            )
        }
    }

    fun setCleanStageMode(enabled: Boolean) {
        _liveHostState.update { it.copy(isCleanStageMode = enabled) }
    }

    fun setUseAnimatedAvatar(enabled: Boolean) {
        _liveHostState.update { it.copy(useAnimatedAvatar = enabled) }
    }

    fun setVirtualAvatarStyle(style: VirtualAvatarStyle) {
        _liveHostState.update { it.copy(selectedAvatarStyle = style, useAnimatedAvatar = true) }
    }

    fun cycleNextVirtualAvatar() {
        val entries = VirtualAvatarStyle.entries
        _liveHostState.update { state ->
            val nextIdx = (entries.indexOf(state.selectedAvatarStyle) + 1) % entries.size
            state.copy(selectedAvatarStyle = entries[nextIdx], useAnimatedAvatar = true)
        }
    }

    fun setVirtualAvatarBehavior(behavior: AvatarBehavior) {
        _liveHostState.update { state ->
            state.copy(
                selectedBehavior = behavior,
                useAnimatedAvatar = true,
                gesturePulse = AvatarGesturePulse(
                    behavior = behavior,
                    sequence = state.gesturePulse.sequence + 1L,
                ),
            )
        }
    }

    fun triggerAvatarGesture(behavior: AvatarBehavior) {
        _liveHostState.update { state ->
            state.copy(
                gesturePulse = AvatarGesturePulse(
                    behavior = behavior,
                    sequence = state.gesturePulse.sequence + 1L,
                ),
            )
        }
    }

    fun cycleNextGestureDemo() {
        val demos = listOf(
            AvatarBehavior.READ_COMMENTS,
            AvatarBehavior.YAWN,
            AvatarBehavior.NOD_AGREE,
            AvatarBehavior.WAVE_HI,
            AvatarBehavior.THINKING,
            AvatarBehavior.GIFT_EXCITED,
        )
        val current = _liveHostState.value.gesturePulse.behavior
        val next = demos[(demos.indexOf(current) + 1) % demos.size]
        setVirtualAvatarBehavior(AvatarBehavior.AUTO)
        triggerAvatarGesture(next)
    }

    fun clearLiveComments() {
        _liveHostState.update { it.copy(comments = emptyList(), lastAiError = null) }
    }

    private fun updateCommentItem(eventId: String, transform: (TikTokCommentItem) -> TikTokCommentItem) {
        _liveHostState.update { state ->
            state.copy(
                comments = state.comments.map { item ->
                    if (item.event.id == eventId) transform(item) else item
                },
            )
        }
    }

    fun setStudioMode(mode: StudioMode) {
        if (mode != StudioMode.LIVE_WEBSOCKET && audioManager.isStreaming.value) {
            audioManager.stopCapture()
        }
        _studioState.update { it.copy(studioMode = mode, lastError = null) }
    }

    fun setAudioInputMode(mode: AudioInputMode) {
        _studioState.update { it.copy(audioInputMode = mode, lastError = null) }
    }

    fun onAvatarPicked(uri: Uri) {
        val label = queryDisplayName(uri) ?: "Selected Media"
        _studioState.update {
            it.copy(
                avatarUri = uri,
                selectedRemoteAvatar = null,
                avatarLabel = label,
                lastError = null,
            )
        }
    }

    fun selectRemoteAvatar(avatar: RemoteAvatar) {
        _studioState.update {
            it.copy(
                selectedRemoteAvatar = avatar,
                avatarUri = null,
                avatarLabel = avatar.name,
                params = avatar.defaultFps?.let { fps -> it.params.copy(fps = fps) } ?: it.params,
                lastError = null,
            )
        }
    }

    fun onAudioFilePicked(uri: Uri) {
        val label = queryDisplayName(uri) ?: "Audio File"
        _studioState.update {
            it.copy(
                audioInputMode = AudioInputMode.AUDIO_FILE,
                selectedAudioUri = uri,
                recordedAudioFile = null,
                audioLabel = label,
                lastError = null,
            )
        }
    }

    fun updateTtsText(text: String) {
        _studioState.update { it.copy(ttsText = text, lastError = null) }
    }

    fun updateWsTtsPrompt(text: String) {
        _studioState.update { it.copy(wsTtsPrompt = text) }
    }

    fun updateInferenceParams(transform: (InferenceParams) -> InferenceParams) {
        _studioState.update { state ->
            val updated = transform(state.params)
            viewModelScope.launch { repository.updateInferenceDefaults(updated) }
            state.copy(params = updated)
        }
    }

    fun startOrStopWavRecording() {
        if (audioManager.isRecording.value) {
            audioManager.stopCapture()
            return
        }
        audioManager.startRecordingWav(
            scope = viewModelScope,
            onCompleted = { file ->
                _studioState.update {
                    it.copy(
                        audioInputMode = AudioInputMode.MICROPHONE,
                        recordedAudioFile = file,
                        selectedAudioUri = null,
                        audioLabel = "${file.name} (${file.length() / 1024} KB)",
                        lastError = null,
                    )
                }
            },
            onError = { err ->
                _studioState.update { it.copy(lastError = err) }
            },
        )
    }

    fun togglePreviewRecordedAudio() {
        val file = _studioState.value.recordedAudioFile ?: return
        audioManager.togglePlayWav(file)
    }

    fun checkBridgeHealth(overrideConfig: BridgeConfig? = null) {
        if (_isCheckingHealth.value) return
        viewModelScope.launch {
            _isCheckingHealth.value = true
            val activeConfig = overrideConfig ?: config.value
            val result = repository.checkHealth(activeConfig)
            _healthStatus.value = result
            _isCheckingHealth.value = false
        }
    }

    fun refreshRemoteAvatars(overrideConfig: BridgeConfig? = null) {
        if (_isLoadingAvatars.value) return
        viewModelScope.launch {
            _isLoadingAvatars.value = true
            val activeConfig = overrideConfig ?: config.value
            repository.fetchAvatars(activeConfig)
                .onSuccess { avatars ->
                    _remoteAvatars.value = avatars
                    if (avatars.isNotEmpty() && _studioState.value.avatarUri == null && _studioState.value.selectedRemoteAvatar == null) {
                        selectRemoteAvatar(avatars.first())
                    }
                }
                .onFailure { err ->
                    _studioState.update {
                        it.copy(lastError = "Avatar sync failed: ${err.localizedMessage ?: "Check server connection"}")
                    }
                }
            _isLoadingAvatars.value = false
        }
    }

    fun submitBatchSynthesis() {
        val current = _studioState.value
        if (current.isSynthesizing) return

        val audioFile = if (current.audioInputMode == AudioInputMode.MICROPHONE) current.recordedAudioFile else null
        val audioUri = if (current.audioInputMode == AudioInputMode.AUDIO_FILE) current.selectedAudioUri else null
        val tts = if (current.audioInputMode == AudioInputMode.BRIDGE_TTS) current.ttsText.trim() else null

        if (current.avatarUri == null && current.selectedRemoteAvatar == null) {
            _studioState.update {
                it.copy(lastError = "Select a portrait/video avatar or sync a server avatar before synthesizing.")
            }
            return
        }

        if (audioFile == null && audioUri == null && tts.isNullOrBlank()) {
            _studioState.update {
                it.copy(lastError = "Provide driving audio (record microphone, pick an audio file, or enter TTS text).")
            }
            return
        }

        val resolvedAudioLabel = when {
            audioFile != null -> audioFile.name
            audioUri != null -> current.audioLabel
            else -> "TTS: ${tts?.take(28).orEmpty()}"
        }

        viewModelScope.launch {
            _studioState.update {
                it.copy(
                    isSynthesizing = true,
                    lastError = null,
                    statusBannerMessage = "Uploading assets to MuseTalk Bridge...",
                )
            }

            val outcome = repository.runSynthesisJob(
                config = config.value,
                avatarUri = current.avatarUri,
                remoteAvatarId = current.selectedRemoteAvatar?.id,
                avatarLabel = current.avatarLabel,
                audioFile = audioFile,
                audioUri = audioUri,
                ttsText = tts,
                audioLabel = resolvedAudioLabel,
                params = current.params,
            )

            _studioState.update {
                if (outcome.success) {
                    it.copy(
                        isSynthesizing = false,
                        lastError = null,
                        statusBannerMessage = "Render complete in ${outcome.latencyMs} ms — ready in Renders.",
                    )
                } else {
                    it.copy(
                        isSynthesizing = false,
                        statusBannerMessage = null,
                        lastError = outcome.errorMessage ?: "Synthesis failed",
                    )
                }
            }
        }
    }

    fun toggleWebSocketConnection() {
        val state = wsTelemetry.value.state
        if (state == WsConnectionState.CONNECTED || state == WsConnectionState.CONNECTING) {
            audioManager.stopCapture()
            wsSession.disconnect()
            return
        }

        val avatarId = _studioState.value.selectedRemoteAvatar?.id
            ?: _studioState.value.avatarLabel
        wsSession.connect(
            config = config.value,
            avatarId = avatarId,
            params = _studioState.value.params,
        ) { level, endpoint, summary, detail ->
            viewModelScope.launch {
                repository.logEvent(level, endpoint, summary, detail)
            }
        }
    }

    fun toggleLiveMicStream() {
        if (audioManager.isStreaming.value) {
            audioManager.stopCapture()
            return
        }
        if (wsTelemetry.value.state != WsConnectionState.CONNECTED) {
            _studioState.update { it.copy(lastError = "Connect the WebSocket bridge before streaming microphone audio.") }
            return
        }
        audioManager.startStreamingPcm(
            scope = viewModelScope,
            onPcmChunk = { bytes -> wsSession.sendPcmChunk(bytes) },
            onError = { err -> _studioState.update { it.copy(lastError = err) } },
        )
    }

    fun sendWsTtsPrompt() {
        val text = _studioState.value.wsTtsPrompt.trim()
        if (text.isEmpty()) return
        if (wsTelemetry.value.state != WsConnectionState.CONNECTED) {
            _studioState.update { it.copy(lastError = "Connect the WebSocket bridge first.") }
            return
        }
        if (wsSession.sendTtsPrompt(text)) {
            _studioState.update { it.copy(wsTtsPrompt = "") }
            viewModelScope.launch {
                repository.logEvent("WS", config.value.buildWebSocketUrl(), "Sent WS TTS prompt", text)
            }
        }
    }

    fun saveBridgeConfig(updated: BridgeConfig) {
        viewModelScope.launch {
            repository.saveConfig(updated)
            checkBridgeHealth(updated)
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { repository.setDarkTheme(enabled) }
    }

    fun openJobPlayer(job: BridgeJobEntity) {
        _studioState.update { it.copy(completedJobToPlay = job) }
    }

    fun closeJobPlayer() {
        _studioState.update { it.copy(completedJobToPlay = null) }
    }

    fun deleteJob(job: BridgeJobEntity) {
        viewModelScope.launch {
            if (_studioState.value.completedJobToPlay?.id == job.id) {
                closeJobPlayer()
            }
            repository.deleteJob(job)
        }
    }

    fun clearLogs() {
        viewModelScope.launch { repository.clearLogs() }
    }

    fun dismissBanner() {
        _studioState.update { it.copy(statusBannerMessage = null, lastError = null) }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }

    override fun onCleared() {
        super.onCleared()
        audioManager.release()
        speechSpeaker.release()
        tiktokClient.disconnect()
        wsSession.disconnect()
    }
}
