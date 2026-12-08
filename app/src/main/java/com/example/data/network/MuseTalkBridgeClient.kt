package com.example.data.network

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.example.data.local.BridgeConfig
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import org.json.JSONArray
import org.json.JSONObject

class MuseTalkBridgeClient(private val context: Context) {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    private fun Request.Builder.applyAuth(config: BridgeConfig): Request.Builder {
        val token = config.authToken.trim()
        if (token.isNotEmpty()) {
            header("Authorization", "Bearer $token")
        }
        return this
    }

    suspend fun checkHealth(
        config: BridgeConfig,
        onLog: suspend (level: String, endpoint: String, statusCode: Int?, latencyMs: Long?, summary: String, detail: String) -> Unit,
    ): HealthStatus = withContext(Dispatchers.IO) {
        val url = config.buildHttpUrl(config.healthPath)
        val start = System.currentTimeMillis()
        try {
            val request = Request.Builder()
                .url(url)
                .applyAuth(config)
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val latency = System.currentTimeMillis() - start
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val err = "HTTP ${response.code} ${response.message}"
                    onLog("ERROR", url, response.code, latency, "Health check failed: $err", body.take(500))
                    return@withContext HealthStatus(
                        reachable = false,
                        status = "HTTP ${response.code}",
                        latencyMs = latency,
                        rawPayload = body,
                        errorMessage = err,
                    )
                }

                var status = "online"
                var model: String? = "MuseTalk"
                var gpuName: String? = null
                var vramUsed: Int? = null
                var vramTotal: Int? = null

                runCatching {
                    val json = JSONObject(body)
                    status = json.optString("status", status)
                    model = json.optString("model", model ?: "MuseTalk")
                    gpuName = json.optString("gpu", json.optString("device", "")).ifBlank { null }
                    if (json.has("vram_used_mb")) vramUsed = json.optInt("vram_used_mb")
                    if (json.has("vram_total_mb")) vramTotal = json.optInt("vram_total_mb")
                }

                onLog("HTTP", url, response.code, latency, "Bridge healthy ($status)", body.take(400))
                HealthStatus(
                    reachable = true,
                    status = status,
                    model = model,
                    gpuName = gpuName,
                    vramUsedMb = vramUsed,
                    vramTotalMb = vramTotal,
                    latencyMs = latency,
                    rawPayload = body,
                )
            }
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - start
            val message = e.localizedMessage ?: e.javaClass.simpleName
            onLog("ERROR", url, null, latency, "Health check unreachable", message)
            HealthStatus(
                reachable = false,
                status = "Offline",
                latencyMs = latency,
                errorMessage = message,
            )
        }
    }

    suspend fun fetchAvatars(
        config: BridgeConfig,
        onLog: suspend (level: String, endpoint: String, statusCode: Int?, latencyMs: Long?, summary: String, detail: String) -> Unit,
    ): Result<List<RemoteAvatar>> = withContext(Dispatchers.IO) {
        val url = config.buildHttpUrl(config.avatarsPath)
        val start = System.currentTimeMillis()
        try {
            val request = Request.Builder()
                .url(url)
                .applyAuth(config)
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val latency = System.currentTimeMillis() - start
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = "HTTP ${response.code}: ${body.take(200)}"
                    onLog("ERROR", url, response.code, latency, "Failed to fetch server avatars", msg)
                    return@withContext Result.failure(IllegalStateException(msg))
                }

                val avatars = parseAvatarsPayload(body, config)
                onLog("HTTP", url, response.code, latency, "Loaded ${avatars.size} server avatars", body.take(300))
                Result.success(avatars)
            }
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - start
            val msg = e.localizedMessage ?: "Network error"
            onLog("ERROR", url, null, latency, "Failed to fetch server avatars", msg)
            Result.failure(e)
        }
    }

    private fun parseAvatarsPayload(body: String, config: BridgeConfig): List<RemoteAvatar> {
        val trimmed = body.trim()
        if (trimmed.isEmpty()) return emptyList()
        val array: JSONArray = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> {
                val obj = JSONObject(trimmed)
                obj.optJSONArray("avatars")
                    ?: obj.optJSONArray("items")
                    ?: obj.optJSONArray("data")
                    ?: JSONArray()
            }
            else -> JSONArray()
        }

        val list = mutableListOf<RemoteAvatar>()
        for (i in 0 until array.length()) {
            when (val item = array.get(i)) {
                is String -> list.add(RemoteAvatar(id = item, name = item))
                is JSONObject -> {
                    val id = item.optString("id", item.optString("avatar_id", "avatar_$i"))
                    val name = item.optString("name", id)
                    val rawThumb = item.optString("thumbnail_url", item.optString("thumbnail", "")).ifBlank { null }
                    val resolvedThumb = rawThumb?.let {
                        if (it.startsWith("http")) it else config.buildHttpUrl(it)
                    }
                    val fps = if (item.has("fps")) item.optInt("fps") else null
                    list.add(RemoteAvatar(id = id, name = name, thumbnailUrl = resolvedThumb, defaultFps = fps))
                }
            }
        }
        return list
    }

    suspend fun synthesizeBatch(
        config: BridgeConfig,
        avatarUri: Uri?,
        remoteAvatarId: String?,
        audioFile: File?,
        audioUri: Uri?,
        ttsText: String?,
        params: InferenceParams,
        onStageUpdate: suspend (String) -> Unit,
        onLog: suspend (level: String, endpoint: String, statusCode: Int?, latencyMs: Long?, summary: String, detail: String) -> Unit,
    ): SynthesizeOutcome = withContext(Dispatchers.IO) {
        val url = config.buildHttpUrl(config.synthesizePath)
        val start = System.currentTimeMillis()
        val tempFiles = mutableListOf<File>()

        try {
            onStageUpdate("UPLOADING")
            val multipart = MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("fps", params.fps.toString())
                .addFormDataPart("bbox_shift", params.bboxShift.toString())
                .addFormDataPart("batch_size", params.batchSize.toString())
                .addFormDataPart("extra_margin", params.extraMargin.toString())
                .addFormDataPart("parsing_mode", params.parsingMode)

            if (avatarUri != null) {
                val (file, name, mime) = copyUriToTempFile(avatarUri, "avatar")
                tempFiles.add(file)
                multipart.addFormDataPart("avatar", name, file.asRequestBody(mime.toMediaTypeOrNull()))
            } else if (!remoteAvatarId.isNullOrBlank()) {
                multipart.addFormDataPart("avatar_id", remoteAvatarId)
            }

            if (audioFile != null && audioFile.exists()) {
                multipart.addFormDataPart(
                    "audio",
                    audioFile.name,
                    audioFile.asRequestBody("audio/wav".toMediaTypeOrNull()),
                )
            } else if (audioUri != null) {
                val (file, name, mime) = copyUriToTempFile(audioUri, "audio")
                tempFiles.add(file)
                multipart.addFormDataPart("audio", name, file.asRequestBody(mime.toMediaTypeOrNull()))
            } else if (!ttsText.isNullOrBlank()) {
                multipart.addFormDataPart("tts_text", ttsText.trim())
            }

            val request = Request.Builder()
                .url(url)
                .applyAuth(config)
                .post(multipart.build())
                .build()

            client.newCall(request).execute().use { response ->
                val contentType = response.header("Content-Type").orEmpty()
                if (!response.isSuccessful) {
                    val errBody = response.body?.string().orEmpty()
                    val latency = System.currentTimeMillis() - start
                    val err = "HTTP ${response.code}: ${errBody.ifBlank { response.message }.take(240)}"
                    onLog("ERROR", url, response.code, latency, "Synthesis failed", err)
                    return@withContext SynthesizeOutcome(success = false, latencyMs = latency, errorMessage = err)
                }

                if (contentType.startsWith("video/") || contentType.contains("octet-stream")) {
                    val savedFile = saveResponseBodyToRenderFile(response)
                    val latency = System.currentTimeMillis() - start
                    onLog("HTTP", url, response.code, latency, "Synthesized video downloaded (${savedFile.length() / 1024} KB)", savedFile.name)
                    return@withContext SynthesizeOutcome(
                        success = true,
                        localVideoPath = savedFile.absolutePath,
                        latencyMs = latency,
                    )
                }

                val jsonStr = response.body?.string().orEmpty()
                val json = JSONObject(jsonStr)
                val remoteJobId = json.optString("job_id", json.optString("jobId", json.optString("id", ""))).ifBlank { null }
                val immediateVideoUrl = json.optString(
                    "video_url",
                    json.optString("download_url", json.optString("output_url", "")),
                ).ifBlank { null }

                if (immediateVideoUrl != null) {
                    onStageUpdate("PROCESSING")
                    val resolvedVideoUrl = if (immediateVideoUrl.startsWith("http")) immediateVideoUrl else config.buildHttpUrl(immediateVideoUrl)
                    val videoFile = downloadVideo(resolvedVideoUrl, config)
                    val latency = System.currentTimeMillis() - start
                    onLog("HTTP", resolvedVideoUrl, 200, latency, "Downloaded synthesized video", videoFile.name)
                    return@withContext SynthesizeOutcome(
                        success = true,
                        remoteJobId = remoteJobId,
                        localVideoPath = videoFile.absolutePath,
                        latencyMs = latency,
                    )
                }

                if (remoteJobId != null) {
                    onStageUpdate("PROCESSING")
                    onLog("HTTP", url, response.code, System.currentTimeMillis() - start, "Queued remote job $remoteJobId", jsonStr.take(300))
                    return@withContext pollAndDownloadJob(config, remoteJobId, start, onLog)
                }

                val latency = System.currentTimeMillis() - start
                val msg = "Unexpected response from bridge: ${jsonStr.take(200)}"
                onLog("ERROR", url, response.code, latency, "Missing video_url or job_id in response", msg)
                SynthesizeOutcome(success = false, latencyMs = latency, errorMessage = msg)
            }
        } catch (e: Exception) {
            val latency = System.currentTimeMillis() - start
            val msg = e.localizedMessage ?: e.javaClass.simpleName
            onLog("ERROR", url, null, latency, "Synthesis request error", msg)
            SynthesizeOutcome(success = false, latencyMs = latency, errorMessage = msg)
        } finally {
            tempFiles.forEach { runCatching { it.delete() } }
        }
    }

    private suspend fun pollAndDownloadJob(
        config: BridgeConfig,
        remoteJobId: String,
        startTime: Long,
        onLog: suspend (level: String, endpoint: String, statusCode: Int?, latencyMs: Long?, summary: String, detail: String) -> Unit,
    ): SynthesizeOutcome {
        val statusPath = config.jobStatusPath.replace("{job_id}", remoteJobId)
        val pollUrl = config.buildHttpUrl(statusPath)
        repeat(60) {
            delay(1500)
            val req = Request.Builder().url(pollUrl).applyAuth(config).get().build()
            client.newCall(req).execute().use { res ->
                val body = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    val latency = System.currentTimeMillis() - startTime
                    val err = "Job poll HTTP ${res.code}: ${body.take(180)}"
                    onLog("ERROR", pollUrl, res.code, latency, "Job poll error", err)
                    return SynthesizeOutcome(success = false, remoteJobId = remoteJobId, latencyMs = latency, errorMessage = err)
                }
                val json = JSONObject(body)
                val status = json.optString("status", "").lowercase()
                if (status in listOf("completed", "done", "succeeded", "success")) {
                    val vUrl = json.optString("video_url", json.optString("download_url", json.optString("output_url", "")))
                    if (vUrl.isNotBlank()) {
                        val resolved = if (vUrl.startsWith("http")) vUrl else config.buildHttpUrl(vUrl)
                        val saved = downloadVideo(resolved, config)
                        val latency = System.currentTimeMillis() - startTime
                        onLog("HTTP", resolved, 200, latency, "Job $remoteJobId completed", saved.name)
                        return SynthesizeOutcome(
                            success = true,
                            remoteJobId = remoteJobId,
                            localVideoPath = saved.absolutePath,
                            latencyMs = latency,
                        )
                    }
                } else if (status in listOf("failed", "error")) {
                    val latency = System.currentTimeMillis() - startTime
                    val errMsg = json.optString("error", json.optString("message", "Server reported job failure"))
                    onLog("ERROR", pollUrl, res.code, latency, "Job $remoteJobId failed", errMsg)
                    return SynthesizeOutcome(success = false, remoteJobId = remoteJobId, latencyMs = latency, errorMessage = errMsg)
                }
            }
        }
        val latency = System.currentTimeMillis() - startTime
        val timeoutErr = "Job $remoteJobId timed out after 90s"
        onLog("ERROR", pollUrl, null, latency, "Job poll timed out", timeoutErr)
        return SynthesizeOutcome(success = false, remoteJobId = remoteJobId, latencyMs = latency, errorMessage = timeoutErr)
    }

    private fun downloadVideo(url: String, config: BridgeConfig): File {
        val request = Request.Builder().url(url).applyAuth(config).get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Video download HTTP ${response.code}")
            }
            return saveResponseBodyToRenderFile(response)
        }
    }

    private fun saveResponseBodyToRenderFile(response: Response): File {
        val rendersDir = File(context.filesDir, "renders").apply { mkdirs() }
        val outFile = File(rendersDir, "musetalk_${System.currentTimeMillis()}.mp4")
        val bodyStream = response.body?.byteStream()
            ?: throw IllegalStateException("Empty response body")
        bodyStream.use { input ->
            FileOutputStream(outFile).use { output ->
                input.copyTo(output)
            }
        }
        return outFile
    }

    private fun copyUriToTempFile(uri: Uri, prefix: String): Triple<File, String, String> {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: if (prefix == "avatar") "image/jpeg" else "audio/wav"
        var fileName = "${prefix}_${System.currentTimeMillis()}"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val queried = cursor.getString(idx)
                    if (!queried.isNullOrBlank()) fileName = queried
                }
            }
        }
        val tempFile = File(context.cacheDir, "upload_${System.currentTimeMillis()}_$fileName")
        resolver.openInputStream(uri)?.use { input ->
            FileOutputStream(tempFile).use { output ->
                input.copyTo(output)
            }
        } ?: throw IllegalStateException("Unable to read selected file")
        return Triple(tempFile, fileName, mime)
    }

    fun openLiveSession(): WebSocketBridgeSession = WebSocketBridgeSession(client)
}

