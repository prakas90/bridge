package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CoralRecord
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.VioletSignal
import kotlinx.coroutines.delay

private enum class GuideCategory(val label: String) {
    ALL("Semua"),
    QUICK_START("Mulai Cepat"),
    TIKTOK_LIVE("Live TikTok"),
    AVATAR_VOICE("Kartun & Suara"),
    PC_GPU("MuseTalk & PC"),
    TROUBLESHOOT("Solusi Masalah"),
}

private data class GuideStepData(
    val number: String,
    val category: GuideCategory,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val bullets: List<String>,
    val codeLabel: String? = null,
    val codeSnippet: String? = null,
    val tip: String? = null,
)

private val SAMPLE_PERSONA_TEMPLATE = """
Kamu adalah Host Live TikTok yang ceria, ramah, dan responsif untuk Toko Baju Harian.
Aturan jawaban:
- Jawab singkat 1-2 kalimat agar cepat dibacakan suara host.
- Sapa nama penontonnya terlebih dahulu.
- Info produk: Kaos Katun Combed Rp59.000, Hoodie Fleece Rp129.000, stok ready S-XXL, bisa COD seluruh Indonesia, klik keranjang kuning kiri bawah ya!
""".trimIndent()

private val SAMPLE_RELAY_JSON = """
{"event":"comment","user":"@rina_shop","comment":"Kak hoodie ukuran XL ready?"}
{"event":"gift","user":"@budi_99","gift":"Rose","count":5}
{"event":"follow","user":"@sinta_live"}
""".trimIndent()

private val SAMPLE_PYTHON_RELAY = """
# Jalankan di PC/Laptop: pip install TikTokLive websockets
import asyncio, json, websockets
from TikTokLive import TikTokLiveClient
from TikTokLive.events import CommentEvent, GiftEvent

USERNAME = "@username_tiktok_yang_sedang_live"
clients = set()

async def broadcast(payload: dict):
    if clients:
        msg = json.dumps(payload)
        await asyncio.gather(*(c.send(msg) for c in list(clients)), return_exceptions=True)

async def ws_handler(ws):
    clients.add(ws)
    try:
        await ws.wait_closed()
    finally:
        clients.discard(ws)

tt = TikTokLiveClient(unique_id=USERNAME)

@tt.on(CommentEvent)
async def on_comment(event: CommentEvent):
    await broadcast({"event": "comment", "user": event.user.nickname, "comment": event.comment})

@tt.on(GiftEvent)
async def on_gift(event: GiftEvent):
    await broadcast({"event": "gift", "user": event.user.nickname, "gift": event.gift.name, "count": event.repeat_count})

async def main():
    async with websockets.serve(ws_handler, "0.0.0.0", 8765):
        await tt.start()

asyncio.run(main())
""".trimIndent()

