package com.jev.agent.data.api

import com.jev.agent.data.models.*
import retrofit2.Response
import retrofit2.http.*

/** REST API interface for the Jev harness backend */
interface JevApiService {

    /** Send a voice command (audio or text) to the harness */
    @POST("/api/v1/command")
    suspend fun sendCommand(@Body request: VoiceCommandRequest): Response<HarnessResponse>

    /** Confirm or reject an irreversible action */
    @POST("/api/v1/confirm")
    suspend fun confirmAction(@Body confirmation: ConfirmationAction): Response<HarnessResponse>

    /** Submit user feedback (thumbs up/down) for V2 learning */
    @POST("/api/v1/feedback")
    suspend fun submitFeedback(@Body feedback: UserFeedback): Response<Unit>

    /** Get status of a specific response */
    @GET("/api/v1/status/{responseId}")
    suspend fun getResponseStatus(@Path("responseId") responseId: String): Response<HarnessResponse>

    /** Health check — verify server is reachable */
    @GET("/api/v1/health")
    suspend fun healthCheck(): Response<ServerStatus>

    /** Get conversation history */
    @GET("/api/v1/history")
    suspend fun getHistory(
        @Query("user_id") userId: String = "default",
        @Query("limit") limit: Int = 50
    ): Response<List<HarnessResponse>>

    /** Override the model for next request */
    @POST("/api/v1/model")
    suspend fun setModelOverride(@Body body: Map<String, String>): Response<Unit>
}
