package com.example.audio

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.SpeechMetadata
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiSpeechSynth"
private const val PRIMARY_TTS_MODEL = "gemini-3.8-flash-tts"
private const val FALLBACK_TTS_MODEL = "gemini-3.8-flash-lite-tts"
private const val PRIMARY_TIMEOUT_MS = 20_000L
private const val FALLBACK_TIMEOUT_MS = 28_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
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

@OptIn(PublicPreviewAPI::class)
class GeminiSpeechSynthesizer {

    private fun createTtsModel(modelName: String, voiceName: String): GenerativeModel {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.AUDIO)
            speechConfig = SpeechConfig(
                voice = Voice(voiceName),
                languageCode = "id-ID",
            )
        }
        return Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = modelName,
            generationConfig = config,
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    suspend fun synthesizeWav(
        transcript: String,
        voiceName: String,
        stylePrompt: String,
    ): Result<ByteArray> {
        val cleanText = transcript.trim()
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Teks suara kosong."))
        }
        return try {
            val wavBytes = runSingleSynthesis(PRIMARY_TTS_MODEL, voiceName, cleanText, stylePrompt, PRIMARY_TIMEOUT_MS)
            Result.success(wavBytes)
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary TTS timed out, failing over to $FALLBACK_TTS_MODEL", e)
            fallbackSynthesize(voiceName, cleanText, stylePrompt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) {
                Log.e(TAG, "Non-transient Gemini TTS failure", e)
                Result.failure(e)
            } else {
                Log.w(TAG, "Transient Gemini TTS failure, failing over to $FALLBACK_TTS_MODEL", e)
                fallbackSynthesize(voiceName, cleanText, stylePrompt)
            }
        }
    }

    private suspend fun fallbackSynthesize(
        voiceName: String,
        cleanText: String,
        stylePrompt: String,
    ): Result<ByteArray> {
        return try {
            val wavBytes = runSingleSynthesis(FALLBACK_TTS_MODEL, voiceName, cleanText, stylePrompt, FALLBACK_TIMEOUT_MS)
            Result.success(wavBytes)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Fallback Gemini TTS failure", e)
            Result.failure(e)
        }
    }

    private suspend fun runSingleSynthesis(
        modelName: String,
        voiceName: String,
        transcript: String,
        stylePrompt: String,
        timeoutMs: Long,
    ): ByteArray {
        val model = createTtsModel(modelName, voiceName)
        val prompt = content {
            text(
                text = transcript,
                speechMetadata = SpeechMetadata(style = stylePrompt),
            )
        }
        val response = withTimeout(timeoutMs) {
            model.generateContent(prompt)
        }
        val inlinePart = response.candidates
            .firstOrNull()
            ?.content
            ?.parts
            ?.filterIsInstance<InlineDataPart>()
            ?.firstOrNull()
            ?: throw IllegalStateException("Gemini TTS tidak mengembalikan data audio.")

        if (inlinePart.inlineData.isEmpty()) {
            throw IllegalStateException("Audio Gemini TTS kosong.")
        }
        return inlinePart.inlineData
    }
}
