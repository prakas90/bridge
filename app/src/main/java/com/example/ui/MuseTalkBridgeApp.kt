package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.components.VideoPlayerDialog
import com.example.ui.screens.BridgeConfigScreen
import com.example.ui.screens.GeminiAssistantScreen
import com.example.ui.screens.GuideScreen
import com.example.ui.screens.LiveHostScreen
import com.example.ui.screens.LogsScreen
import com.example.ui.screens.RendersScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.MuseTalkBridgeTheme
import com.example.ui.viewmodel.MuseTalkViewModel

const val ROUTE_LIVE_HOST = "live_host"
const val ROUTE_STUDIO = "studio"
const val ROUTE_GEMINI = "gemini"
const val ROUTE_RENDERS = "renders"
const val ROUTE_BRIDGE = "bridge"
const val ROUTE_LOGS = "logs"
const val ROUTE_GUIDE = "guide"

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val navItems = listOf(
    NavDestinationItem(
        route = ROUTE_LIVE_HOST,
        labelRes = R.string.nav_live_host,
        selectedIcon = Icons.Filled.RecordVoiceOver,
        unselectedIcon = Icons.Outlined.RecordVoiceOver,
        testTag = "nav_live_host",
    ),
    NavDestinationItem(
        route = ROUTE_STUDIO,
        labelRes = R.string.nav_studio,
        selectedIcon = Icons.Filled.MovieCreation,
        unselectedIcon = Icons.Outlined.MovieCreation,
        testTag = "nav_studio",
    ),
    NavDestinationItem(
        route = ROUTE_GEMINI,
        labelRes = R.string.nav_gemini,
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_gemini",
    ),
    NavDestinationItem(
        route = ROUTE_RENDERS,
        labelRes = R.string.nav_renders,
        selectedIcon = Icons.Filled.VideoLibrary,
        unselectedIcon = Icons.Outlined.VideoLibrary,
        testTag = "nav_renders",
    ),
    NavDestinationItem(
        route = ROUTE_BRIDGE,
        labelRes = R.string.nav_bridge,
        selectedIcon = Icons.Filled.Dns,
        unselectedIcon = Icons.Outlined.Dns,
        testTag = "nav_bridge",
    ),
)

