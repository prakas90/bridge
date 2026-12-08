package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.compose.AsyncImage
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutGoogle
import com.example.data.remote.GeminiChatMessage
import com.example.data.remote.GeminiChatRepository
import com.example.data.remote.GeminiChatRole
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.VioletSignal
import com.example.ui.viewmodel.GeminiChatViewModel
import com.example.ui.viewmodel.GeminiHistoryUiState
import com.example.ui.viewmodel.GeminiSendUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class GeminiQuickPrompt(
    val chipLabel: String,
    val question: String,
    val topic: String,
)

private val GEMINI_QUICK_PROMPTS = listOf(
    GeminiQuickPrompt(
        chipLabel = "Cara Live TikTok?",
        question = "Bagaimana langkah lengkap menghubungkan aplikasi ini ke Live TikTok agar bisa balas komentar penonton otomatis?",
        topic = "TikTok Live",
    ),
    GeminiQuickPrompt(
        chipLabel = "Ganti Muka & Gerakan",
        question = "Ada avatar kartun apa saja dan bagaimana cara memakai gerakan seperti menguap, melirik komentar, dadah, dan girang?",
        topic = "Avatar Kartun",
    ),
    GeminiQuickPrompt(
        chipLabel = "Suara Biar Natural",
        question = "Bagaimana cara memilih suara cewek/cowok yang natural tidak kaku seperti robot di aplikasi ini?",
        topic = "Suara AI",
    ),
    GeminiQuickPrompt(
        chipLabel = "Live via OBS / 2 HP",
        question = "Bagaimana cara menampilkan avatar Panggung Bersih ke siaran TikTok Live memakai OBS atau 2 HP?",
        topic = "Siaran OBS",
    ),
    GeminiQuickPrompt(
        chipLabel = "Server MuseTalk GPU",
        question = "Apa fungsi menu Studio dan Bridge Server, dan bagaimana kalau saya punya server atau akun MuseTalk / Muse AI?",
        topic = "MuseTalk Server",
    ),
    GeminiQuickPrompt(
        chipLabel = "Info Login Gemini",
        question = "Apa manfaat login akun Google di menu Google Gemini ini?",
        topic = "Akun Google",
    ),
)

@Composable
fun GeminiAssistantScreen(
    onOpenGuide: () -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isAttemptingSilentSignIn by remember { mutableStateOf(Firebase.auth.currentUser == null) }
    var authError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isAttemptingSilentSignIn = false
                authError = null
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    isAttemptingSilentSignIn = false
                    authError = null
                },
                onUnauthenticated = {
                    isAttemptingSilentSignIn = false
                },
                scope = scope,
            )
        }
    }

    val activeUser = currentUser
    if (activeUser == null) {
        GeminiGoogleLoginGate(
            isAttemptingSilentSignIn = isAttemptingSilentSignIn,
            authError = authError,
            onDismissError = { authError = null },
            onSignInError = { authError = it },
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
                authError = null
            },
            onOpenGuide = onOpenGuide,
            credentialManager = credentialManager,
            contentPadding = contentPadding,
        )
    } else {
        key(activeUser.uid) {
            AuthenticatedGeminiChatPane(
                user = activeUser,
                credentialManager = credentialManager,
                onSignedOut = { currentUser = Firebase.auth.currentUser },
                onOpenGuide = onOpenGuide,
                contentPadding = contentPadding,
            )
        }
    }
}

