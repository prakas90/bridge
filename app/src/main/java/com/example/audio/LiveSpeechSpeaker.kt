package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.sqrt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "LiveSpeechSpeaker"

data class SpokenWordPulse(
    val word: String = "",
    val amplitude: Float = 0f,
    val sequence: Long = 0L,
)

data class SpeechSettings(
    val engineMode: VoiceEngineMode = VoiceEngineMode.GEMINI_NEURAL,
    val geminiVoiceId: String = "Leda",
    val stylePreset: VoiceStylePreset = VoiceStylePreset.FRIENDLY_HOST,
    val localVoiceName: String = "",
    val localPitch: Float = 1.04f,
    val localSpeed: Float = 1.03f,
)

private data class SpeechQueueRequest(
    val text: String,
    val settings: SpeechSettings,
    val styleOverride: String? = null,
)

class LiveSpeechSpeaker(context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val geminiSynthesizer = GeminiSpeechSynthesizer()
    private var tts: TextToSpeech? = null

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isSynthesizingVoice = MutableStateFlow(false)
    val isSynthesizingVoice: StateFlow<Boolean> = _isSynthesizingVoice.asStateFlow()

    private val _activeUtteranceText = MutableStateFlow("")
    val activeUtteranceText: StateFlow<String> = _activeUtteranceText.asStateFlow()

    private val _wordPulse = MutableStateFlow(SpokenWordPulse())
    val wordPulse: StateFlow<SpokenWordPulse> = _wordPulse.asStateFlow()

    private val _availableLocalVoices = MutableStateFlow<List<LocalVoiceOption>>(emptyList())
    val availableLocalVoices: StateFlow<List<LocalVoiceOption>> = _availableLocalVoices.asStateFlow()

    private val _voiceEngineStatus = MutableStateFlow<String?>(null)
    val voiceEngineStatus: StateFlow<String?> = _voiceEngineStatus.asStateFlow()

    private val utteranceTexts = ConcurrentHashMap<String, String>()
    private var pulseCounter = 0L
    private var speechQueue = Channel<SpeechQueueRequest>(capacity = 32)
    private var workerJob: Job? = null

    @Volatile
    private var activeAudioTrack: AudioTrack? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                val idLocale = Locale("id", "ID")
                val langResult = engine.setLanguage(idLocale)
                if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Log.w(TAG, "Indonesian TTS pack unavailable ($langResult), falling back to default locale")
                    engine.setLanguage(Locale.getDefault())
                }
                discoverBestLocalVoices(engine)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                        utteranceId?.let { id ->
                            utteranceTexts[id]?.let { _activeUtteranceText.value = it }
                        }
                    }

                    override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                        val fullText = utteranceId?.let { utteranceTexts[it] } ?: return
                        val safeStart = start.coerceIn(0, fullText.length)
                        val safeEnd = end.coerceIn(safeStart, fullText.length)
                        val word = fullText.substring(safeStart, safeEnd).trim()
                        if (word.isNotEmpty()) {
                            pulseCounter += 1
                            _wordPulse.value = SpokenWordPulse(word = word, amplitude = 0f, sequence = pulseCounter)
                        }
                    }

                    override fun onDone(utteranceId: String?) {
                        utteranceId?.let { utteranceTexts.remove(it) }
                        if (utteranceTexts.isEmpty() && activeAudioTrack == null) {
                            _isSpeaking.value = false
                            _activeUtteranceText.value = ""
                            _wordPulse.value = SpokenWordPulse()
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        utteranceId?.let { utteranceTexts.remove(it) }
                        if (utteranceTexts.isEmpty() && activeAudioTrack == null) {
                            _isSpeaking.value = false
                            _activeUtteranceText.value = ""
                            _wordPulse.value = SpokenWordPulse()
                        }
                    }
                })
                _isReady.value = true
            } else {
                Log.e(TAG, "TextToSpeech init failed with status=$status")
                _isReady.value = false
            }
        }
        startQueueWorker()
    }

    private fun startQueueWorker() {
        workerJob?.cancel()
        workerJob = scope.launch {
            for (req in speechQueue) {
                try {
                    processSpeechRequest(req)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Unexpected speech playback failure", e)
                }
            }
        }
    }

    private fun discoverBestLocalVoices(engine: TextToSpeech) {
        val rawVoices = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())
        val sorted = rawVoices
            .filter { voice ->
                val lang = voice.locale.language.lowercase()
                lang == "id" || lang == "ms" || lang == "en"
            }
            .sortedWith(
                compareByDescending<Voice> { it.locale.language.equals("id", ignoreCase = true) }
                    .thenByDescending { it.quality }
                    .thenBy { it.isNetworkConnectionRequired }
                    .thenBy { it.name },
            )

        // Automatically select the highest-quality local Indonesian voice initially
        sorted.firstOrNull { it.locale.language.equals("id", ignoreCase = true) }?.let { bestIdVoice ->
            runCatching { engine.voice = bestIdVoice }
        }

        _availableLocalVoices.value = sorted.take(20).mapIndexed { index, v ->
            val langTag = v.locale.toLanguageTag()
            val qualityTag = if (v.quality >= Voice.QUALITY_HIGH) "HD" else "Std"
            val netTag = if (v.isNetworkConnectionRequired) "Online" else "Offline"
            val shortName = v.name
                .removePrefix("id-id-x-")
                .removePrefix("id-ID-language")
                .ifBlank { "Suara ${index + 1}" }
            LocalVoiceOption(
                name = v.name,
                label = "${shortName.uppercase()} ($qualityTag • $netTag)",
                localeTag = langTag,
                isHighQuality = v.quality >= Voice.QUALITY_HIGH,
            )
        }
    }

    fun enqueueSpeak(
        text: String,
        settings: SpeechSettings = SpeechSettings(),
        styleOverride: String? = null,
        flushQueue: Boolean = false,
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) return

        if (flushQueue) {
            stopCurrentAudioOnly()
            speechQueue.close()
            speechQueue = Channel(capacity = 32)
            startQueueWorker()
        }
        speechQueue.trySend(SpeechQueueRequest(text = clean, settings = settings, styleOverride = styleOverride))
    }

    private suspend fun processSpeechRequest(req: SpeechQueueRequest) {
        val settings = req.settings
        if (settings.engineMode == VoiceEngineMode.GEMINI_NEURAL) {
            _isSynthesizingVoice.value = true
            _activeUtteranceText.value = req.text
            _voiceEngineStatus.value = "Menyiapkan suara natural ${settings.geminiVoiceId}..."
            val stylePrompt = req.styleOverride ?: settings.stylePreset.stylePrompt
            val result = withContext(Dispatchers.IO) {
                geminiSynthesizer.synthesizeWav(
                    transcript = req.text,
                    voiceName = settings.geminiVoiceId,
                    stylePrompt = stylePrompt,
                )
            }
            _isSynthesizingVoice.value = false

            val wavBytes = result.getOrNull()
            if (wavBytes != null) {
                _voiceEngineStatus.value = null
                playWavWithSyncedLips(wavBytes, req.text)
                return
            } else {
                val errMsg = result.exceptionOrNull()?.localizedMessage ?: "Gagal memuat suara Gemini"
                Log.w(TAG, "Gemini neural TTS fallback to local TTS: $errMsg")
                _voiceEngineStatus.value = "Mode cadangan HP: $errMsg"
            }
        }

        speakViaLocalTts(req.text, settings)
    }

    private suspend fun playWavWithSyncedLips(wavBytes: ByteArray, transcript: String) {
        withContext(Dispatchers.IO) {
            val header = parseWavHeader(wavBytes)
            val pcmStart = header.dataOffset
            val pcmLength = (wavBytes.size - pcmStart).coerceAtLeast(0)
            if (pcmLength <= 0) return@withContext

            val sampleRate = header.sampleRate
            val channelConfig = if (header.channels == 2) {
                AudioFormat.CHANNEL_OUT_STEREO
            } else {
                AudioFormat.CHANNEL_OUT_MONO
            }
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                channelConfig,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(4096)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(channelConfig)
                        .build(),
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            activeAudioTrack = track
            _isSpeaking.value = true
            _activeUtteranceText.value = transcript

            val words = transcript.split(Regex("\\s+")).filter { it.isNotBlank() }.ifEmpty { listOf("halo") }
            val bytesPerSample = 2 * header.channels
            val chunkBytes = ((sampleRate / 32) * bytesPerSample).coerceAtLeast(1024) // ~31ms slices

            try {
                track.play()
                var offset = pcmStart
                var lastWordIdx = -1
                while (offset < wavBytes.size && currentCoroutineContext().isActive && activeAudioTrack == track) {
                    val count = minOf(chunkBytes, wavBytes.size - offset)
                    val written = track.write(wavBytes, offset, count)
                    if (written <= 0) break

                    val rms = computePcm16Rms(wavBytes, offset, count)
                    val progress = ((offset - pcmStart).toFloat() / pcmLength.toFloat()).coerceIn(0f, 0.999f)
                    val wordIdx = (progress * words.size).toInt().coerceIn(0, words.lastIndex)
                    val word = words[wordIdx]

                    pulseCounter += 1
                    _wordPulse.value = SpokenWordPulse(
                        word = if (wordIdx != lastWordIdx || rms > 0.04f) word else "",
                        amplitude = rms,
                        sequence = pulseCounter,
                    )
                    lastWordIdx = wordIdx
                    offset += count
                }
                // Brief tail drain so end of audio completes naturally
                delay(180L)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AudioTrack WAV playback error", e)
            } finally {
                if (activeAudioTrack == track) {
                    activeAudioTrack = null
                }
                runCatching { track.pause() }
                runCatching { track.flush() }
                runCatching { track.release() }
                _isSpeaking.value = false
                _activeUtteranceText.value = ""
                _wordPulse.value = SpokenWordPulse()
            }
        }
    }

    private fun speakViaLocalTts(text: String, settings: SpeechSettings) {
        val engine = tts ?: return
        if (!_isReady.value || text.isBlank()) return

        if (settings.localVoiceName.isNotBlank()) {
            val matched = runCatching {
                engine.voices?.firstOrNull { it.name == settings.localVoiceName }
            }.getOrNull()
            if (matched != null) {
                runCatching { engine.voice = matched }
            }
        }

        val combinedPitch = (settings.localPitch * settings.stylePreset.pitchMultiplier).coerceIn(0.65f, 1.55f)
        val combinedRate = (settings.localSpeed * settings.stylePreset.rateMultiplier).coerceIn(0.65f, 1.55f)
        engine.setPitch(combinedPitch)
        engine.setSpeechRate(combinedRate)

        // Break into natural phrases so local TTS inserts gentle breathing cadence instead of monotone droning
        val clauses = text.split(Regex("(?<=[.!?])\\s+")).filter { it.isNotBlank() }.ifEmpty { listOf(text) }
        clauses.forEachIndexed { idx, clause ->
            val utteranceId = UUID.randomUUID().toString()
            utteranceTexts[utteranceId] = clause
            val mode = if (idx == 0) TextToSpeech.QUEUE_ADD else TextToSpeech.QUEUE_ADD
            engine.speak(clause, mode, Bundle(), utteranceId)
            if (idx < clauses.lastIndex) {
                val pauseId = UUID.randomUUID().toString()
                engine.playSilentUtterance(160L, TextToSpeech.QUEUE_ADD, pauseId)
            }
        }
    }

    private fun stopCurrentAudioOnly() {
        val track = activeAudioTrack
        activeAudioTrack = null
        if (track != null) {
            runCatching { track.pause() }
            runCatching { track.flush() }
            runCatching { track.release() }
        }
        runCatching { tts?.stop() }
        utteranceTexts.clear()
        _isSynthesizingVoice.value = false
        _isSpeaking.value = false
        _activeUtteranceText.value = ""
        _wordPulse.value = SpokenWordPulse()
    }

    fun stopSpeaking() {
        stopCurrentAudioOnly()
        speechQueue.close()
        speechQueue = Channel(capacity = 32)
        startQueueWorker()
    }

    fun release() {
        stopSpeaking()
        workerJob?.cancel()
        scope.cancel()
        runCatching { tts?.shutdown() }
        tts = null
        _isReady.value = false
    }

    private data class WavHeader(
        val sampleRate: Int,
        val channels: Int,
        val dataOffset: Int,
    )

    private fun parseWavHeader(bytes: ByteArray): WavHeader {
        if (bytes.size >= 44 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()
        ) {
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val channels = bb.getShort(22).toInt().coerceIn(1, 2)
            val sampleRate = bb.getInt(24).coerceIn(8000, 48000)
            // Scan for "data" subchunk cleanly in case extra chunks exist
            var pos = 12
            while (pos + 8 <= bytes.size) {
                val chunkId = String(bytes, pos, 4, Charsets.US_ASCII)
                val chunkSize = bb.getInt(pos + 4)
                if (chunkId == "data") {
                    return WavHeader(sampleRate = sampleRate, channels = channels, dataOffset = pos + 8)
                }
                if (chunkSize <= 0) break
                pos += 8 + chunkSize + (chunkSize % 2)
            }
            return WavHeader(sampleRate = sampleRate, channels = channels, dataOffset = 44)
        }
        return WavHeader(sampleRate = 24000, channels = 1, dataOffset = 0)
    }

    private fun computePcm16Rms(bytes: ByteArray, offset: Int, length: Int): Float {
        var sumSq = 0.0
        var samples = 0
        var i = offset
        val end = (offset + length - 1).coerceAtMost(bytes.size - 1)
        while (i < end) {
            val low = bytes[i].toInt() and 0xFF
            val high = bytes[i + 1].toInt()
            val sample = (high shl 8) or low
            val norm = sample / 32768.0
            sumSq += norm * norm
            samples++
            i += 2
        }
        if (samples == 0) return 0f
        val rms = sqrt(sumSq / samples).toFloat()
        return (rms * 3.4f).coerceIn(0f, 1f)
    }
}