class WebSocketBridgeSession(private val client: OkHttpClient) {
    private var webSocket: WebSocket? = null

    private val _telemetry = MutableStateFlow(LiveStreamTelemetry())
    val telemetry: StateFlow<LiveStreamTelemetry> = _telemetry.asStateFlow()

    private val _latestFrame = MutableStateFlow<Bitmap?>(null)
    val latestFrame: StateFlow<Bitmap?> = _latestFrame.asStateFlow()

    private var lastFrameTimestamp = 0L

    fun connect(
        config: BridgeConfig,
        avatarId: String,
        params: InferenceParams,
        onLog: (level: String, endpoint: String, summary: String, detail: String) -> Unit,
    ) {
        disconnect()
        val wsUrl = config.buildWebSocketUrl()
        _telemetry.value = LiveStreamTelemetry(
            state = WsConnectionState.CONNECTING,
            statusMessage = "Connecting to $wsUrl",
        )

        val requestBuilder = Request.Builder().url(wsUrl)
        if (config.authToken.isNotBlank()) {
            requestBuilder.header("Authorization", "Bearer ${config.authToken.trim()}")
        }

        webSocket = client.newWebSocket(requestBuilder.build(), object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val startPayload = JSONObject().apply {
                    put("type", "start_session")
                    put("avatar_id", avatarId.ifBlank { "default" })
                    put("fps", params.fps)
                    put("bbox_shift", params.bboxShift)
                    put("extra_margin", params.extraMargin)
                    put("parsing_mode", params.parsingMode)
                    put("sample_rate", 16000)
                    put("channels", 1)
                    put("encoding", "pcm_s16le")
                }
                webSocket.send(startPayload.toString())
                _telemetry.value = _telemetry.value.copy(
                    state = WsConnectionState.CONNECTED,
                    statusMessage = "Streaming live ($avatarId @ ${params.fps}fps)",
                    errorMessage = null,
                )
                onLog("WS", wsUrl, "WebSocket connected", startPayload.toString())
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                val data = bytes.toByteArray()
                val bitmap = BitmapFactory.decodeByteArray(data, 0, data.size)
                if (bitmap != null) {
                    updateFrame(bitmap, null)
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching {
                    val json = JSONObject(text)
                    val type = json.optString("type", "")
                    val b64 = json.optString("frame_base64", json.optString("frame", json.optString("image", "")))
                    if (b64.isNotBlank()) {
                        val cleanB64 = b64.substringAfter("base64,", b64)
                        val decoded = Base64.decode(cleanB64, Base64.DEFAULT)
                        val bitmap = BitmapFactory.decodeByteArray(decoded, 0, decoded.size)
                        val latency = if (json.has("latency_ms")) json.optLong("latency_ms") else null
                        if (bitmap != null) {
                            updateFrame(bitmap, latency)
                        }
                    } else if (type == "error") {
                        val err = json.optString("message", text)
                        _telemetry.value = _telemetry.value.copy(
                            statusMessage = "Bridge warning",
                            errorMessage = err,
                        )
                        onLog("ERROR", wsUrl, "WS server error", err)
                    } else if (json.has("status") || json.has("message")) {
                        val msg = json.optString("message", json.optString("status"))
                        _telemetry.value = _telemetry.value.copy(statusMessage = msg)
                    }
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                val msg = t.localizedMessage ?: "WebSocket connection failed"
                _telemetry.value = _telemetry.value.copy(
                    state = WsConnectionState.ERROR,
                    statusMessage = "Disconnected",
                    errorMessage = msg,
                )
                onLog("ERROR", wsUrl, "WebSocket failure", msg)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                _telemetry.value = _telemetry.value.copy(
                    state = WsConnectionState.DISCONNECTED,
                    statusMessage = reason.ifBlank { "Closed ($code)" },
                )
                onLog("WS", wsUrl, "WebSocket closed ($code)", reason)
            }
        })
    }