@Composable
private fun GeminiGoogleLoginGate(
    isAttemptingSilentSignIn: Boolean,
    authError: String?,
    onDismissError: () -> Unit,
    onSignInError: (String) -> Unit,
    onAuthSuccess: () -> Unit,
    onOpenGuide: () -> Unit,
    credentialManager: CredentialManager,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isSigningIn by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Hero Banner
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, VioletSignal.copy(alpha = 0.45f)),
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        VioletSignal.copy(alpha = 0.25f),
                                        CyanPulse.copy(alpha = 0.18f),
                                    ),
                                ),
                            )
                            .padding(20.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = VioletSignal.copy(alpha = 0.2f),
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = VioletSignal,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(id = R.string.gemini_menu_title),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = stringResource(id = R.string.gemini_menu_subtitle),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Masuk dengan akun Google Anda untuk membuka asisten tanya-jawab Google Gemini dan menyimpan riwayat chat secara aman per akun.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        GeminiBenefitRow("Tanya cara setting Live TikTok, avatar kartun, suara natural & OBS.")
                        GeminiBenefitRow("Riwayat percakapan otomatis tersinkron ke akun Google Anda.")
                        GeminiBenefitRow("Bisa ganti akun atau keluar (Logout) kapan saja dengan aman.")

                        if (authError != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                    Text(
                                        text = authError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(onClick = onDismissError) {
                                        Text("Tutup")
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onDismissError()
                                isSigningIn = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isSigningIn = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isSigningIn = false
                                        onSignInError(msg)
                                    },
                                    scope = scope,
                                    onAuthCancelled = {
                                        isSigningIn = false
                                    },
                                )
                            },
                            enabled = !isSigningIn && !isAttemptingSilentSignIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("gemini_google_signin_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            if (isSigningIn || isAttemptingSilentSignIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    if (isAttemptingSilentSignIn) "Memeriksa sesi Google..." else "Membuka Login Google...",
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.LockOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(id = R.string.gemini_google_login_cta),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenGuide,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("gemini_open_guide_guest_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Baca Panduan Lengkap Tanpa Login")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GeminiBenefitRow(text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = EmeraldReady,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun AuthenticatedGeminiChatPane(
    user: FirebaseUser,
    credentialManager: CredentialManager,
    onSignedOut: () -> Unit,
    onOpenGuide: () -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val viewModel: GeminiChatViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val appCtx = context.applicationContext
                val db = FirebaseFirestore.getInstance(
                    appCtx.getString(R.string.firestore_database_id),
                )
                GeminiChatViewModel(repository = GeminiChatRepository(db))
            }
        },
    )

    val historyState by viewModel.historyState.collectAsStateWithLifecycle()
    val sendState by viewModel.sendState.collectAsStateWithLifecycle()
    val isClearing by viewModel.isClearing.collectAsStateWithLifecycle()

    var questionDraft by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val messages = (historyState as? GeminiHistoryUiState.Success)?.messages.orEmpty()
    val isBusy = sendState is GeminiSendUiState.Loading || sendState is GeminiSendUiState.Streaming

    LaunchedEffect(messages.size, sendState) {
        if (messages.isNotEmpty() || sendState is GeminiSendUiState.Streaming) {
            val targetIndex = messages.size + if (sendState is GeminiSendUiState.Loading || sendState is GeminiSendUiState.Streaming) 1 else 0
            if (targetIndex > 0) {
                listState.animateScrollToItem(targetIndex - 1)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top Google Account & Gemini Header
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val photoUri = user.photoUrl?.toString()
                    if (!photoUri.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUri,
                            contentDescription = "Foto profil akun Google",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape),
                        )
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = VioletSignal.copy(alpha = 0.2f),
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.AccountCircle,
                                    contentDescription = "Profil akun Google",
                                    tint = VioletSignal,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = user.displayName?.takeIf { it.isNotBlank() } ?: "Pengguna Gemini",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Filled.CloudDone,
                                contentDescription = "Tersinkron ke Cloud",
                                tint = EmeraldReady,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        Text(
                            text = user.email?.takeIf { it.isNotBlank() } ?: "Google Gemini Aktif",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    IconButton(
                        onClick = onOpenGuide,
                        modifier = Modifier.testTag("gemini_guide_icon_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = "Buka Panduan Aplikasi",
                        )
                    }

                    if (messages.isNotEmpty()) {
                        IconButton(
                            onClick = { showClearConfirm = true },
                            enabled = !isClearing && !isBusy,
                            modifier = Modifier.testTag("gemini_clear_chat_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = "Hapus riwayat percakapan",
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            signOutGoogle(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = onSignedOut,
                            )
                        },
                        modifier = Modifier.testTag("gemini_signout_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Keluar dari akun Google",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            // Quick FAQ Question Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GEMINI_QUICK_PROMPTS.forEach { preset ->
                    AssistChip(
                        onClick = {
                            if (!isBusy) {
                                viewModel.askQuestion(preset.question, preset.topic)
                            }
                        },
                        enabled = !isBusy,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = VioletSignal,
                            )
                        },
                        label = { Text(preset.chipLabel) },
                    )
                }
            }

            // Send / Firestore Error Banner
            val activeError = (sendState as? GeminiSendUiState.Error)?.message
                ?: (historyState as? GeminiHistoryUiState.Error)?.message
            if (activeError != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Text(
                            text = activeError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { viewModel.dismissSendError() }) {
                            Text("OK")
                        }
                    }
                }
            }

            // Messages Feed
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when (historyState) {
                    is GeminiHistoryUiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = "Memuat percakapan Gemini...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    is GeminiHistoryUiState.Error, is GeminiHistoryUiState.Success -> {
                        if (messages.isEmpty() && sendState is GeminiSendUiState.Idle) {
                            GeminiEmptyWelcomeCard()
                        } else {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(vertical = 4.dp),
                            ) {
                                items(
                                    items = messages,
                                    key = { msg -> msg.id.ifBlank { "${msg.role}_${msg.text.hashCode()}" } },
                                ) { msg ->
                                    GeminiChatBubble(message = msg)
                                }

                                when (val currentSend = sendState) {
                                    is GeminiSendUiState.Loading -> {
                                        item(key = "gemini_loading_bubble") {
                                            GeminiTypingBubble(partialText = null)
                                        }
                                    }

                                    is GeminiSendUiState.Streaming -> {
                                        item(key = "gemini_streaming_bubble") {
                                            GeminiTypingBubble(partialText = currentSend.partialText)
                                        }
                                    }

                                    else -> Unit
                                }
                            }
                        }
                    }
                }
            }

            // Composer Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = questionDraft,
                    onValueChange = { questionDraft = it },
                    placeholder = { Text("Tanya apa saja tentang aplikasi ini...") },
                    maxLines = 4,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("gemini_question_input"),
                )

                FilledIconButton(
                    onClick = {
                        val toSend = questionDraft.trim()
                        if (toSend.isNotEmpty()) {
                            questionDraft = ""
                            viewModel.askQuestion(toSend)
                        }
                    },
                    enabled = !isBusy && questionDraft.isNotBlank(),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("gemini_send_button"),
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Kirim pertanyaan ke Google Gemini",
                        )
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Hapus Riwayat Chat?") },
            text = { Text("Semua riwayat tanya-jawab Google Gemini pada akun ini akan dihapus dari Cloud.") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        viewModel.clearConversation()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Batal")
                }
            },
        )
    }
}

