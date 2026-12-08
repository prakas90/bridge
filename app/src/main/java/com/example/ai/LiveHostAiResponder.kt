package com.example.ai

import android.util.Log
import com.example.data.network.TikTokEventType
import com.example.data.network.TikTokLiveEvent
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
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

private const val TAG = "LiveHostAiResponder"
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

class LiveHostAiResponder {

    private fun buildModel(
        modelName: String,
        level: ThinkingLevel,
        personaPrompt: String,
    ): GenerativeModel {
        val safeInstruction = personaPrompt.ifBlank {
            "Kamu adalah host TikTok Live yang ramah dan responsif dalam bahasa Indonesia. Balas komentar penonton secara singkat dan natural agar enak langsung diucapkan dengan suara."
        }
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
                // Shared with internal thinking tokens on Gemini 3.x/4.x; set to 4096 so replies never stop early.
                maxOutputTokens = 4096
            },
            systemInstruction = content {
                text(
                    """
                    $safeInstruction
                    Aturan gaya bicara natural (untuk langsung diucapkan dengan suara):
                    - Gunakan bahasa Indonesia lisan sehari-hari yang akrab, luwes, hangat, dan tidak kaku (seperti host TikTok sungguhan sedang ngobrol, misalnya pakai sapaan "Halo kak", "Wah iya nih", "Langsung aja ya").
                    - Sisipkan tanda koma atau titik-titik (...) seperlunya supaya intonasi dan jeda napas terasa seperti manusia asli.
                    - Dilarang memakai emoji, markdown, tanda bintang, singkatan aneh yang sulit dibaca suara, atau daftar poin.
                    - Maksimal 2 kalimat singkat yang padat dan enak didengar.
                    """.trimIndent(),
                )
            },
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException || e is ResponseStoppedException) {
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

    private suspend fun runWithFallback(
        personaPrompt: String,
        block: suspend (GenerativeModel) -> String,
    ): String {
        val primary = buildModel(
            modelName = "gemini-4-hydrogen",
            level = ThinkingLevel.LOW,
            personaPrompt = personaPrompt,
        )
        val fallback = buildModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL,
            personaPrompt = personaPrompt,
        )

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient/token failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateLiveReply(
        event: TikTokLiveEvent,
        personaPrompt: String,
        recentHistory: List<String>,
    ): Result<String> {
        return try {
            val actionLabel = when (event.type) {
                TikTokEventType.COMMENT -> "komentar"
                TikTokEventType.GIFT -> "gift"
                TikTokEventType.FOLLOW -> "follow"
                TikTokEventType.LIKE -> "like"
            }
            val historySnippet = if (recentHistory.isEmpty()) {
                ""
            } else {
                "Konteks percakapan terakhir:\n${recentHistory.takeLast(4).joinToString("\n")}\n\n"
            }

            val prompt = """
                $historySnippet
                Ada $actionLabel baru di TikTok Live:
                Penonton: ${event.nickname} (@${event.username})
                Isi: "${event.content}"
                Berikan balasan suara host yang langsung diucapkan:
            """.trimIndent()

            val reply = runWithFallback(personaPrompt) { model ->
                val buffer = StringBuilder()
                try {
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                        }
                    }
                } catch (stopped: ResponseStoppedException) {
                    if (buffer.isBlank()) {
                        throw stopped
                    }
                    Log.w(TAG, "Stream stopped early (${stopped.message}); keeping partial spoken reply")
                }
                buffer.toString().trim()
            }

            if (reply.isBlank()) {
                Result.failure(IllegalStateException("Gemini mengembalikan balasan kosong."))
            } else {
                Result.success(reply)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini reply timed out after fallback attempt", e)
            Result.failure(IllegalStateException("AI timeout saat menjawab komentar. Coba lagi."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to generate Gemini live reply", e)
            Result.failure(e)
        }
    }
}
