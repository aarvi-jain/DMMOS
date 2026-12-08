package com.jev.agent.data.repository

import android.util.Base64
import com.jev.agent.data.api.JevApiService
import com.jev.agent.data.api.WebSocketManager
import com.jev.agent.data.models.*
import kotlinx.coroutines.flow.Flow

/**
 * Single source of truth for communicating with the Jev harness.
 * Handles both REST commands and WebSocket streaming.
 */
class JevRepository(
    private val apiService: JevApiService,
    private val webSocketManager: WebSocketManager
) {
    /** Stream of real-time messages from WebSocket */
    val wsMessages: Flow<WsMessage> = webSocketManager.messages
    val connectionState: Flow<WebSocketManager.ConnectionState> = webSocketManager.connectionState

    /** Connect WebSocket for streaming */
    fun connectWebSocket(serverUrl: String? = null) {
        if (serverUrl != null) {
            webSocketManager.connect(serverUrl)
        } else {
            webSocketManager.connect()
        }
    }

    fun disconnectWebSocket() {
        webSocketManager.disconnect()
    }

    /** Send a text command to the harness */
    suspend fun sendTextCommand(
        text: String,
        sessionId: String? = null,
        modelOverride: String? = null
    ): Result<HarnessResponse> {
        return try {
            val request = VoiceCommandRequest(
                text = text,
                sessionId = sessionId,
                modelOverride = modelOverride
            )
            val response = apiService.sendCommand(request)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Server error: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Send a voice command (raw audio bytes) to the harness */
    suspend fun sendVoiceCommand(
        audioBytes: ByteArray,
        sessionId: String? = null,
        modelOverride: String? = null
    ): Result<HarnessResponse> {
        return try {
            val audioBase64 = Base64.encodeToString(audioBytes, Base64.NO_WRAP)
            val request = VoiceCommandRequest(
                audioBase64 = audioBase64,
                sessionId = sessionId,
                modelOverride = modelOverride
            )
            val response = apiService.sendCommand(request)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Server error: ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Approve or reject an action that requires confirmation */
    suspend fun confirmAction(responseId: String, approved: Boolean): Result<HarnessResponse> {
        return try {
            val confirmation = ConfirmationAction(
                responseId = responseId,
                approved = approved
            )
            val response = apiService.confirmAction(confirmation)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Confirmation failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Send feedback for V2 learning */
    suspend fun sendFeedback(responseId: String, thumbsUp: Boolean, comment: String? = null): Result<Unit> {
        return try {
            val feedback = UserFeedback(
                responseId = responseId,
                thumbsUp = thumbsUp,
                comment = comment
            )
            val response = apiService.submitFeedback(feedback)
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                Result.failure(Exception("Feedback failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Check if the harness server is reachable */
    suspend fun healthCheck(): Result<ServerStatus> {
        return try {
            val response = apiService.healthCheck()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Health check failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Get response status (polling fallback when WebSocket is down) */
    suspend fun getResponseStatus(responseId: String): Result<HarnessResponse> {
        return try {
            val response = apiService.getResponseStatus(responseId)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Status check failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
