package com.example.emulator

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed interface BridgeConnectionState {
    data object Disconnected : BridgeConnectionState
    data object Connecting : BridgeConnectionState
    data class Connected(val endpoint: String, val latencyMs: Long?) : BridgeConnectionState
    data class Error(val message: String) : BridgeConnectionState
}

class RemoteBridgeClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    private var webSocket: WebSocket? = null
    private var lastPingSentMs: Long = 0L

    private val _connectionState = MutableStateFlow<BridgeConnectionState>(BridgeConnectionState.Disconnected)
    val connectionState: StateFlow<BridgeConnectionState> = _connectionState.asStateFlow()

    private val _frameBitmap = MutableStateFlow<ImageBitmap?>(null)
    val frameBitmap: StateFlow<ImageBitmap?> = _frameBitmap.asStateFlow()

    private val _logs = MutableStateFlow<List<String>>(emptyList())
    val logs: StateFlow<List<String>> = _logs.asStateFlow()

    fun connect(url: String) {
        val trimmed = url.trim()
        if (!trimmed.startsWith("ws://") && !trimmed.startsWith("wss://")) {
            _connectionState.value = BridgeConnectionState.Error("WebSocket URL must start with ws:// or wss://")
            appendLog("ERROR: Invalid WebSocket scheme: $trimmed")
            return
        }
        disconnect()
        _connectionState.value = BridgeConnectionState.Connecting
        appendLog("Connecting to $trimmed ...")

        val request = try {
            Request.Builder().url(trimmed).build()
        } catch (e: Exception) {
            _connectionState.value = BridgeConnectionState.Error(e.message ?: "Invalid endpoint URL")
            appendLog("ERROR: ${e.message}")
            return
        }

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                _connectionState.value = BridgeConnectionState.Connected(trimmed, null)
                appendLog("Connected (HTTP ${response.code})")
                sendPing()
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                val raw = bytes.toByteArray()
                val bmp = BitmapFactory.decodeByteArray(raw, 0, raw.size)
                if (bmp != null) {
                    _frameBitmap.value = bmp.asImageBitmap()
                } else {
                    appendLog("RX binary (${raw.size} bytes)")
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleIncomingText(trimmed, text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                appendLog("Closing ($code): $reason")
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                _connectionState.value = BridgeConnectionState.Disconnected
                appendLog("Disconnected ($code)")
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                val msg = t.localizedMessage ?: "WebSocket connection failed"
                _connectionState.value = BridgeConnectionState.Error(msg)
                appendLog("FAIL: $msg")
            }
        })
    }

    private fun handleIncomingText(endpoint: String, text: String) {
        try {
            val json = JSONObject(text)
            when (json.optString("type")) {
                "frame" -> {
                    val b64 = json.optString("data")
                    if (b64.isNotEmpty()) {
                        val decoded = Base64.decode(b64, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(decoded, 0, decoded.size)?.let { bmp ->
                            _frameBitmap.value = bmp.asImageBitmap()
                        }
                    }
                }
                "pong" -> {
                    val rtt = (System.currentTimeMillis() - lastPingSentMs).coerceAtLeast(1L)
                    _connectionState.value = BridgeConnectionState.Connected(endpoint, rtt)
                    appendLog("PONG RTT: ${rtt}ms")
                }
                "shell_output", "log" -> {
                    appendLog(json.optString("message", text))
                }
                else -> appendLog("RX: ${text.take(200)}")
            }
        } catch (_: Exception) {
            appendLog("RX: ${text.take(200)}")
        }
    }

    fun sendPing() {
        lastPingSentMs = System.currentTimeMillis()
        val payload = JSONObject().apply {
            put("type", "ping")
            put("ts", lastPingSentMs)
        }.toString()
        webSocket?.send(payload)
    }

    fun sendTouch(xNorm: Float, yNorm: Float, action: String = "tap") {
        val payload = JSONObject().apply {
            put("type", "touch")
            put("action", action)
            put("x", xNorm.toDouble())
            put("y", yNorm.toDouble())
        }.toString()
        val sent = webSocket?.send(payload) ?: false
        if (sent) appendLog("TX touch($action @ ${"%.2f".format(xNorm)}, ${"%.2f".format(yNorm)})")
    }

    fun sendKeyEvent(keyCode: String) {
        val payload = JSONObject().apply {
            put("type", "key")
            put("keycode", keyCode)
        }.toString()
        val sent = webSocket?.send(payload) ?: false
        if (sent) appendLog("TX key($keyCode)")
    }

    fun sendShellCommand(command: String) {
        val payload = JSONObject().apply {
            put("type", "shell")
            put("command", command)
        }.toString()
        val sent = webSocket?.send(payload) ?: false
        if (sent) appendLog("TX shell: $command")
    }

    fun disconnect() {
        webSocket?.close(1000, "User disconnected")
        webSocket = null
        _connectionState.value = BridgeConnectionState.Disconnected
    }

    fun clearLogs() {
        _logs.value = emptyList()
    }

    private fun appendLog(entry: String) {
        _logs.value = (_logs.value + entry).takeLast(120)
    }
}