private val GUIDE_STEPS = listOf(
    GuideStepData(
        number = "01",
        category = GuideCategory.QUICK_START,
        title = "Pilih Mode Kerja yang Anda Butuhkan",
        subtitle = "Bisa langsung dipakai di HP saja tanpa PC, atau disambung ke server GPU",
        icon = Icons.Filled.RocketLaunch,
        accent = CyanPulse,
        bullets = listOf(
            "Mode 1 (HP Saja — Paling Cepat): Gunakan 14 karakter kartun lucu di tab Live Host. Komentar langsung dijawab AI Gemini dan diucapkan suara TTS Indonesia sambil bibir kartun bergerak otomatis.",
            "Mode 2 (Live TikTok Otomatis): Sambungkan URL WebSocket relay komentar agar komentar & gift dari room TikTok Live masuk otomatis ke antrean host.",
            "Mode 3 (GPU PC / Akun MuseTalk Bridge): Sambungkan tab Bridge ke server MuseTalk PC Anda jika ingin memakai foto/video wajah asli dengan lip-sync realistis dari GPU.",
        ),
        tip = "Jika baru pertama mencoba, cukup gunakan tab Live Host di HP saja tanpa perlu setup PC atau server terlebih dahulu.",
    ),
    GuideStepData(
        number = "02",
        category = GuideCategory.AVATAR_VOICE,
        title = "Pilih Karakter Kartun Lucu atau Foto Avatar",
        subtitle = "14 wajah kartun ekspresif dengan gerak bibir otomatis",
        icon = Icons.Filled.Mood,
        accent = VioletSignal,
        bullets = listOf(
            "Buka tab Live Host. Di bawah layar panggung ada 14 pilihan karakter: Mochi (Kucing), Lulu (Kelinci), Kero (Kodok), Boba (Panda), Dino, Cici (Beruang), Mimi (Rubah), Robo (Robot LED), Piko (Alien), Koko (Bebek), Milo, Nova, Sora, dan Raka.",
            "Untuk ganti wajah dengan cepat, ketuk tombol ikon wajah tersenyum di pojok kanan atas layar panggung atau geser daftar chip karakter di bawahnya.",
            "Bibir karakter otomatis membuka/melebar sesuai bunyi huruf kata yang sedang diucapkan (A, I, U, E, O, M/B/P), ditambah kedipan mata dan goyangan kepala alami.",
            "Ingin memakai gambar/foto sendiri? Ketuk ikon Galeri di pojok kanan atas panggung lalu pilih foto wajah dari HP Anda.",
        ),
        tip = "Ketuk ikon Fullscreen (pojok kanan atas panggung) untuk masuk ke Mode Clean Stage agar avatar tampil layar penuh bersama teks subtitle saat siaran.",
    ),
    GuideStepData(
        number = "03",
        category = GuideCategory.AVATAR_VOICE,
        title = "Atur Otak AI Host & Skrip Jualan Anda",
        subtitle = "Supaya jawaban AI sesuai produk, harga, dan gaya bicara Anda",
        icon = Icons.Filled.RecordVoiceOver,
        accent = EmeraldReady,
        bullets = listOf(
            "Di tab Live Host, ketuk kartu 'Otak AI Host & Suara Otomatis' untuk membuka pengaturannya.",
            "Pastikan sakelar 'Jawab komentar otomatis dengan Gemini AI' dan 'Bacakan balasan dengan suara (TTS)' dalam posisi Aktif.",
            "Isi kotak 'Persona Host & Info Produk / Harga' dengan nama toko, daftar harga barang, ukuran, promo COD, dan instruksi gaya bahasa host.",
            "Tekan tombol 'Simpan Persona' agar aturan tersebut langsung dipakai untuk setiap komentar berikutnya.",
        ),
        codeLabel = "Contoh Persona Siap Pakai",
        codeSnippet = SAMPLE_PERSONA_TEMPLATE,
        tip = "Buat jawaban singkat (1-2 kalimat) di aturan persona agar host tidak terlalu lama berbicara saat komentar penonton ramai.",
    ),
    GuideStepData(
        number = "04",
        category = GuideCategory.QUICK_START,
        title = "Uji Coba Bicara & Balas Komentar Sebelum Live",
        subtitle = "Pastikan suara, bibir avatar, dan jawaban AI sudah pas",
        icon = Icons.Filled.AutoAwesome,
        accent = CyanPulse,
        bullets = listOf(
            "Cari kotak 'Uji Komentar Masuk / Balas Cepat' di tab Live Host.",
            "Ketuk tombol 'Contoh Komentar' untuk langsung mengirim simulasi pertanyaan penonton, atau tulis nama @penonton dan pertanyaan Anda sendiri lalu tekan 'Kirim & Jawab'.",
            "Tunggu 1-2 detik hingga AI menyusun balasan. Host akan langsung bersuara membaca balasan, teks muncul di bawah avatar, dan mulut kartun bergerak mengikuti ucapan.",
            "Jika suara belum terdengar, besarkan volume Media HP dan tekan ikon speaker di kartu komentar untuk memutar ulang ucapan.",
        ),
    ),
    GuideStepData(
        number = "05",
        category = GuideCategory.TIKTOK_LIVE,
        title = "Sambung Komentar Live: Pilih Pakai HP atau PC",
        subtitle = "Bahasa gampang: tinggal ikuti jalur 1 HP (Termux) atau PC/Laptop",
        icon = Icons.Filled.WifiTethering,
        accent = AmberWarn,
        bullets = listOf(
            "JALUR A (Pakai 1 HP Android Saja): Pasang Termux dari F-Droid/GitHub (jangan Play Store). Pasang Python + Rust (pkg install python python-pip python-cryptography maturin rust clang binutils -y), lalu pasang library (pip install typing-extensions && export ANDROID_API_LEVEL=24 CARGO_BUILD_TARGET=aarch64-linux-android && pip install --no-build-isolation TikTokLive websockets).",
            "Di Termux, simpan script relay di bawah jadi file 'relay.py' (ganti USERNAME dengan akun TikTok Anda), lalu jalankan: python relay.py. Di tab Live Host aplikasi ini, ketuk preset 'Mode 1 HP (Termux)' (ws://127.0.0.1:8765) lalu tekan Sambungkan.",
            "JALUR B (Pakai PC/Laptop Windows — Lebih Cepat): Pastikan PC dan HP pakai Wi-Fi yang sama. Di PC buka Command Prompt, jalankan: pip install TikTokLive websockets, simpan script di bawah jadi relay.py, lalu jalankan: python relay.py.",
            "Cek alamat IP PC Anda lewat ketik 'ipconfig' di Command Prompt (contoh: 192.168.1.25). Di tab Live Host HP, ketuk 'Mode PC / Wi-Fi' lalu ubah jadi ws://192.168.1.25:8765 dan tekan Sambungkan.",
        ),
        codeLabel = "Script Python Relay TikTokLive (Simpan sebagai relay.py)",
        codeSnippet = SAMPLE_PYTHON_RELAY,
        tip = "Pastikan akun TikTok Anda sudah posisi LIVE dulu sebelum menjalankan perintah 'python relay.py'.",
    ),
    GuideStepData(
        number = "06",
        category = GuideCategory.TIKTOK_LIVE,
        title = "Cara Menayangkan Wajah Avatar ke TikTok Live",
        subtitle = "Tinggal pilih cara siaran sesuai alat yang Anda punya",
        icon = Icons.Filled.LiveTv,
        accent = CoralRecord,
        bullets = listOf(
            "Cara 1 — Pakai 1 HP Saja: Buka TikTok -> tekan Live -> pilih mode 'Game Seluler' (Siar Layar). Setelah siaran jalan, langsung buka aplikasi ini -> tab Live Host -> ketuk ikon Fullscreen (Panggung Bersih) dan besarkan volume suara.",
            "Cara 2 — Pakai 2 HP (Paling Gampang): HP 1 jalankan aplikasi ini dalam mode Panggung Bersih (suara jernih). HP 2 buka TikTok Live mode kamera biasa dan arahkan ke layar HP 1.",
            "Cara 3 — Pakai PC / Laptop (Paling Bagus): Hubungkan layar HP ke PC pakai kabel USB (program scrcpy / mirroring), lalu tangkap tampilannya ke TikTok LIVE Studio atau OBS Studio.",
        ),
        codeLabel = "Format JSON jika pakai relay custom",
        codeSnippet = SAMPLE_RELAY_JSON,
    ),
    GuideStepData(
        number = "07",
        category = GuideCategory.PC_GPU,
        title = "Pakai Server MuseTalk Bridge GPU & Akun Server Anda",
        subtitle = "Lip-sync foto/video realistis lewat tab Bridge & Studio",
        icon = Icons.Filled.Dns,
        accent = VioletSignal,
        bullets = listOf(
            "Buka tab Bridge. Masukkan Base URL server MuseTalk Bridge Anda (misal http://192.168.1.100:8000 atau URL tunnel HTTPS).",
            "Jika akun/server bridge Anda memakai autentikasi token, isi kolom 'Bearer Token (Optional)' lalu tekan 'Test /health' dan 'Save & Connect'.",
            "Buka tab Studio -> tekan 'Sync Server' untuk memuat daftar avatar yang tersimpan di akun/server Anda, atau pilih foto/video wajah dari Galeri HP.",
            "Pilih mode 'Batch Render' untuk membuat file video MP4 (suara dari Mic WAV, File Audio, atau teks Bridge TTS) — hasilnya tersimpan di tab Renders dan bisa diputar/dibagikan.",
            "Atau pilih mode 'Live Stream' -> tekan 'Connect WS' -> tekan 'Stream Mic (16kHz PCM)' atau kirim teks TTS untuk melihat frame video lip-sync GPU secara langsung.",
        ),
    ),
    GuideStepData(
        number = "08",
        category = GuideCategory.TROUBLESHOOT,
        title = "Solusi Cepat Jika Terjadi Kendala",
        subtitle = "Cek langkah ini jika suara, AI, atau koneksi belum jalan",
        icon = Icons.Filled.Build,
        accent = AmberWarn,
        bullets = listOf(
            "Suara host tidak terdengar: Pastikan tombol 'Bacakan balasan dengan suara (TTS)' aktif, volume Media HP tidak nol, dan mesin Google Text-to-Speech Bahasa Indonesia sudah terpasang di Setelan Android.",
            "AI tidak membalas komentar: Pastikan HP memiliki koneksi internet aktif dan buka tab Logs untuk melihat pesan detail dari Gemini AI.",
            "WebSocket / Server PC gagal terhubung: Pastikan HP dan PC memakai Wi-Fi yang sama (matikan VPN/Data Seluler saat testing LAN), dan pastikan Windows Firewall tidak memblokir port 8765 / 8000.",
            "Suara host bertumpuk saat komentar sangat cepat: Tekan tombol 'Hentikan Suara' pada panggung jika ingin memotong ucapan, atau nonaktifkan Auto-Reply sementara lalu balas komentar pilihan secara manual.",
        ),
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideScreen(
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    var selectedCategory by remember { mutableStateOf(GuideCategory.ALL) }
    var expandedNumbers by remember { mutableStateOf(setOf("01", "02", "03", "04", "05")) }
    var copiedLabel by remember { mutableStateOf<String?>(null) }

    val clipboardManager = LocalClipboardManager.current

    LaunchedEffect(copiedLabel) {
        if (copiedLabel != null) {
            delay(2200)
            copiedLabel = null
        }
    }

    val filteredSteps = remember(selectedCategory) {
        if (selectedCategory == GuideCategory.ALL) {
            GUIDE_STEPS
        } else {
            GUIDE_STEPS.filter { it.category == selectedCategory }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(id = R.string.guide_title),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Panduan lengkap Live TikTok AI Host & MuseTalk Bridge",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("guide_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Hero Summary Banner
                Card(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.4f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        StudioObsidian,
                                        Color(0xFF10214B),
                                    ),
                                ),
                            )
                            .padding(18.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = CyanPulse,
                                )
                                Text(
                                    text = "Alur Kerja Singkat",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                )
                            }
                            Text(
                                text = "1) Pilih wajah kartun atau foto  ->  2) Isi Persona & info produk  ->  3) Uji komentar / sambung relay TikTok Live  ->  4) Buka mode Layar Penuh untuk mulai siaran.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFE2E8F0),
                            )
                        }
                    }
                }

                // Copied Feedback Toast Banner
                AnimatedVisibility(visible = copiedLabel != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldReady.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, EmeraldReady.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = EmeraldReady, modifier = Modifier.size(18.dp))
                            Text(
                                text = "${copiedLabel.orEmpty()} berhasil disalin ke clipboard!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                // Category Filter Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GuideCategory.entries.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = {
                                selectedCategory = category
                                if (category != GuideCategory.ALL) {
                                    expandedNumbers = expandedNumbers + GUIDE_STEPS
                                        .filter { it.category == category }
                                        .map { it.number }
                                }
                            },
                            label = { Text(category.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            modifier = Modifier.testTag("guide_filter_${category.name.lowercase()}"),
                        )
                    }
                }

                // Step-by-Step Cards
                filteredSteps.forEach { step ->
                    val isExpanded = step.number in expandedNumbers
                    GuideStepCard(
                        step = step,
                        isExpanded = isExpanded,
                        onToggleExpand = {
                            expandedNumbers = if (isExpanded) {
                                expandedNumbers - step.number
                            } else {
                                expandedNumbers + step.number
                            }
                        },
                        onCopyCode = { label, text ->
                            clipboardManager.setText(AnnotatedString(text))
                            copiedLabel = label
                        },
                    )
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun GuideStepCard(
    step: GuideStepData,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onCopyCode: (label: String, content: String) -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isExpanded) step.accent.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(16.dp)
                    .testTag("guide_step_${step.number}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(step.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = step.icon,
                        contentDescription = null,
                        tint = step.accent,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LANGKAH ${step.number}",
                        style = MaterialTheme.typography.labelSmall,
                        color = step.accent,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = step.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (isExpanded) "Tutup langkah" else "Buka langkah",
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    step.bullets.forEachIndexed { index, bullet ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = step.accent.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(22.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = step.accent,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Text(
                                text = bullet,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    if (!step.codeSnippet.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = step.codeLabel ?: "Contoh",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            onCopyCode(step.codeLabel ?: "Kode", step.codeSnippet)
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("copy_guide_${step.number}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Salin", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                Text(
                                    text = step.codeSnippet,
                                    style = MonoCodeStyle,
                                )
                            }
                        }
                    }

                    if (!step.tip.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = step.accent.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, step.accent.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Tips: ${step.tip}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