@Composable
private fun GeminiEmptyWelcomeCard() {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.SmartToy,
                    contentDescription = null,
                    tint = VioletSignal,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Halo! Saya Asisten Google Gemini",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = "Silakan pilih pertanyaan cepat di atas atau ketik langsung pertanyaan Anda tentang cara live TikTok, mengganti avatar kartun, suara natural, atau pengaturan server MuseTalk.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GeminiChatBubble(message: GeminiChatMessage) {
    val isUser = GeminiChatRole.fromWire(message.role) == GeminiChatRole.USER
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp,
            ),
            color = if (isUser) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            border = if (!isUser) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
            modifier = Modifier.widthIn(max = 580.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (!isUser) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = VioletSignal,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (!message.modelUsed.isNullOrBlank()) {
                                "Google Gemini • ${message.modelUsed}"
                            } else {
                                "Google Gemini"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = VioletSignal,
                        )
                    }
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }
        }
    }
}

@Composable
private fun GeminiTypingBubble(partialText: String?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = 4.dp,
                bottomEnd = 18.dp,
            ),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, VioletSignal.copy(alpha = 0.4f)),
            modifier = Modifier.widthIn(max = 580.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(13.dp),
                        strokeWidth = 2.dp,
                        color = VioletSignal,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (partialText.isNullOrBlank()) {
                            "Google Gemini sedang menyiapkan jawaban..."
                        } else {
                            "Google Gemini mengetik..."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = VioletSignal,
                    )
                }
                if (!partialText.isNullOrBlank()) {
                    Text(
                        text = partialText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}
