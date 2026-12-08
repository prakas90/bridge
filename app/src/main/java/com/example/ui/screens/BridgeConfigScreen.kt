package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.BridgeConfig
import com.example.data.network.HealthStatus
import com.example.ui.theme.CoralRecord
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.MonoCodeStyle

@Composable
fun BridgeConfigScreen(
    config: BridgeConfig,
    healthStatus: HealthStatus?,
    isCheckingHealth: Boolean,
    onSaveAndTest: (BridgeConfig) -> Unit,
    onTestOnly: (BridgeConfig) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onOpenGuide: () -> Unit,
    onOpenLogs: () -> Unit,
    contentPadding: PaddingValues,
) {
    var baseUrl by remember { mutableStateOf(config.baseUrl) }
    var healthPath by remember { mutableStateOf(config.healthPath) }
    var avatarsPath by remember { mutableStateOf(config.avatarsPath) }
    var synthesizePath by remember { mutableStateOf(config.synthesizePath) }
    var jobStatusPath by remember { mutableStateOf(config.jobStatusPath) }
    var wsPath by remember { mutableStateOf(config.wsPath) }
    var authToken by remember { mutableStateOf(config.authToken) }
    var showToken by remember { mutableStateOf(false) }
    var showContract by remember { mutableStateOf(false) }

    LaunchedEffect(config) {
        baseUrl = config.baseUrl
        healthPath = config.healthPath
        avatarsPath = config.avatarsPath
        synthesizePath = config.synthesizePath
        jobStatusPath = config.jobStatusPath
        wsPath = config.wsPath
        authToken = config.authToken
    }

    fun buildDraft(): BridgeConfig = config.copy(
        baseUrl = baseUrl,
        healthPath = healthPath,
        avatarsPath = avatarsPath,
        synthesizePath = synthesizePath,
        jobStatusPath = jobStatusPath,
        wsPath = wsPath,
        authToken = authToken,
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Bridge Server Configuration",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onOpenLogs,
                    modifier = Modifier.testTag("bridge_logs_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Terminal,
                        contentDescription = "Buka Logs Sistem",
                    )
                }
                OutlinedButton(
                    onClick = onOpenGuide,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("bridge_guide_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Panduan")
                }
            }

            // Presets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AssistChip(
                    onClick = { baseUrl = "http://10.0.2.2:8000" },
                    label = { Text("Emulator Host (10.0.2.2:8000)") },
                )
                AssistChip(
                    onClick = { baseUrl = "http://192.168.1.100:8000" },
                    label = { Text("LAN GPU Server") },
                )
                AssistChip(
                    onClick = { baseUrl = "https://musetalk.example.com" },
                    label = { Text("HTTPS Tunnel") },
                )
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("Bridge Base URL") },
                        placeholder = { Text("http://10.0.2.2:8000") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bridge_base_url_input"),
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = healthPath,
                            onValueChange = { healthPath = it },
                            label = { Text("Health Path") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = avatarsPath,
                            onValueChange = { avatarsPath = it },
                            label = { Text("Avatars Path") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    OutlinedTextField(
                        value = synthesizePath,
                        onValueChange = { synthesizePath = it },
                        label = { Text("Batch Synthesize Endpoint (POST Multipart)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = jobStatusPath,
                            onValueChange = { jobStatusPath = it },
                            label = { Text("Job Poll Template") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = wsPath,
                            onValueChange = { wsPath = it },
                            label = { Text("WebSocket Path") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    OutlinedTextField(
                        value = authToken,
                        onValueChange = { authToken = it },
                        label = { Text("Bearer Token (Optional)") },
                        singleLine = true,
                        visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showToken = !showToken }) {
                                Icon(
                                    imageVector = if (showToken) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showToken) "Hide token" else "Show token",
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bridge_token_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onTestOnly(buildDraft()) },
                            enabled = !isCheckingHealth,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_bridge_button"),
                        ) {
                            if (isCheckingHealth) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text("Test /health")
                        }
                        Button(
                            onClick = { onSaveAndTest(buildDraft()) },
                            enabled = !isCheckingHealth,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_bridge_button"),
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save & Connect")
                        }
                    }
                }
            }

            if (healthStatus != null) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.dp,
                        if (healthStatus.reachable) EmeraldReady.copy(alpha = 0.5f) else CoralRecord.copy(alpha = 0.5f),
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Memory,
                                contentDescription = null,
                                tint = if (healthStatus.reachable) EmeraldReady else CoralRecord,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (healthStatus.reachable) {
                                    "Server Reachable (${healthStatus.latencyMs} ms)"
                                } else {
                                    "Connection Failed (${healthStatus.status})"
                                },
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                        if (healthStatus.gpuName != null || healthStatus.model != null) {
                            Text(
                                text = "Model: ${healthStatus.model ?: "MuseTalk"} • GPU: ${healthStatus.gpuName ?: "N/A"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (healthStatus.vramUsedMb != null && healthStatus.vramTotalMb != null) {
                            Text(
                                text = "VRAM: ${healthStatus.vramUsedMb} / ${healthStatus.vramTotalMb} MB",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        val payload = healthStatus.errorMessage ?: healthStatus.rawPayload
                        if (payload.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = payload.take(400),
                                    style = MonoCodeStyle,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Appearance Toggle
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Studio Obsidian Dark Mode", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "High-contrast dark control room surface",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = config.darkThemeEnabled,
                        onCheckedChange = onToggleDarkTheme,
                        modifier = Modifier.testTag("dark_theme_switch"),
                    )
                }
            }

            // Bridge Protocol Spec Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showContract = !showContract }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "MuseTalk Bridge Protocol Reference",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = if (showContract) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                        )
                    }
                    AnimatedVisibility(visible = showContract) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        ) {
                            Text(
                                text = """
                                    GET  /health -> {"status":"ok","model":"MuseTalk","gpu":"RTX 4090"}
                                    GET  /api/v1/avatars -> [{"id":"host_1","name":"Studio Host"}]
                                    POST /api/v1/synthesize (multipart/form-data):
                                      avatar | avatar_id, audio | tts_text,
                                      fps, bbox_shift, batch_size, extra_margin, parsing_mode
                                      -> video/mp4 stream OR {"job_id":"..."} / {"video_url":"..."}
                                    WS   /ws/stream:
                                      -> JSON {"type":"start_session","avatar_id":"...","sample_rate":16000}
                                      -> Binary 16kHz PCM16 audio frames
                                      <- Binary JPEG/PNG frames OR {"frame_base64":"...","latency_ms":42}
                                """.trimIndent(),
                                style = MonoCodeStyle,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
