package com.jev.agent.data.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Voice command request sent to the harness */
@Serializable
data class VoiceCommandRequest(
    @SerialName("audio_base64") val audioBase64: String? = null,
    @SerialName("text") val text: String? = null,
    @SerialName("user_id") val userId: String = "default",
    @SerialName("session_id") val sessionId: String? = null,
    @SerialName("model_override") val modelOverride: String? = null
)

/** Jev's routing verdict */
@Serializable
data class JevVerdict(
    val domain: String = "chat",
    val complexity: String = "low",
    @SerialName("needs_tools") val needsTools: List<String> = emptyList(),
    val sensitivity: String = "normal",
    val latency: String = "normal",
    val confidence: Double = 0.0
)

/** Response from the harness */
@Serializable
data class HarnessResponse(
    val id: String,
    val status: ResponseStatus = ResponseStatus.PENDING,
    val text: String? = null,
    @SerialName("model_used") val modelUsed: String? = null,
    val verdict: JevVerdict? = null,
    @SerialName("requires_confirmation") val requiresConfirmation: Boolean = false,
    @SerialName("confirmation_details") val confirmationDetails: ConfirmationDetails? = null,
    @SerialName("tool_calls") val toolCalls: List<ToolCall> = emptyList(),
    val cost: Double? = null,
    @SerialName("latency_ms") val latencyMs: Long? = null,
    val error: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
enum class ResponseStatus {
    @SerialName("pending") PENDING,
    @SerialName("processing") PROCESSING,
    @SerialName("awaiting_confirmation") AWAITING_CONFIRMATION,
    @SerialName("completed") COMPLETED,
    @SerialName("error") ERROR
}

/** Details for irreversible actions that need user confirmation */
@Serializable
data class ConfirmationDetails(
    val action: String,
    val description: String,
    val recipient: String? = null,
    @SerialName("draft_text") val draftText: String? = null,
    @SerialName("calendar_event") val calendarEvent: String? = null
)

/** A tool call made by the harness */
@Serializable
data class ToolCall(
    val tool: String,
    val status: String,
    val result: String? = null
)

/** Confirmation action from user */
@Serializable
data class ConfirmationAction(
    @SerialName("response_id") val responseId: String,
    val approved: Boolean,
    @SerialName("user_id") val userId: String = "default"
)

/** Feedback from user (thumbs up/down for V2 learning) */
@Serializable
data class UserFeedback(
    @SerialName("response_id") val responseId: String,
    @SerialName("thumbs_up") val thumbsUp: Boolean,
    @SerialName("user_id") val userId: String = "default",
    val comment: String? = null
)

/** Server health/status check */
@Serializable
data class ServerStatus(
    val status: String,
    val version: String? = null,
    @SerialName("active_models") val activeModels: List<String> = emptyList(),
    @SerialName("uptime_seconds") val uptimeSeconds: Long? = null
)

/** WebSocket message types for streaming */
@Serializable
data class WsMessage(
    val type: WsMessageType,
    val data: String? = null,
    @SerialName("response_id") val responseId: String? = null
)

@Serializable
enum class WsMessageType {
    @SerialName("transcript") TRANSCRIPT,
    @SerialName("thinking") THINKING,
    @SerialName("token") TOKEN,
    @SerialName("tool_call") TOOL_CALL,
    @SerialName("confirmation") CONFIRMATION,
    @SerialName("complete") COMPLETE,
    @SerialName("error") ERROR,
    @SerialName("heartbeat") HEARTBEAT
}

/** Chat message for the UI */
data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val role: MessageRole,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val modelUsed: String? = null,
    val verdict: JevVerdict? = null,
    val toolCalls: List<ToolCall> = emptyList(),
    val requiresConfirmation: Boolean = false,
    val confirmationDetails: ConfirmationDetails? = null,
    val responseId: String? = null,
    val isStreaming: Boolean = false,
    val cost: Double? = null,
    val feedbackGiven: Boolean? = null // null = no feedback, true = thumbs up, false = thumbs down
)

enum class MessageRole {
    USER, ASSISTANT, SYSTEM
}