    private fun updateFrame(bitmap: Bitmap, reportedLatencyMs: Long?) {
        val now = System.currentTimeMillis()
        val delta = if (lastFrameTimestamp > 0L) (now - lastFrameTimestamp).coerceAtLeast(1L) else 40L
        lastFrameTimestamp = now
        val computedFps = (1000f / delta).coerceIn(0f, 120f)
        _latestFrame.value = bitmap
        val current = _telemetry.value
        _telemetry.value = current.copy(
            framesReceived = current.framesReceived + 1,
            serverFps = if (current.framesReceived == 0) computedFps else (current.serverFps * 0.7f + computedFps * 0.3f),
            latencyMs = reportedLatencyMs ?: delta,
        )
    }

    fun sendPcmChunk(pcmBytes: ByteArray): Boolean {
        val ws = webSocket ?: return false
        val sent = ws.send(pcmBytes.toByteString(0, pcmBytes.size))
        if (sent) {
            val current = _telemetry.value
            _telemetry.value = current.copy(bytesSent = current.bytesSent + pcmBytes.size)
        }
        return sent
    }

    fun sendTtsPrompt(text: String): Boolean {
        val ws = webSocket ?: return false
        val payload = JSONObject().apply {
            put("type", "tts_prompt")
            put("text", text)
        }
        return ws.send(payload.toString())
    }

    fun disconnect() {
        runCatching {
            webSocket?.send(JSONObject().put("type", "stop_session").toString())
            webSocket?.close(1000, "Client closed session")
        }
        webSocket = null
        lastFrameTimestamp = 0L
        _telemetry.value = LiveStreamTelemetry(state = WsConnectionState.DISCONNECTED, statusMessage = "Idle")
    }
}
