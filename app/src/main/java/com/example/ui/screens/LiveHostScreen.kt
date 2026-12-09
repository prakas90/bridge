package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WavingHand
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.LocalVoiceOption
import com.example.audio.SpokenWordPulse
import com.example.audio.VoiceCatalog
import com.example.audio.VoiceEngineMode
import com.example.audio.VoiceGender
import com.example.audio.VoiceStylePreset
import com.example.data.local.BridgeConfig
import com.example.data.network.LiveStreamTelemetry
import com.example.data.network.TikTokEventType
import com.example.data.network.TikTokRelayStatus
import com.example.data.network.WsConnectionState
import com.example.ui.components.AnimatedVirtualHostCanvas
import com.example.ui.components.AvatarBehavior
import com.example.ui.components.VirtualAvatarStyle
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CoralRecord
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.VioletSignal
import com.example.ui.viewmodel.LiveHostUiState
import com.example.ui.viewmodel.MuseTalkViewModel
import com.example.ui.viewmodel.ReplyStatus
import com.example.ui.viewmodel.StudioUiState
import com.example.ui.viewmodel.TikTokCommentItem

@Composable
fun LiveHostScreen(
    viewModel: MuseTalkViewModel,
    config: BridgeConfig,
    studioState: StudioUiState,
    liveHostState: LiveHostUiState,
    relayStatus: TikTokRelayStatus,
    isTtsReady: Boolean,
    isHostSpeaking: Boolean,
    isSynthesizingVoice: Boolean,
    activeSpokenText: String,
    spokenWordPulse: SpokenWordPulse,
    availableLocalVoices: List<LocalVoiceOption>,
    voiceEngineStatus: String?,
    wsTelemetry: LiveStreamTelemetry,
    latestLiveBitmap: Bitmap?,
    onOpenGuide: () -> Unit,
    contentPadding: PaddingValues,
) {
    var relayUrlInput by remember { mutableStateOf(config.tiktokRelayUrl) }
    var usernameInput by remember { mutableStateOf(config.tiktokUsername) }
    var personaInput by remember { mutableStateOf(config.hostPersonaPrompt) }
    var autoReplyInput by remember { mutableStateOf(config.autoReplyEnabled) }
    var speakAloudInput by remember { mutableStateOf(config.speakAloudEnabled) }

    var testNickname by remember { mutableStateOf("rina_shop") }
    var testComment by remember { mutableStateOf("") }
    var showPersonaCard by remember { mutableStateOf(false) }
    var showVoiceStudio by remember { mutableStateOf(true) }
    var selectedVoiceGenderFilter by remember { mutableStateOf(VoiceGender.ALL) }
    var showRelayGuide by remember { mutableStateOf(false) }
    var currentAutoBehavior by remember { mutableStateOf(AvatarBehavior.READ_COMMENTS) }

    LaunchedEffect(config) {
        relayUrlInput = config.tiktokRelayUrl
        usernameInput = config.tiktokUsername
        personaInput = config.hostPersonaPrompt
        autoReplyInput = config.autoReplyEnabled
        speakAloudInput = config.speakAloudEnabled
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        uri?.let {
            viewModel.onAvatarPicked(it)
            viewModel.setUseAnimatedAvatar(false)
        }
    }

    val isRelayConnected = relayStatus.state == WsConnectionState.CONNECTED
    val isRelayConnecting = relayStatus.state == WsConnectionState.CONNECTING

    val speakingPulse = rememberInfiniteTransition(label = "host_speaking")
    val glowAlpha by speakingPulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(550),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "glow_alpha",
    )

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TikTok Live AI Host",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "14 avatar kartun • AI balas komentar + lip-sync",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    onClick = onOpenGuide,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("open_guide_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        tint = CyanPulse,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Cara Pakai")
                }
            }

            // 1. Live Host Stage Preview Card
            Card(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(
                    width = if (isHostSpeaking) 2.dp else 1.dp,
                    color = if (isHostSpeaking) CyanPulse.copy(alpha = glowAlpha) else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.35f)
                        .background(StudioObsidian),
                ) {
                    HostAvatarViewport(
                        latestLiveBitmap = latestLiveBitmap,
                        studioState = studioState,
                        liveHostState = liveHostState,
                        isHostSpeaking = isHostSpeaking,
                        spokenWordPulse = spokenWordPulse,
                        onAutoBehaviorChanged = { currentAutoBehavior = it },
                        modifier = Modifier.fillMaxSize(),
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Transparent,
                                        StudioObsidian.copy(alpha = 0.85f),
                                    ),
                                ),
                            ),
                    )

                    // Top Left Live Badge
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isRelayConnected) CoralRecord else StudioObsidian.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, if (isRelayConnected) CoralRecord else CyanPulse.copy(alpha = 0.4f)),
                        ) {
                            Text(
                                text = if (isRelayConnected) "LIVE TIKTOK" else "AI HOST SIAP",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        if (isSynthesizingVoice && !isHostSpeaking) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = AmberWarn.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, AmberWarn),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp, color = AmberWarn)
                                    Text(
                                        text = "Menyiapkan Suara...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberWarn,
                                    )
                                }
                            }
                        } else if (isHostSpeaking) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = CyanPulse.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, CyanPulse),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.VolumeUp,
                                        contentDescription = null,
                                        tint = CyanPulse,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "Sedang Bicara",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanPulse,
                                    )
                                }
                            }
                        } else if (liveHostState.useAnimatedAvatar && latestLiveBitmap == null) {
                            val activeLabel = when (
                                val b = if (liveHostState.selectedBehavior != AvatarBehavior.AUTO) {
                                    liveHostState.selectedBehavior
                                } else {
                                    currentAutoBehavior
                                }
                            ) {
                                AvatarBehavior.AUTO -> null
                                else -> b.label
                            }
                            if (activeLabel != null) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = VioletSignal.copy(alpha = 0.24f),
                                    border = BorderStroke(1.dp, VioletSignal.copy(alpha = 0.65f)),
                                ) {
                                    Text(
                                        text = activeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Top Right Stage Actions
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        IconButton(
                            onClick = { viewModel.cycleNextVirtualAvatar() },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(StudioObsidian.copy(alpha = 0.65f))
                                .testTag("live_host_cycle_avatar"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mood,
                                contentDescription = "Ganti karakter kartun lucu",
                                tint = CyanPulse,
                            )
                        }
                        IconButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(StudioObsidian.copy(alpha = 0.65f))
                                .testTag("live_host_pick_avatar"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = "Pilih foto avatar host",
                                tint = Color.White,
                            )
                        }
                        IconButton(
                            onClick = { viewModel.setCleanStageMode(true) },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(StudioObsidian.copy(alpha = 0.65f))
                                .testTag("live_host_clean_stage_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Fullscreen,
                                contentDescription = "Mode panggung layar penuh untuk live",
                                tint = Color.White,
                            )
                        }
                    }

                    // Bottom Live Subtitle & Stop Speech Button
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val subtitle = if (activeSpokenText.isNotBlank()) {
                            activeSpokenText
                        } else if (!isTtsReady) {
                            "Menyiapkan suara TTS bahasa Indonesia..."
                        } else {
                            "Kirim komentar di bawah atau sambungkan relay TikTok Live untuk mendengar host menjawab otomatis."
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (wsTelemetry.state == WsConnectionState.CONNECTED) {
                                    "MuseTalk Lip-Sync: Aktif"
                                } else {
                                    "Suara TTS Lokal • ${liveHostState.totalRepliesSpoken} balasan"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanPulse,
                            )
                            if (isHostSpeaking) {
                                TextButton(
                                    onClick = { viewModel.stopHostSpeech() },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Icon(Icons.Filled.Stop, contentDescription = null, tint = CoralRecord, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Hentikan Suara", color = CoralRecord)
                                }
                            }
                        }
                    }
                }
            }

            // Presenter Style & Lip-Sync Mode Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VirtualAvatarStyle.entries.forEach { style ->
                    val selected = liveHostState.useAnimatedAvatar && liveHostState.selectedAvatarStyle == style && latestLiveBitmap == null
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.setVirtualAvatarStyle(style) },
                        label = { Text("${style.displayName} • ${style.badge}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("avatar_style_${style.name.lowercase()}"),
                    )
                }
                FilterChip(
                    selected = !liveHostState.useAnimatedAvatar || latestLiveBitmap != null,
                    onClick = { viewModel.setUseAnimatedAvatar(false) },
                    label = { Text("Foto / MuseTalk") },
                    modifier = Modifier.testTag("avatar_style_photo"),
                )
            }

            // Host Gesture & Expression Selector (Baca Komen, Menguap, Angguk, Sapa, Mikir, Girang)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AvatarBehavior.entries.forEach { behavior ->
                    val selected = liveHostState.selectedBehavior == behavior
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.setVirtualAvatarBehavior(behavior) },
                        label = { Text(behavior.label) },
                        leadingIcon = if (behavior == AvatarBehavior.WAVE_HI) {
                            {
                                Icon(
                                    imageVector = Icons.Filled.WavingHand,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        modifier = Modifier.testTag("behavior_chip_${behavior.name.lowercase()}"),
                    )
                }
            }

            // 1B. Natural Voice & Style Studio Card (24 Gemini Neural Voices + 8 Expressive Styles + Local Fallback)
            val currentEngine = remember(config.voiceEngineMode) {
                runCatching { VoiceEngineMode.valueOf(config.voiceEngineMode) }.getOrDefault(VoiceEngineMode.GEMINI_NEURAL)
            }
            val currentStyle = remember(config.voiceStylePreset) {
                runCatching { VoiceStylePreset.valueOf(config.voiceStylePreset) }.getOrDefault(VoiceStylePreset.FRIENDLY_HOST)
            }
            val activeGeminiVoice = remember(config.geminiVoiceId) {
                VoiceCatalog.findGeminiVoice(config.geminiVoiceId)
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.35f)),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showVoiceStudio = !showVoiceStudio }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("toggle_voice_studio"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = CyanPulse)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pilihan Suara Natural (${VoiceCatalog.geminiVoices.size} AI + Lokal)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (currentEngine == VoiceEngineMode.GEMINI_NEURAL) {
                                    "${activeGeminiVoice.displayName} (${activeGeminiVoice.gender.label}) • ${currentStyle.label}"
                                } else {
                                    "TTS HP Offline • ${currentStyle.label}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = CyanPulse,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        OutlinedButton(
                            onClick = { viewModel.previewVoiceSample() },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("test_voice_button"),
                        ) {
                            Text("Tes Suara", style = MaterialTheme.typography.labelMedium)
                        }
                        Icon(
                            imageVector = if (showVoiceStudio) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                        )
                    }

                    AnimatedVisibility(visible = showVoiceStudio) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (!voiceEngineStatus.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = voiceEngineStatus,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }

                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                VoiceEngineMode.entries.forEachIndexed { idx, mode ->
                                    SegmentedButton(
                                        selected = currentEngine == mode,
                                        onClick = {
                                            viewModel.saveVoiceSettings(
                                                engineMode = mode,
                                                geminiVoiceId = config.geminiVoiceId,
                                                stylePreset = currentStyle,
                                                localVoiceName = config.localVoiceName,
                                                localPitch = config.localPitch,
                                                localSpeed = config.localSpeed,
                                            )
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = VoiceEngineMode.entries.size),
                                        modifier = Modifier.testTag("voice_engine_${mode.name.lowercase()}"),
                                    ) {
                                        Text(mode.label, maxLines = 1)
                                    }
                                }
                            }

                            Text("Gaya Bicara / Ekspresi:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                VoiceStylePreset.entries.forEach { preset ->
                                    FilterChip(
                                        selected = currentStyle == preset,
                                        onClick = {
                                            viewModel.saveVoiceSettings(
                                                engineMode = currentEngine,
                                                geminiVoiceId = config.geminiVoiceId,
                                                stylePreset = preset,
                                                localVoiceName = config.localVoiceName,
                                                localPitch = config.localPitch,
                                                localSpeed = config.localSpeed,
                                            )
                                        },
                                        label = { Text(preset.label) },
                                        modifier = Modifier.testTag("voice_style_${preset.name.lowercase()}"),
                                    )
                                }
                            }

                            if (currentEngine == VoiceEngineMode.GEMINI_NEURAL) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("Karakter Suara:", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                                    VoiceGender.entries.forEach { gender ->
                                        FilterChip(
                                            selected = selectedVoiceGenderFilter == gender,
                                            onClick = { selectedVoiceGenderFilter = gender },
                                            label = { Text(gender.label) },
                                        )
                                    }
                                }

                                val filteredVoices = remember(selectedVoiceGenderFilter) {
                                    if (selectedVoiceGenderFilter == VoiceGender.ALL) {
                                        VoiceCatalog.geminiVoices
                                    } else {
                                        VoiceCatalog.geminiVoices.filter { it.gender == selectedVoiceGenderFilter }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    filteredVoices.forEach { voice ->
                                        val selected = config.geminiVoiceId.equals(voice.id, ignoreCase = true)
                                        Surface(
                                            onClick = {
                                                viewModel.saveVoiceSettings(
                                                    engineMode = VoiceEngineMode.GEMINI_NEURAL,
                                                    geminiVoiceId = voice.id,
                                                    stylePreset = currentStyle,
                                                    localVoiceName = config.localVoiceName,
                                                    localPitch = config.localPitch,
                                                    localSpeed = config.localSpeed,
                                                )
                                                viewModel.previewVoiceSample(voice.id)
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) CyanPulse else MaterialTheme.colorScheme.outlineVariant,
                                            ),
                                            modifier = Modifier
                                                .widthIn(min = 136.dp, max = 165.dp)
                                                .testTag("gemini_voice_${voice.id.lowercase()}"),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                Text(
                                                    text = "${voice.displayName} • ${voice.gender.label}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                )
                                                Text(
                                                    text = voice.characterNote,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                if (availableLocalVoices.isNotEmpty()) {
                                    Text("Suara TTS Terpasang di HP:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        availableLocalVoices.forEach { lv ->
                                            val selected = config.localVoiceName == lv.name ||
                                                (config.localVoiceName.isBlank() && lv == availableLocalVoices.first())
                                            FilterChip(
                                                selected = selected,
                                                onClick = {
                                                    viewModel.saveVoiceSettings(
                                                        engineMode = VoiceEngineMode.DEVICE_LOCAL,
                                                        geminiVoiceId = config.geminiVoiceId,
                                                        stylePreset = currentStyle,
                                                        localVoiceName = lv.name,
                                                        localPitch = config.localPitch,
                                                        localSpeed = config.localSpeed,
                                                    )
                                                },
                                                label = { Text("${lv.localeTag} • ${lv.label}", maxLines = 1) },
                                            )
                                        }
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = String.format("Nada Suara (Pitch): %.2fx", config.localPitch),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                    Slider(
                                        value = config.localPitch,
                                        onValueChange = { newPitch ->
                                            viewModel.saveVoiceSettings(
                                                engineMode = currentEngine,
                                                geminiVoiceId = config.geminiVoiceId,
                                                stylePreset = currentStyle,
                                                localVoiceName = config.localVoiceName,
                                                localPitch = newPitch,
                                                localSpeed = config.localSpeed,
                                            )
                                        },
                                        valueRange = 0.75f..1.45f,
                                    )
                                    Text(
                                        text = String.format("Kecepatan Bicara: %.2fx", config.localSpeed),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                    Slider(
                                        value = config.localSpeed,
                                        onValueChange = { newSpeed ->
                                            viewModel.saveVoiceSettings(
                                                engineMode = currentEngine,
                                                geminiVoiceId = config.geminiVoiceId,
                                                stylePreset = currentStyle,
                                                localVoiceName = config.localVoiceName,
                                                localPitch = config.localPitch,
                                                localSpeed = newSpeed,
                                            )
                                        },
                                        valueRange = 0.75f..1.45f,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Test / Manual Incoming Comment Box (works immediately standalone!)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = CyanPulse)
                        Spacer(Modifier.width(8.dp))
                        Text("Uji Komentar Masuk / Balas Cepat", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = testNickname,
                            onValueChange = { testNickname = it },
                            label = { Text("@penonton") },
                            singleLine = true,
                            modifier = Modifier.weight(0.36f),
                        )
                        OutlinedTextField(
                            value = testComment,
                            onValueChange = { testComment = it },
                            label = { Text("Komentar TikTok") },
                            placeholder = { Text("Kak ini ready warna apa?") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.64f)
                                .testTag("test_comment_input"),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                viewModel.submitViewerCommentForHost(
                                    nickname = "budi_99",
                                    commentText = "Kak harganya berapa dan bisa COD gak?",
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sample_comment_button"),
                        ) {
                            Text("Contoh Komentar")
                        }
                        Button(
                            onClick = {
                                viewModel.submitViewerCommentForHost(testNickname, testComment)
                                testComment = ""
                            },
                            enabled = testComment.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("send_test_comment_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Kirim & Jawab")
                        }
                    }
                }
            }

            // 3. TikTok Live WebSocket Relay Connection Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    1.dp,
                    if (isRelayConnected) EmeraldReady.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Koneksi Komentar TikTok Live", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = relayStatus.errorMessage ?: relayStatus.statusMessage,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (relayStatus.errorMessage != null) CoralRecord else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { showRelayGuide = !showRelayGuide }) {
                            Icon(Icons.Filled.HelpOutline, contentDescription = "Cara sambung komentar TikTok Live")
                        }
                    }

                    AnimatedVisibility(visible = showRelayGuide) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Pilih Mode 1 HP (ws://127.0.0.1:8765 jika pakai Termux di HP ini) atau Mode PC/Laptop (ganti dengan IP Wi-Fi PC Anda, port 8765).",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        androidx.compose.material3.AssistChip(
                            onClick = { relayUrlInput = "ws://127.0.0.1:8765" },
                            label = { Text("Mode 1 HP (Termux)") },
                            modifier = Modifier.testTag("preset_relay_phone_chip"),
                        )
                        androidx.compose.material3.AssistChip(
                            onClick = { relayUrlInput = "ws://192.168.1.10:8765" },
                            label = { Text("Mode PC / Wi-Fi") },
                            modifier = Modifier.testTag("preset_relay_pc_chip"),
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = usernameInput,
                            onValueChange = { usernameInput = it },
                            label = { Text("Username TikTok") },
                            placeholder = { Text("@tokosaya") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.45f)
                                .testTag("tiktok_username_input"),
                        )
                        OutlinedTextField(
                            value = relayUrlInput,
                            onValueChange = { relayUrlInput = it },
                            label = { Text("Relay WS URL") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.55f)
                                .testTag("tiktok_relay_url_input"),
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.toggleTikTokRelayConnection(
                                relayUrlInput = relayUrlInput,
                                usernameInput = usernameInput,
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRelayConnected || isRelayConnecting) CoralRecord else MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("connect_tiktok_relay_button"),
                    ) {
                        Icon(
                            imageVector = if (isRelayConnected || isRelayConnecting) Icons.Filled.LinkOff else Icons.Filled.Link,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            when (relayStatus.state) {
                                WsConnectionState.CONNECTED -> "Putuskan Stream Komentar"
                                WsConnectionState.CONNECTING -> "Batalkan Koneksi"
                                else -> "Sambungkan Komentar Live"
                            },
                        )
                    }
                }
            }

            // 4. AI Host Persona & Voice Controls
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showPersonaCard = !showPersonaCard }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = VioletSignal)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Otak AI Host & Suara Otomatis", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Auto-Reply: ${if (autoReplyInput) "Aktif" else "Manual"} • Suara TTS: ${if (speakAloudInput) "Aktif" else "Mati"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = if (showPersonaCard) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                        )
                    }

                    AnimatedVisibility(visible = showPersonaCard) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Jawab komentar otomatis dengan Gemini AI", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = autoReplyInput,
                                    onCheckedChange = {
                                        autoReplyInput = it
                                        viewModel.saveTikTokHostSettings(relayUrlInput, usernameInput, personaInput, autoReplyInput, speakAloudInput)
                                    },
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Bacakan balasan dengan suara (TTS)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = speakAloudInput,
                                    onCheckedChange = {
                                        speakAloudInput = it
                                        viewModel.saveTikTokHostSettings(relayUrlInput, usernameInput, personaInput, autoReplyInput, speakAloudInput)
                                    },
                                )
                            }
                            OutlinedTextField(
                                value = personaInput,
                                onValueChange = { personaInput = it },
                                label = { Text("Persona Host & Info Produk / Harga") },
                                minLines = 3,
                                maxLines = 5,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("host_persona_input"),
                            )
                            Button(
                                onClick = {
                                    viewModel.saveTikTokHostSettings(relayUrlInput, usernameInput, personaInput, autoReplyInput, speakAloudInput)
                                },
                                modifier = Modifier.align(Alignment.End),
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Simpan Persona")
                            }
                        }
                    }
                }
            }

            // 5. Live Comment Feed
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Antrean Komentar (${liveHostState.comments.size})",
                    style = MaterialTheme.typography.titleMedium,
                )
                if (liveHostState.comments.isNotEmpty()) {
                    TextButton(onClick = { viewModel.clearLiveComments() }) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Bersihkan")
                    }
                }
            }

            if (liveHostState.comments.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Belum ada komentar masuk. Coba ketik komentar di kotak Uji Komentar di atas untuk mendengar AI Host langsung berbicara menjawabnya.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    liveHostState.comments.forEach { item ->
                        LiveCommentCard(
                            item = item,
                            onReply = { viewModel.replyToComment(item.event.id) },
                            onSpeakAgain = { text -> viewModel.speakTextNow(text) },
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (liveHostState.isCleanStageMode) {
        BackHandler { viewModel.setCleanStageMode(false) }
        Dialog(
            onDismissRequest = { viewModel.setCleanStageMode(false) },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(StudioObsidian),
            ) {
                HostAvatarViewport(
                    latestLiveBitmap = latestLiveBitmap,
                    studioState = studioState,
                    liveHostState = liveHostState,
                    isHostSpeaking = isHostSpeaking,
                    spokenWordPulse = spokenWordPulse,
                    onAutoBehaviorChanged = { currentAutoBehavior = it },
                    modifier = Modifier.fillMaxSize(),
                )

                if (isHostSpeaking && activeSpokenText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = StudioObsidian.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 24.dp, vertical = 36.dp),
                    ) {
                        Text(
                            text = activeSpokenText,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = { viewModel.cycleNextGestureDemo() },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(StudioObsidian.copy(alpha = 0.55f))
                            .testTag("clean_stage_cycle_gesture"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WavingHand,
                            contentDescription = "Ubah ekspresi dan gerakan avatar",
                            tint = AmberWarn,
                        )
                    }
                    IconButton(
                        onClick = { viewModel.cycleNextVirtualAvatar() },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(StudioObsidian.copy(alpha = 0.55f))
                            .testTag("clean_stage_cycle_avatar"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mood,
                            contentDescription = "Ganti wajah kartun",
                            tint = CyanPulse,
                        )
                    }
                    IconButton(
                        onClick = { viewModel.setCleanStageMode(false) },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(StudioObsidian.copy(alpha = 0.55f))
                            .testTag("exit_clean_stage_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FullscreenExit,
                            contentDescription = "Keluar dari mode layar penuh",
                            tint = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HostAvatarViewport(
    latestLiveBitmap: Bitmap?,
    studioState: StudioUiState,
    liveHostState: LiveHostUiState,
    isHostSpeaking: Boolean,
    spokenWordPulse: SpokenWordPulse,
    onAutoBehaviorChanged: (AvatarBehavior) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        when {
            latestLiveBitmap != null -> {
                Image(
                    bitmap = latestLiveBitmap.asImageBitmap(),
                    contentDescription = stringResource(id = R.string.cd_live_frame),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            liveHostState.useAnimatedAvatar -> {
                AnimatedVirtualHostCanvas(
                    style = liveHostState.selectedAvatarStyle,
                    isSpeaking = isHostSpeaking,
                    wordPulse = spokenWordPulse,
                    selectedBehavior = liveHostState.selectedBehavior,
                    gesturePulse = liveHostState.gesturePulse,
                    onAutoBehaviorChanged = onAutoBehaviorChanged,
                    modifier = Modifier.fillMaxSize(),
                )
            }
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
}

@Composable
private fun LiveCommentCard(
    item: TikTokCommentItem,
    onReply: () -> Unit,
    onSpeakAgain: (String) -> Unit,
) {
    val isGift = item.event.type == TikTokEventType.GIFT
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (isGift) AmberWarn.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = if (isGift) Icons.Filled.CardGiftcard else Icons.Filled.ChatBubbleOutline,
                        contentDescription = null,
                        tint = if (isGift) AmberWarn else CyanPulse,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = item.event.nickname,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                when (item.replyStatus) {
                    ReplyStatus.GENERATING -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Text("AI mengetik...", style = MaterialTheme.typography.labelSmall, color = CyanPulse)
                        }
                    }
                    ReplyStatus.REPLIED -> {
                        Text("Dijawab", style = MaterialTheme.typography.labelSmall, color = EmeraldReady)
                    }
                    ReplyStatus.FAILED -> {
                        Text("Gagal", style = MaterialTheme.typography.labelSmall, color = CoralRecord)
                    }
                    ReplyStatus.PENDING -> {
                        Text("Menunggu", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Text(
                text = item.event.content,
                style = MaterialTheme.typography.bodyMedium,
            )

            if (!item.aiReply.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = item.aiReply,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { onSpeakAgain(item.aiReply) },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VolumeUp,
                                contentDescription = "Ucapkan ulang balasan",
                                tint = CyanPulse,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            if (!item.errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = item.errorMessage,
                        style = MonoCodeStyle,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }

            if (item.replyStatus != ReplyStatus.GENERATING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onReply) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (item.replyStatus == ReplyStatus.REPLIED) "Jawab Ulang" else "Jawab & Bicara")
                    }
                }
            }
        }
    }
}
