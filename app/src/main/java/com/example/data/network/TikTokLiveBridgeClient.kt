package com.example.data.network

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject

enum class TikTokEventType {
    COMMENT,
    GIFT,
    LIKE,
    FOLLOW,
}

data class TikTokLiveEvent(
    val id: String,
    val type: TikTokEventType,
    val nickname: String,
    val username: String,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
)

data class TikTokRelayStatus(
    val state: WsConnectionState = WsConnectionState.DISCONNECTED,
    val statusMessage: String = "Relay belum terhubung",
    val errorMessage: String? = null,
    val totalComments: Int = 0,
    val totalGifts: Int = 0,
)

class TikTokLiveBridgeClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    private var webSocket: WebSocket? = null

    private val _status = MutableStateFlow(TikTokRelayStatus())
    val status: StateFlow<TikTokRelayStatus> = _status.asStateFlow()

    private val _events = MutableSharedFlow<TikTokLiveEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<TikTokLiveEvent> = _events.asSharedFlow()

    fun connect(
        relayWsUrl: String,
        bearerToken: String = "",
        onLog: (level: String, endpoint: String, summary: String, detail: String) -> Unit,
    ) {
        disconnect()
        val url = relayWsUrl.trim()
        if (!url.startsWith("ws://", ignoreCase = true) && !url.startsWith("wss://", ignoreCase = true)) {
            _status.value = TikTokRelayStatus(
                state = WsConnectionState.ERROR,
                statusMessage = "URL tidak valid",
                errorMessage = "URL Relay TikTok harus diawali ws:// atau wss://",
            )
            return
        }

        _status.value = TikTokRelayStatus(
            state = WsConnectionState.CONNECTING,
            statusMessage = "Menghubungkan ke $url...",
        )

        val requestBuilder = Request.Builder().url(url)
        if (bearerToken.isNotBlank()) {
            requestBuilder.header("Authorization", "Bearer ${bearerToken.trim()}")
        }

        webSocket = client.newWebSocket(requestBuilder.build(), object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                _status.value = _status.value.copy(
                    state = WsConnectionState.CONNECTED,
                    statusMessage = "Terhubung ke stream komentar TikTok",
                    errorMessage = null,
                )
                onLog("WS", url, "TikTok Live relay connected", url)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                parseAndEmit(text)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                val msg = t.localizedMessage ?: "Gagal terhubung ke relay TikTok"
                _status.value = _status.value.copy(
                    state = WsConnectionState.ERROR,
                    statusMessage = "Terputus",
                    errorMessage = msg,
                )
                onLog("ERROR", url, "TikTok Live relay error", msg)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                _status.value = _status.value.copy(
                    state = WsConnectionState.DISCONNECTED,
                    statusMessage = reason.ifBlank { "Koneksi ditutup ($code)" },
                )
                onLog("WS", url, "TikTok Live relay closed ($code)", reason)
            }
        })
    }

    private fun parseAndEmit(rawText: String) {
        runCatching {
            val json = JSONObject(rawText)
            val eventName = json.optString("event", json.optString("type", "comment")).lowercase()
            val nickname = json.optString("user", json.optString("nickname", "Penonton"))
            val username = json.optString("username", json.optString("uniqueId", nickname))

            val parsedEvent: TikTokLiveEvent? = when (eventName) {
                "comment", "chat" -> {
                    val msg = json.optString("comment", json.optString("message", json.optString("text", "")))
                    if (msg.isNotBlank()) {
                        _status.value = _status.value.copy(totalComments = _status.value.totalComments + 1)
                        TikTokLiveEvent(
                            id = "${System.currentTimeMillis()}_${username.hashCode()}",
                            type = TikTokEventType.COMMENT,
                            nickname = nickname,
                            username = username,
                            content = msg,
                        )
                    } else null
                }
                "gift" -> {
                    val giftName = json.optString("giftName", json.optString("gift", "Gift"))
                    val count = json.optInt("repeatCount", 1)
                    _status.value = _status.value.copy(totalGifts = _status.value.totalGifts + 1)
                    TikTokLiveEvent(
                        id = "${System.currentTimeMillis()}_${username.hashCode()}_gift",
                        type = TikTokEventType.GIFT,
                        nickname = nickname,
                        username = username,
                        content = "Mengirim $giftName x$count",
                    )
                }
                "follow" -> {
                    TikTokLiveEvent(
                        id = "${System.currentTimeMillis()}_${username.hashCode()}_follow",
                        type = TikTokEventType.FOLLOW,
                        nickname = nickname,
                        username = username,
                        content = "Baru saja mengikuti live!",
                    )
                }
                else -> null
            }

            if (parsedEvent != null) {
                _events.tryEmit(parsedEvent)
            }
        }
    }

    fun disconnect() {
        runCatching { webSocket?.close(1000, "Client disconnected") }
        webSocket = null
        _status.value = TikTokRelayStatus(
            state = WsConnectionState.DISCONNECTED,
            statusMessage = "Relay belum terhubung",
        )
    }
}