@Composable
fun MuseTalkBridgeApp(viewModel: MuseTalkViewModel = viewModel()) {
    val config by viewModel.config.collectAsStateWithLifecycle()
    val jobs by viewModel.jobs.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val healthStatus by viewModel.healthStatus.collectAsStateWithLifecycle()
    val isCheckingHealth by viewModel.isCheckingHealth.collectAsStateWithLifecycle()
    val remoteAvatars by viewModel.remoteAvatars.collectAsStateWithLifecycle()
    val isLoadingAvatars by viewModel.isLoadingAvatars.collectAsStateWithLifecycle()
    val studioState by viewModel.studioState.collectAsStateWithLifecycle()
    val liveHostState by viewModel.liveHostState.collectAsStateWithLifecycle()
    val tiktokRelayStatus by viewModel.tiktokRelayStatus.collectAsStateWithLifecycle()
    val isTtsReady by viewModel.isTtsReady.collectAsStateWithLifecycle()
    val isHostSpeaking by viewModel.isHostSpeaking.collectAsStateWithLifecycle()
    val isSynthesizingVoice by viewModel.isSynthesizingVoice.collectAsStateWithLifecycle()
    val activeSpokenText by viewModel.activeSpokenText.collectAsStateWithLifecycle()
    val spokenWordPulse by viewModel.spokenWordPulse.collectAsStateWithLifecycle()
    val availableLocalVoices by viewModel.availableLocalVoices.collectAsStateWithLifecycle()
    val voiceEngineStatus by viewModel.voiceEngineStatus.collectAsStateWithLifecycle()

    val isRecordingWav by viewModel.isRecordingWav.collectAsStateWithLifecycle()
    val isStreamingMic by viewModel.isStreamingMic.collectAsStateWithLifecycle()
    val micRmsLevel by viewModel.micRmsLevel.collectAsStateWithLifecycle()
    val recordingDurationMs by viewModel.recordingDurationMs.collectAsStateWithLifecycle()
    val isPlayingAudioPreview by viewModel.isPlayingAudioPreview.collectAsStateWithLifecycle()
    val wsTelemetry by viewModel.wsTelemetry.collectAsStateWithLifecycle()
    val latestLiveBitmap by viewModel.latestLiveBitmap.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_LIVE_HOST

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateToGuide() {
        navController.navigate(ROUTE_GUIDE) {
            launchSingleTop = true
        }
    }

    val completedCount = jobs.count { it.status == "COMPLETED" }
    val showNavChrome = currentRoute != ROUTE_GUIDE

    MuseTalkBridgeTheme(darkTheme = config.darkThemeEnabled) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (showNavChrome && !useRail) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            navItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(item.route) },
                                    modifier = Modifier.testTag(item.testTag),
                                    icon = {
                                        NavIconWithBadge(
                                            icon = if (selected) item.selectedIcon else item.unselectedIcon,
                                            label = stringResource(id = item.labelRes),
                                            badgeCount = if (item.route == ROUTE_RENDERS) completedCount else 0,
                                        )
                                    },
                                    label = { Text(stringResource(id = item.labelRes), maxLines = 1) },
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(modifier = Modifier.fillMaxSize()) {
                    if (showNavChrome && useRail) {
                        NavigationRail(
                            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                            containerColor = MaterialTheme.colorScheme.surface,
                        ) {
                            navItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(item.route) },
                                    modifier = Modifier.testTag(item.testTag),
                                    icon = {
                                        NavIconWithBadge(
                                            icon = if (selected) item.selectedIcon else item.unselectedIcon,
                                            label = stringResource(id = item.labelRes),
                                            badgeCount = if (item.route == ROUTE_RENDERS) completedCount else 0,
                                        )
                                    },
                                    label = { Text(stringResource(id = item.labelRes)) },
                                )
                            }
                        }
                    }

                    val contentPadding = if (useRail) {
                        PaddingValues(
                            top = innerPadding.calculateTopPadding(),
                            bottom = innerPadding.calculateBottomPadding(),
                        )
                    } else {
                        innerPadding
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_LIVE_HOST,
                        modifier = Modifier.weight(1f),
                    ) {
                        composable(ROUTE_LIVE_HOST) {
                            LiveHostScreen(
                                viewModel = viewModel,
                                config = config,
                                studioState = studioState,
                                liveHostState = liveHostState,
                                relayStatus = tiktokRelayStatus,
                                isTtsReady = isTtsReady,
                                isHostSpeaking = isHostSpeaking,
                                isSynthesizingVoice = isSynthesizingVoice,
                                activeSpokenText = activeSpokenText,
                                spokenWordPulse = spokenWordPulse,
                                availableLocalVoices = availableLocalVoices,
                                voiceEngineStatus = voiceEngineStatus,
                                wsTelemetry = wsTelemetry,
                                latestLiveBitmap = latestLiveBitmap,
                                onOpenGuide = { navigateToGuide() },
                                contentPadding = contentPadding,
                            )
                        }
                        composable(ROUTE_STUDIO) {
                            StudioScreen(
                                viewModel = viewModel,
                                config = config,
                                studioState = studioState,
                                healthStatus = healthStatus,
                                isCheckingHealth = isCheckingHealth,
                                remoteAvatars = remoteAvatars,
                                isLoadingAvatars = isLoadingAvatars,
                                isRecordingWav = isRecordingWav,
                                isStreamingMic = isStreamingMic,
                                micRmsLevel = micRmsLevel,
                                recordingDurationMs = recordingDurationMs,
                                isPlayingAudioPreview = isPlayingAudioPreview,
                                wsTelemetry = wsTelemetry,
                                latestLiveBitmap = latestLiveBitmap,
                                onOpenBridgeConfig = { navigateTo(ROUTE_BRIDGE) },
                                onOpenRenders = { navigateTo(ROUTE_RENDERS) },
                                onOpenGuide = { navigateToGuide() },
                                contentPadding = contentPadding,
                            )
                        }
                        composable(ROUTE_GEMINI) {
                            GeminiAssistantScreen(
                                onOpenGuide = { navigateToGuide() },
                                contentPadding = contentPadding,
                            )
                        }
                        composable(ROUTE_RENDERS) {
                            RendersScreen(
                                jobs = jobs,
                                onPlayJob = { viewModel.openJobPlayer(it) },
                                onDeleteJob = { viewModel.deleteJob(it) },
                                onGoToStudio = { navigateTo(ROUTE_STUDIO) },
                                contentPadding = contentPadding,
                            )
                        }
                        composable(ROUTE_BRIDGE) {
                            BridgeConfigScreen(
                                config = config,
                                healthStatus = healthStatus,
                                isCheckingHealth = isCheckingHealth,
                                onSaveAndTest = { viewModel.saveBridgeConfig(it) },
                                onTestOnly = { viewModel.checkBridgeHealth(it) },
                                onToggleDarkTheme = { viewModel.setDarkTheme(it) },
                                onOpenGuide = { navigateToGuide() },
                                onOpenLogs = { navigateTo(ROUTE_LOGS) },
                                contentPadding = contentPadding,
                            )
                        }
                        composable(ROUTE_LOGS) {
                            LogsScreen(
                                logs = logs,
                                onClearLogs = { viewModel.clearLogs() },
                                contentPadding = contentPadding,
                            )
                        }
                        composable(ROUTE_GUIDE) {
                            GuideScreen(
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }
                }
            }

            studioState.completedJobToPlay?.let { activeJob ->
                VideoPlayerDialog(
                    job = activeJob,
                    onDismiss = { viewModel.closeJobPlayer() },
                    onDelete = { viewModel.deleteJob(it) },
                )
            }
        }
    }
}

@Composable
private fun NavIconWithBadge(
    icon: ImageVector,
    label: String,
    badgeCount: Int,
) {
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge { Text(badgeCount.toString()) }
            },
        ) {
            Icon(imageVector = icon, contentDescription = label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = label)
    }
}
