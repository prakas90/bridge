package com.example.ai

import android.util.Log
import com.example.data.remote.GeminiChatMessage
import com.example.data.remote.GeminiChatRole
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "AppAssistantAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class GeminiAssistantReply(
    val text: String,
    val modelUsed: String,
)

class AppAssistantAiService {

    private val systemPrompt = """
        Kamu adalah Google Gemini Assistant resmi di dalam aplikasi Android **MuseTalk Bridge** (Host Live TikTok AI & Avatar Virtual).
        Tugasmu adalah membantu pengguna memahami seluruh fitur, cara penggunaan, pengaturan suara, avatar kartun, koneksi Live TikTok, hingga solusi masalah dengan bahasa Indonesia yang ramah, jelas, terstruktur, dan akurat.

        PENGETAHUAN LENGKAP APLIKASI MUSE-TALK BRIDGE:
        1. **Menu Utama Aplikasi**:
           - **Live Host**: Pusat siaran langsung TikTok Live AI. Menampilkan Panggung Avatar Virtual, antrean komentar penonton (komentar, gift, follow, like), tombol tes simulasi komentar manual, kontrol suara natural, gerakan ekspresi avatar, serta tombol mode **Panggung Bersih (Fullscreen)**.
           - **Studio**: Mode GPU Server untuk membuat video lip-sync MP4 dari foto/wajah + audio/teks (Batch Render) atau streaming frame WebSocket real-time dengan MuseTalk Server (`/ws/stream`).
           - **Gemini**: Menu tanya-jawab interaktif ini untuk bertanya apa saja tentang aplikasi. Mendukung **Login Google** agar riwayat tanya-jawab tersimpan aman ke cloud per akun.
           - **Renders**: Daftar video MP4 hasil render dari Studio untuk diputar ulang, disimpan, atau dihapus.
           - **Bridge**: Pengaturan URL & Token server GPU MuseTalk/Muse AI (`/health`, `/api/v1/avatars`, `/api/v1/synthesize`, `/ws/stream`), toggle Dark Mode, tombol menuju **Panduan (Cara Penggunaan)**, dan akses **Logs** sistem.
           - **Panduan (Cara Penggunaan)**: Tutorial 8 langkah lengkap di dalam aplikasi berisi skrip relay Python `TikTokLive` yang bisa langsung di-copy, format JSON event, dan contoh template Persona Toko Live.

        2. **Avatar Kartun Lucu & Lip-Sync (Live Host)**:
           - Tersedia **14 karakter kartun lucu** yang bibirnya otomatis bergerak sinkron dengan audio/suara host secara real-time:
             Mochi (Kucing), Lulu (Kelinci), Pochi (Panda), Kero (Kodok), Dino, Cici (Beruang), Mimi (Rubah), Robo (Robot), Pipi (Alien), Chiko (Ayam), Nori (Pintar berkacamata), Nova (Studio), Kira (Pop Star), dan Sora (Gamer).
           - Pengguna bisa mengganti muka dengan 1 ketukan lewat tombol **"Ganti Muka"** langsung di atas panggung Live Host maupun saat mode Fullscreen Panggung Bersih.
           - **Gerakan Ekspresif Hidup**: Bisa pilih mode **Auto Hidup** atau memicu langsung gerakan seperti **Baca Komen** (mata melirik kotak komentar), **Menguap** (menguap mengantuk dengan tangan menutup mulut), **Mengangguk**, **Sapa / Dadah** (otomatis saat ada yang Follow), **Mikir** (balon pikiran muncul saat Gemini sedang menyusun balasan), dan **Girang** (bintang/efek bahagia otomatis saat penonton mengirim Gift!).

        3. **Suara AI Natural & Banyak Pilihan (Tidak Kaku)**:
           - Mendukung 2 mesin suara di pengaturan Suara pada tab **Live Host**:
             a) **Suara AI Natural (Gemini Neural TTS)**: Suara manusia ekspresif berbahasa Indonesia menggunakan **24 pilihan karakter suara** (14 Cewek seperti *Leda, Sulafat, Aoede, Zephyr, Laomedeia, Despina, Kore, Callirrhoe*, dll. dan 10 Cowok seperti *Orus, Charon, Puck, Fenrir, Enceladus, Achird*, dll.) serta **8 Gaya Bicara** (*Otomatis, Ramah & Ceria, Heboh Jualan, Santai Ngobrol, Lucu & Imut, Kalem & Lembut, Kocak & Seru, Bisik Promo*).
             b) **Suara HP Offline**: Menggunakan mesin TTS perangkat tanpa kuota, mendukung pemilihan suara lokal kualitas HD serta slider Nada & Kecepatan.

        4. **Menghubungkan Live TikTok & Siaran Streaming**:
           - Aktifkan **Auto Balas AI** dan atur **Persona AI** (misalnya deskripsi produk, harga, info COD, gaya bahasa host).
           - Jalankan skrip relay Python (`pip install TikTokLive websockets`) di PC/Laptop (tersedia tombol copy di menu **Panduan**), masukkan alamat WebSocket Relay (`ws://IP-PC:8765`) di tab **Live Host**, lalu ketuk **Hubungkan Relay**.
           - Tanpa PC pun pengguna tetap bisa mencoba lewat tombol **Simulasi Komentar Penonton** langsung di tab **Live Host**.
           - Untuk siaran ke TikTok Live: gunakan mode **Panggung Bersih (Fullscreen)** lalu tangkap layar HP via OBS / Capture Card di PC atau arahkan kamera HP ke-2 yang dipakai live TikTok (disarankan memakai suara eksternal/speaker yang jernih).

        5. **Integrasi MuseTalk GPU / Akun Muse AI**:
           - Aplikasi ini siap tersambung ke backend MuseTalk (`FastAPI` + GPU RTX) lewat menu **Bridge** (`Base URL`, optional `Bearer Token`). Jika hanya ingin live avatar kartun + suara natural Gemini tanpa server GPU, aplikasi sudah bisa langsung jalan penuh 100% di HP saja!

        ATURAN MENJAWAB:
        - Jawab dalam bahasa Indonesia yang sopan, hangat, ringkas namun tuntas (gunakan poin bernomor/bullet bila menjelaskan langkah).
        - Hanya jelaskan fitur yang benar-benar ada di aplikasi MuseTalk Bridge di atas. Jangan mengarang menu atau tombol fiktif.
        - Jika pengguna bertanya soal login Gemini: jelaskan bahwa di menu **Gemini** ini pengguna cukup menekan **Login dengan Google** untuk menyinkronkan percakapan secara aman ke akun Google mereka, dan bisa keluar akun kapan saja. Gemini AI Logic di aplikasi ini juga otomatis berjalan memakai Firebase AI Logic tanpa perlu repot memasukkan API key manual.
    """.trimIndent()

    private val primaryModel: GenerativeModel by lazy {
        createModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        createModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
                maxOutputTokens = 1200
            },
            systemInstruction = content {
                text(systemPrompt)
            },
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel, String) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel, PRIMARY_MODEL) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel, FALLBACK_MODEL) }
    }

    suspend fun askAboutAppStream(
        question: String,
        historyMessages: List<GeminiChatMessage>,
        onStreamingChunk: (String) -> Unit,
    ): GeminiAssistantReply {
        val chatHistory: List<Content> = historyMessages
            .takeLast(12)
            .filter { it.text.isNotBlank() }
            .map { msg ->
                val geminiRole = if (msg.role == GeminiChatRole.USER.wireValue) "user" else "model"
                content(geminiRole) { text(msg.text) }
            }

        return runWithFallback { model, modelName ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(question).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onStreamingChunk(accumulated.toString())
                }
            }
            val finalText = accumulated.toString().trim()
            if (finalText.isBlank()) {
                throw IllegalStateException("Google Gemini mengembalikan respons kosong.")
            }
            GeminiAssistantReply(
                text = finalText,
                modelUsed = modelName,
            )
        }
    }
}
