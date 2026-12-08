package com.jev.agent.data.api

import com.jev.agent.BuildConfig
import com.jev.agent.data.models.WsMessage
import com.jev.agent.data.models.WsMessageType
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.serialization.json.Json
import okhttp3.*
import java.util.concurrent.TimeUnit

/**
 * Manages a persistent WebSocket connection to the Jev harness
 * for real-time streaming of model responses, tool call updates,
 * and confirmation requests.
 */
class WebSocketManager(
    private val json: Json = NetworkModule.getJson()
) {
    private var webSocket: WebSocket? = null
    private val client = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS) // No timeout for WebSocket
        .pingInterval(30, TimeUnit.SECONDS)
        .build()

    private val _messages = Channel<WsMessage>(Channel.BUFFERED)
    val messages: Flow<WsMessage> = _messages.receiveAsFlow()

    private val _connectionState = Channel<ConnectionState>(Channel.CONFLATED)
    val connectionState: Flow<ConnectionState> = _connectionState.receiveAsFlow()

    enum class ConnectionState {
        CONNECTING, CONNECTED, DISCONNECTED, ERROR
    }

    fun connect(serverUrl: String = BuildConfig.JEV_WS_URL) {
        disconnect()
        _connectionState.trySend(ConnectionState.CONNECTING)

        val request = Request.Builder()
            .url(serverUrl)
            .addHeader("X-Client", "jev-android/1.0")
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                _connectionState.trySend(ConnectionState.CONNECTED)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val message = json.decodeFromString<WsMessage>(text)
                    _messages.trySend(message)
                } catch (e: Exception) {
                    // If it's not a structured message, wrap it as a token
                    _messages.trySend(
                        WsMessage(type = WsMessageType.TOKEN, data = text)
                    )
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                _connectionState.trySend(ConnectionState.DISCONNECTED)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                _connectionState.trySend(ConnectionState.ERROR)
                // Auto-reconnect after 3 seconds
                Thread.sleep(3000)
                connect(serverUrl)
            }
        })
    }

    fun send(text: String) {
        webSocket?.send(text)
    }

    fun disconnect() {
        webSocket?.close(1000, "Client closing")
        webSocket = null
    }
}
