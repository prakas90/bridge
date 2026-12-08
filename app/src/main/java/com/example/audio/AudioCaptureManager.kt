package com.example.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AudioCaptureManager(private val context: Context) {

    companion object {
        const val SAMPLE_RATE = 16000
        private const val CHANNELS = 1
        private const val BITS_PER_SAMPLE = 16
    }

    private var recordJob: Job? = null
    private var audioRecord: AudioRecord? = null
    private var mediaPlayer: MediaPlayer? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _isStreaming = MutableStateFlow(false)
    val isStreaming: StateFlow<Boolean> = _isStreaming.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _recordingDurationMs = MutableStateFlow(0L)
    val recordingDurationMs: StateFlow<Long> = _recordingDurationMs.asStateFlow()

    private val _isPlayingPreview = MutableStateFlow(false)
    val isPlayingPreview: StateFlow<Boolean> = _isPlayingPreview.asStateFlow()

    @SuppressLint("MissingPermission")
    fun startRecordingWav(
        scope: CoroutineScope,
        onCompleted: (File) -> Unit,
        onError: (String) -> Unit,
    ) {
        stopCapture()
        val audioDir = File(context.cacheDir, "audio").apply { mkdirs() }
        val targetFile = File(audioDir, "mic_${System.currentTimeMillis()}.wav")

        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(3200)

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf,
        )

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            onError("Microphone initialization failed")
            return
        }

        audioRecord = recorder
        _isRecording.value = true
        _recordingDurationMs.value = 0L

        recordJob = scope.launch(Dispatchers.IO) {
            var totalBytes = 0L
            val startTime = System.currentTimeMillis()
            try {
                FileOutputStream(targetFile).use { fos ->
                    // Placeholder 44-byte WAV header
                    fos.write(ByteArray(44))
                    val buffer = ByteArray(minBuf)
                    recorder.startRecording()
                    while (isActive && _isRecording.value) {
                        val read = recorder.read(buffer, 0, buffer.size)
                        if (read > 0) {
                            fos.write(buffer, 0, read)
                            totalBytes += read
                            _rmsLevel.value = computeNormalizedRms(buffer, read)
                            _recordingDurationMs.value = System.currentTimeMillis() - startTime
                        }
                    }
                }
                writeWavHeader(targetFile, totalBytes)
                onCompleted(targetFile)
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Audio capture error")
            } finally {
                runCatching {
                    recorder.stop()
                    recorder.release()
                }
                audioRecord = null
                _isRecording.value = false
                _rmsLevel.value = 0f
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startStreamingPcm(
        scope: CoroutineScope,
        onPcmChunk: (ByteArray) -> Unit,
        onError: (String) -> Unit,
    ) {
        stopCapture()
        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(2560)

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf,
        )

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            onError("Live microphone initialization failed")
            return
        }

        audioRecord = recorder
        _isStreaming.value = true

        recordJob = scope.launch(Dispatchers.IO) {
            try {
                val chunk = ByteArray(1280) // 40ms @ 16kHz 16-bit mono
                recorder.startRecording()
                while (isActive && _isStreaming.value) {
                    val read = recorder.read(chunk, 0, chunk.size)
                    if (read > 0) {
                        val payload = if (read == chunk.size) chunk.copyOf() else chunk.copyOf(read)
                        _rmsLevel.value = computeNormalizedRms(payload, read)
                        onPcmChunk(payload)
                    }
                }
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Live audio stream error")
            } finally {
                runCatching {
                    recorder.stop()
                    recorder.release()
                }
                audioRecord = null
                _isStreaming.value = false
                _rmsLevel.value = 0f
            }
        }
    }

    fun stopCapture() {
        _isRecording.value = false
        _isStreaming.value = false
        runCatching { audioRecord?.stop() }
        recordJob?.cancel()
        recordJob = null
        _rmsLevel.value = 0f
    }

    fun togglePlayWav(file: File) {
        if (_isPlayingPreview.value) {
            stopPlayback()
            return
        }
        runCatching {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    _isPlayingPreview.value = false
                }
                prepare()
                start()
            }
            _isPlayingPreview.value = true
        }.onFailure {
            _isPlayingPreview.value = false
        }
    }

    fun stopPlayback() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        _isPlayingPreview.value = false
    }

    fun release() {
        stopCapture()
        stopPlayback()
    }

    private fun computeNormalizedRms(bytes: ByteArray, length: Int): Float {
        var sum = 0.0
        var count = 0
        var i = 0
        while (i + 1 < length) {
            val sample = ((bytes[i + 1].toInt() shl 8) or (bytes[i].toInt() and 0xFF)).toShort()
            val normalized = sample / 32768.0
            sum += normalized * normalized
            count++
            i += 2
        }
        if (count == 0) return 0f
        val rms = sqrt(sum / count).toFloat()
        return (rms * 3.5f).coerceIn(0f, 1f)
    }

    private fun writeWavHeader(file: File, totalAudioLen: Long) {
        val totalDataLen = totalAudioLen + 36
        val byteRate = (SAMPLE_RATE * CHANNELS * BITS_PER_SAMPLE / 8).toLong()
        val header = ByteArray(44)
        header[0] = 'R'.code.toByte()
        header[1] = 'I'.code.toByte()
        header[2] = 'F'.code.toByte()
        header[3] = 'F'.code.toByte()
        header[4] = (totalDataLen and 0xff).toByte()
        header[5] = ((totalDataLen shr 8) and 0xff).toByte()
        header[6] = ((totalDataLen shr 16) and 0xff).toByte()
        header[7] = ((totalDataLen shr 24) and 0xff).toByte()
        header[8] = 'W'.code.toByte()
        header[9] = 'A'.code.toByte()
        header[10] = 'V'.code.toByte()
        header[11] = 'E'.code.toByte()
        header[12] = 'f'.code.toByte()
        header[13] = 'm'.code.toByte()
        header[14] = 't'.code.toByte()
        header[15] = ' '.code.toByte()
        header[16] = 16
        header[17] = 0
        header[18] = 0
        header[19] = 0
        header[20] = 1 // PCM
        header[21] = 0
        header[22] = CHANNELS.toByte()
        header[23] = 0
        header[24] = (SAMPLE_RATE and 0xff).toByte()
        header[25] = ((SAMPLE_RATE shr 8) and 0xff).toByte()
        header[26] = ((SAMPLE_RATE shr 16) and 0xff).toByte()
        header[27] = ((SAMPLE_RATE shr 24) and 0xff).toByte()
        header[28] = (byteRate and 0xff).toByte()
        header[29] = ((byteRate shr 8) and 0xff).toByte()
        header[30] = ((byteRate shr 16) and 0xff).toByte()
        header[31] = ((byteRate shr 24) and 0xff).toByte()
        header[32] = (CHANNELS * BITS_PER_SAMPLE / 8).toByte()
        header[33] = 0
        header[34] = BITS_PER_SAMPLE.toByte()
        header[35] = 0
        header[36] = 'd'.code.toByte()
        header[37] = 'a'.code.toByte()
        header[38] = 't'.code.toByte()
        header[39] = 'a'.code.toByte()
        header[40] = (totalAudioLen and 0xff).toByte()
        header[41] = ((totalAudioLen shr 8) and 0xff).toByte()
        header[42] = ((totalAudioLen shr 16) and 0xff).toByte()
        header[43] = ((totalAudioLen shr 24) and 0xff).toByte()

        RandomAccessFile(file, "rw").use { raf ->
            raf.seek(0)
            raf.write(header)
        }
    }
}
