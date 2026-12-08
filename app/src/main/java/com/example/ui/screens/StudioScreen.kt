package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.BridgeConfig
import com.example.data.network.HealthStatus
import com.example.data.network.LiveStreamTelemetry
import com.example.data.network.RemoteAvatar
import com.example.data.network.WsConnectionState
import com.example.ui.components.BridgeStatusBar
import com.example.ui.components.InferenceParamsPanel
import com.example.ui.components.WaveformMeter
import com.example.ui.theme.CoralRecord
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.StudioObsidian
import com.example.ui.viewmodel.AudioInputMode
import com.example.ui.viewmodel.MuseTalkViewModel
import com.example.ui.viewmodel.StudioMode
import com.example.ui.viewmodel.StudioUiState
import java.util.Locale

@Composable
fun StudioScreen(
    viewModel: MuseTalkViewModel,
    config: BridgeConfig,
    studioState: StudioUiState,
    healthStatus: HealthStatus?,
    isCheckingHealth: Boolean,
    remoteAvatars: List<RemoteAvatar>,
    isLoadingAvatars: Boolean,
    isRecordingWav: Boolean,
    isStreamingMic: Boolean,
    micRmsLevel: Float,
    recordingDurationMs: Long,
    isPlayingAudioPreview: Boolean,
    wsTelemetry: LiveStreamTelemetry,
    latestLiveBitmap: Bitmap?,
    onOpenBridgeConfig: () -> Unit,
    onOpenRenders: () -> Unit,
    onOpenGuide: () -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    var micPermissionDenied by remember { mutableStateOf(false) }
    var pendingMicAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            micPermissionDenied = false
            pendingMicAction?.invoke()
        } else {
            micPermissionDenied = true
        }
        pendingMicAction = null
    }

    fun runWithMicPermission(action: () -> Unit) {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            micPermissionDenied = false
            action()
        } else {
            pendingMicAction = action
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        uri?.let { viewModel.onAvatarPicked(it) }
    }

    val audioDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let { viewModel.onAudioFilePicked(it) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Hero Studio Header
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(138.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_studio_banner),
                        contentDescription = stringResource(id = R.string.cd_studio_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        StudioObsidian.copy(alpha = 0.94f),
                                        StudioObsidian.copy(alpha = 0.72f),
                                        StudioObsidian.copy(alpha = 0.28f),
                                    ),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = CyanPulse.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.45f)),
                            ) {
                                Text(
                                    text = "MUSETALK BRIDGE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanPulse,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Surface(
                                onClick = onOpenGuide,
                                shape = RoundedCornerShape(50),
                                color = StudioObsidian.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                modifier = Modifier.testTag("studio_guide_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                        contentDescription = null,
                                        tint = CyanPulse,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "Panduan",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                        Column {
                            Text(
                                text = "Real-Time Lip-Sync Studio",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                            )
                            Text(
                                text = "Batch multipart synthesis & live WebSocket PCM streaming",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1),
                            )
                        }
                    }
                }
            }

            BridgeStatusBar(
                serverUrl = config.normalizedBaseUrl(),
                healthStatus = healthStatus,
                isChecking = isCheckingHealth,
                onPing = { viewModel.checkBridgeHealth() },
                onOpenSettings = onOpenBridgeConfig,
            )

            // Mode Switcher
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio_mode_switcher"),
            ) {
                SegmentedButton(
                    selected = studioState.studioMode == StudioMode.BATCH_RENDER,
                    onClick = { viewModel.setStudioMode(StudioMode.BATCH_RENDER) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    modifier = Modifier.testTag("mode_batch_button"),
                ) {
                    Text("Batch Render")
                }
                SegmentedButton(
                    selected = studioState.studioMode == StudioMode.LIVE_WEBSOCKET,
                    onClick = { viewModel.setStudioMode(StudioMode.LIVE_WEBSOCKET) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.WifiTethering,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    modifier = Modifier.testTag("mode_live_ws_button"),
                ) {
                    Text("Live Stream")
                }
            }

            if (micPermissionDenied) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MicOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(id = R.string.mic_permission_rationale),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            AnimatedVisibility(visible = studioState.lastError != null || studioState.statusBannerMessage != null) {
                val isError = studioState.lastError != null
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isError) Icons.Filled.ErrorOutline else Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = studioState.lastError ?: studioState.statusBannerMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        if (!isError) {
                            TextButton(onClick = onOpenRenders) {
                                Text("View")
                            }
                        } else {
                            TextButton(onClick = { viewModel.dismissBanner() }) {
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }

            // Avatar Source Section (shared across Batch & Live WS)
            AvatarSourceCard(
                studioState = studioState,
                remoteAvatars = remoteAvatars,
                isLoadingAvatars = isLoadingAvatars,
                onPickMedia = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                    )
                },
                onSyncRemoteAvatars = { viewModel.refreshRemoteAvatars() },
                onSelectRemoteAvatar = { viewModel.selectRemoteAvatar(it) },
            )

            if (studioState.studioMode == StudioMode.BATCH_RENDER) {
                BatchDrivingAudioCard(
                    studioState = studioState,
                    isRecordingWav = isRecordingWav,
                    micRmsLevel = micRmsLevel,
                    recordingDurationMs = recordingDurationMs,
                    isPlayingAudioPreview = isPlayingAudioPreview,
                    onSelectMode = { viewModel.setAudioInputMode(it) },
                    onToggleRecord = { runWithMicPermission { viewModel.startOrStopWavRecording() } },
                    onTogglePlayPreview = { viewModel.togglePreviewRecordedAudio() },
                    onPickAudioFile = { audioDocumentLauncher.launch(arrayOf("audio/*")) },
                    onTtsChanged = { viewModel.updateTtsText(it) },
                )

                InferenceParamsPanel(
                    params = studioState.params,
                    onUpdate = { viewModel.updateInferenceParams(it) },
                )

                Button(
                    onClick = { viewModel.submitBatchSynthesis() },
                    enabled = !studioState.isSynthesizing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("synthesize_button"),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    if (studioState.isSynthesizing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text("Bridging to MuseTalk Server...")
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Synthesize Lip-Sync Video",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            } else {
                LiveWebSocketPanel(
                    wsTelemetry = wsTelemetry,
                    latestLiveBitmap = latestLiveBitmap,
                    isStreamingMic = isStreamingMic,
                    micRmsLevel = micRmsLevel,
                    wsTtsPrompt = studioState.wsTtsPrompt,
                    onToggleConnect = { viewModel.toggleWebSocketConnection() },
                    onToggleMicStream = { runWithMicPermission { viewModel.toggleLiveMicStream() } },
                    onWsTtsChanged = { viewModel.updateWsTtsPrompt(it) },
                    onSendWsTts = { viewModel.sendWsTtsPrompt() },
                    params = studioState.params,
                    onUpdateParams = { viewModel.updateInferenceParams(it) },
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AvatarSourceCard(
    studioState: StudioUiState,
    remoteAvatars: List<RemoteAvatar>,
    isLoadingAvatars: Boolean,
    onPickMedia: () -> Unit,
    onSyncRemoteAvatars: () -> Unit,
    onSelectRemoteAvatar: (RemoteAvatar) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.FaceRetouchingNatural,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("1. Target Avatar", style = MaterialTheme.typography.titleMedium)
                }
                TextButton(
                    onClick = onSyncRemoteAvatars,
                    enabled = !isLoadingAvatars,
                    modifier = Modifier.testTag("sync_avatars_button"),
                ) {
                    if (isLoadingAvatars) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                    } else {
                        Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text("Sync Server")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        studioState.avatarUri != null -> {
                            AsyncImage(
                                model = studioState.avatarUri,
                                contentDescription = stringResource(id = R.string.cd_avatar_preview),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        studioState.selectedRemoteAvatar?.thumbnailUrl != null -> {
                            AsyncImage(
                                model = studioState.selectedRemoteAvatar.thumbnailUrl,
                                contentDescription = stringResource(id = R.string.cd_avatar_preview),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        else -> {
                            Image(
                                painter = painterResource(id = R.drawable.img_avatar_placeholder),
                                contentDescription = stringResource(id = R.string.cd_avatar_preview),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = studioState.avatarLabel,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (studioState.avatarUri != null) {
                            "Local device photo/video via Photo Picker"
                        } else if (studioState.selectedRemoteAvatar != null) {
                            "Bridge ID: ${studioState.selectedRemoteAvatar.id}"
                        } else {
                            "Pick a face photo/video or sync remote avatars"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = onPickMedia,
                        modifier = Modifier.testTag("pick_avatar_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Choose Photo / Video")
                    }
                }
            }

            if (remoteAvatars.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    remoteAvatars.forEach { avatar ->
                        val selected = studioState.selectedRemoteAvatar?.id == avatar.id
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectRemoteAvatar(avatar) },
                            label = { Text(avatar.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BatchDrivingAudioCard(
    studioState: StudioUiState,
    isRecordingWav: Boolean,
    micRmsLevel: Float,
    recordingDurationMs: Long,
    isPlayingAudioPreview: Boolean,
    onSelectMode: (AudioInputMode) -> Unit,
    onToggleRecord: () -> Unit,
    onTogglePlayPreview: () -> Unit,
    onPickAudioFile: () -> Unit,
    onTtsChanged: (String) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                )
                Spacer(Modifier.width(10.dp))
                Text("2. Driving Audio / Speech", style = MaterialTheme.typography.titleMedium)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = studioState.audioInputMode == AudioInputMode.MICROPHONE,
                    onClick = { onSelectMode(AudioInputMode.MICROPHONE) },
                    label = { Text("Mic WAV") },
                    leadingIcon = { Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("audio_tab_mic"),
                )
                FilterChip(
                    selected = studioState.audioInputMode == AudioInputMode.AUDIO_FILE,
                    onClick = { onSelectMode(AudioInputMode.AUDIO_FILE) },
                    label = { Text("Audio File") },
                    leadingIcon = { Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("audio_tab_file"),
                )
                FilterChip(
                    selected = studioState.audioInputMode == AudioInputMode.BRIDGE_TTS,
                    onClick = { onSelectMode(AudioInputMode.BRIDGE_TTS) },
                    label = { Text("Bridge TTS") },
                    leadingIcon = { Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("audio_tab_tts"),
                )
            }

            when (studioState.audioInputMode) {
                AudioInputMode.MICROPHONE -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            WaveformMeter(rmsLevel = micRmsLevel, isActive = isRecordingWav)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isRecordingWav) {
                                            String.format(
                                                Locale.US,
                                                "Recording 16kHz PCM • %.1fs",
                                                recordingDurationMs / 1000f,
                                            )
                                        } else {
                                            studioState.audioLabel
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isRecordingWav) CoralRecord else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (studioState.recordedAudioFile != null && !isRecordingWav) {
                                        OutlinedButton(
                                            onClick = onTogglePlayPreview,
                                            modifier = Modifier.testTag("preview_wav_button"),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (isPlayingAudioPreview) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isPlayingAudioPreview) "Stop" else "Play")
                                        }
                                    }
                                    Button(
                                        onClick = onToggleRecord,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isRecordingWav) CoralRecord else MaterialTheme.colorScheme.primary,
                                        ),
                                        modifier = Modifier.testTag("record_wav_button"),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (isRecordingWav) Icons.Filled.Stop else Icons.Filled.Mic,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isRecordingWav) "Stop" else "Record")
                                    }
                                }
                            }
                        }
                    }
                }

                AudioInputMode.AUDIO_FILE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (studioState.selectedAudioUri != null) studioState.audioLabel else "No audio file selected",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Supports WAV, MP3, M4A, AAC via system picker",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        OutlinedButton(
                            onClick = onPickAudioFile,
                            modifier = Modifier.testTag("pick_audio_file_button"),
                        ) {
                            Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Browse")
                        }
                    }
                }

                AudioInputMode.BRIDGE_TTS -> {
                    OutlinedTextField(
                        value = studioState.ttsText,
                        onValueChange = onTtsChanged,
                        label = { Text("Text for Bridge TTS + Lip-Sync") },
                        placeholder = { Text("Enter speech script to synthesize via bridge tts_text...") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("batch_tts_input"),
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveWebSocketPanel(
    wsTelemetry: LiveStreamTelemetry,
    latestLiveBitmap: Bitmap?,
    isStreamingMic: Boolean,
    micRmsLevel: Float,
    wsTtsPrompt: String,
    onToggleConnect: () -> Unit,
    onToggleMicStream: () -> Unit,
    onWsTtsChanged: (String) -> Unit,
    onSendWsTts: () -> Unit,
    params: com.example.data.network.InferenceParams,
    onUpdateParams: ((com.example.data.network.InferenceParams) -> com.example.data.network.InferenceParams) -> Unit,
) {
    val isConnected = wsTelemetry.state == WsConnectionState.CONNECTED
    val isConnecting = wsTelemetry.state == WsConnectionState.CONNECTING

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isConnected) EmeraldReady.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Live WebSocket Stage", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = wsTelemetry.errorMessage ?: wsTelemetry.statusMessage,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (wsTelemetry.errorMessage != null) CoralRecord else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Button(
                    onClick = onToggleConnect,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isConnected || isConnecting) CoralRecord else MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.testTag("ws_connect_button"),
                ) {
                    Icon(
                        imageVector = if (isConnected || isConnecting) Icons.Filled.LinkOff else Icons.Filled.Link,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        when (wsTelemetry.state) {
                            WsConnectionState.CONNECTED -> "Disconnect"
                            WsConnectionState.CONNECTING -> "Cancel"
                            else -> "Connect WS"
                        },
                    )
                }
            }

            // Live frame viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.25f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(StudioObsidian),
                contentAlignment = Alignment.Center,
            ) {
                if (latestLiveBitmap != null) {
                    Image(
                        bitmap = latestLiveBitmap.asImageBitmap(),
                        contentDescription = stringResource(id = R.string.cd_live_frame),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_avatar_placeholder),
                            contentDescription = null,
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop,
                        )
                        Text(
                            text = if (isConnected) "Awaiting JPEG/PNG frames from bridge..." else "Connect WebSocket to receive live frames",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8),
                        )
                    }
                }

                // Telemetry HUD overlay
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HudPill(text = String.format(Locale.US, "%.1f FPS", wsTelemetry.serverFps))
                    HudPill(text = "${wsTelemetry.latencyMs} ms")
                    HudPill(text = "${wsTelemetry.framesReceived} frames")
                }
            }

            WaveformMeter(rmsLevel = micRmsLevel, isActive = isStreamingMic)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onToggleMicStream,
                    enabled = isConnected,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isStreamingMic) CoralRecord else MaterialTheme.colorScheme.secondary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ws_mic_stream_button"),
                ) {
                    Icon(
                        imageVector = if (isStreamingMic) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (isStreamingMic) "Stop Mic PCM" else "Stream Mic (16kHz PCM)")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = wsTtsPrompt,
                    onValueChange = onWsTtsChanged,
                    label = { Text("Send WS TTS prompt") },
                    singleLine = true,
                    enabled = isConnected,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ws_tts_input"),
                )
                IconButton(
                    onClick = onSendWsTts,
                    enabled = isConnected && wsTtsPrompt.isNotBlank(),
                    modifier = Modifier.testTag("ws_send_tts_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send WS TTS prompt")
                }
            }
        }
    }

    InferenceParamsPanel(
        params = params,
        onUpdate = onUpdateParams,
    )
}

@Composable
private fun HudPill(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = StudioObsidian.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.35f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = CyanPulse,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
