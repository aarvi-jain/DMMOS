package com.jev.agent.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jev.agent.data.api.NetworkModule
import com.jev.agent.data.api.WebSocketManager
import com.jev.agent.data.models.*
import com.jev.agent.data.repository.JevRepository
import com.jev.agent.service.AudioRecorder
import com.jev.agent.service.SettingsManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

class ChatViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "ChatViewModel"
    }

    private val settingsManager = SettingsManager(application)
    val audioRecorder = AudioRecorder(application)
    private val webSocketManager = WebSocketManager()

    private var repository: JevRepository = JevRepository(
        apiService = NetworkModule.createApiService(),
        webSocketManager = webSocketManager
    )

    private val sessionId = UUID.randomUUID().toString()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _connectionStatus = MutableStateFlow(WebSocketManager.ConnectionState.DISCONNECTED)
    val connectionStatus: StateFlow<WebSocketManager.ConnectionState> = _connectionStatus.asStateFlow()

    private val _serverReachable = MutableStateFlow<Boolean?>(null)
    val serverReachable: StateFlow<Boolean?> = _serverReachable.asStateFlow()

    private val _currentStreamText = MutableStateFlow("")
    val currentStreamText: StateFlow<String> = _currentStreamText.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    val showRoutingInfo = settingsManager.showRoutingInfo.stateIn(
        viewModelScope, SharingStarted.Lazily, true
    )
    val serverUrl = settingsManager.serverUrl.stateIn(
        viewModelScope, SharingStarted.Lazily, "http://172.22.65.220:8080"
    )
    val wsUrl = settingsManager.wsUrl.stateIn(
        viewModelScope, SharingStarted.Lazily, "ws://172.22.65.220:8080/ws"
    )
    val modelOverride = settingsManager.modelOverride.stateIn(
        viewModelScope, SharingStarted.Lazily, null
    )
    val autoSendVoice = settingsManager.autoSendVoice.stateIn(
        viewModelScope, SharingStarted.Lazily, true
    )

    init {
        viewModelScope.launch {
            settingsManager.serverUrl.collect { url ->
                try {
                    repository = JevRepository(
                        apiService = NetworkModule.createApiService(url),
                        webSocketManager = webSocketManager
                    )
                    checkServerHealth()
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to connect to $url", e)
                }
            }
        }

        viewModelScope.launch {
            repository.wsMessages.collect { wsMessage ->
                handleWsMessage(wsMessage)
            }
        }

        viewModelScope.launch {
            repository.connectionState.collect { state ->
                _connectionStatus.value = state
            }
        }

        viewModelScope.launch {
            settingsManager.wsUrl.collect { wsUri ->
                repository.connectWebSocket(wsUri)
            }
        }

        _messages.value = listOf(
            ChatMessage(
                role = MessageRole.SYSTEM,
                content = "Jev Multi-Model Agent ready.\nTap and hold the mic button to speak, or type below. Routing runs across your configured models automatically."
            )
        )
    }

    private fun handleWsMessage(msg: WsMessage) {
        when (msg.type) {
            WsMessageType.TRANSCRIPT -> {
                msg.data?.let { text ->
                    addMessage(ChatMessage(role = MessageRole.USER, content = text))
                }
            }
            WsMessageType.THINKING -> {
                _currentStreamText.value = "🤔 Routing & reasoning..."
            }
            WsMessageType.TOKEN -> {
                msg.data?.let { token ->
                    _currentStreamText.value += token
                }
            }
            WsMessageType.TOOL_CALL -> {
                msg.data?.let { tool ->
                    _currentStreamText.value += "\n🔧 Tool: $tool"
                }
            }
            WsMessageType.CONFIRMATION -> {
                _isProcessing.value = false
            }
            WsMessageType.COMPLETE -> {
                val streamedText = _currentStreamText.value
                if (streamedText.isNotBlank()) {
                    addMessage(
                        ChatMessage(
                            role = MessageRole.ASSISTANT,
                            content = streamedText,
                            responseId = msg.responseId
                        )
                    )
                }
                _currentStreamText.value = ""
                _isProcessing.value = false
            }
            WsMessageType.ERROR -> {
                _error.value = msg.data ?: "Unknown error"
                _isProcessing.value = false
                _currentStreamText.value = ""
            }
            WsMessageType.HEARTBEAT -> {}
        }
    }

    fun sendTextCommand(text: String) {
        if (text.isBlank()) return

        addMessage(ChatMessage(role = MessageRole.USER, content = text))
        _isProcessing.value = true
        _error.value = null

        viewModelScope.launch {
            val result = repository.sendTextCommand(
                text = text,
                sessionId = sessionId,
                modelOverride = modelOverride.value
            )
            handleCommandResult(result)
        }
    }

    fun startVoiceRecording(): Boolean {
        return audioRecorder.startRecording()
    }

    fun stopVoiceAndSend() {
        val audioBytes = audioRecorder.stopRecording() ?: run {
            _error.value = "No audio recorded"
            return
        }

        addMessage(ChatMessage(role = MessageRole.USER, content = "🎤 [Voice Command Captured]"))
        _isProcessing.value = true
        _error.value = null

        viewModelScope.launch {
            val result = repository.sendVoiceCommand(
                audioBytes = audioBytes,
                sessionId = sessionId,
                modelOverride = modelOverride.value
            )
            handleCommandResult(result)
        }
    }

    private fun handleCommandResult(result: Result<HarnessResponse>) {
        result.fold(
            onSuccess = { response ->
                when (response.status) {
                    ResponseStatus.COMPLETED -> {
                        addMessage(
                            ChatMessage(
                                role = MessageRole.ASSISTANT,
                                content = response.text ?: "Task finished.",
                                modelUsed = response.modelUsed,
                                verdict = response.verdict,
                                toolCalls = response.toolCalls,
                                responseId = response.id,
                                cost = response.cost
                            )
                        )
                        _isProcessing.value = false
                    }
                    ResponseStatus.AWAITING_CONFIRMATION -> {
                        addMessage(
                            ChatMessage(
                                role = MessageRole.ASSISTANT,
                                content = response.text ?: "Approval required before proceeding.",
                                modelUsed = response.modelUsed,
                                verdict = response.verdict,
                                toolCalls = response.toolCalls,
                                requiresConfirmation = true,
                                confirmationDetails = response.confirmationDetails,
                                responseId = response.id
                            )
                        )
                        _isProcessing.value = false
                    }
                    ResponseStatus.PROCESSING, ResponseStatus.PENDING -> {
                        addMessage(
                            ChatMessage(
                                role = MessageRole.SYSTEM,
                                content = "⚡ Running agent loop..."
                            )
                        )
                    }
                    ResponseStatus.ERROR -> {
                        _error.value = response.error ?: "Operation error"
                        addMessage(
                            ChatMessage(
                                role = MessageRole.SYSTEM,
                                content = "❌ Error: ${response.error ?: "Failed"}"
                            )
                        )
                        _isProcessing.value = false
                    }
                }
            },
            onFailure = { exception ->
                _error.value = exception.message
                addMessage(
                    ChatMessage(
                        role = MessageRole.SYSTEM,
                        content = "⚠️ Connect error: ${exception.message ?: "Server unreachable"}"
                    )
                )
                _isProcessing.value = false
            }
        )
    }

    fun handleConfirmation(responseId: String, approved: Boolean) {
        _isProcessing.value = true
        viewModelScope.launch {
            val result = repository.confirmAction(responseId, approved)
            result.fold(
                onSuccess = { response ->
                    addMessage(
                        ChatMessage(
                            role = MessageRole.SYSTEM,
                            content = if (approved) "✅ Approved action executed" else "🚫 Action canceled by user"
                        )
                    )
                    if (response.text != null) {
                        addMessage(
                            ChatMessage(
                                role = MessageRole.ASSISTANT,
                                content = response.text,
                                responseId = response.id
                            )
                        )
                    }
                    _isProcessing.value = false
                },
                onFailure = { e ->
                    _error.value = e.message
                    _isProcessing.value = false
                }
            )
        }
    }

    fun submitFeedback(responseId: String, thumbsUp: Boolean) {
        viewModelScope.launch {
            repository.sendFeedback(responseId, thumbsUp)
            _messages.value = _messages.value.map { msg ->
                if (msg.responseId == responseId) {
                    msg.copy(feedbackGiven = thumbsUp)
                } else msg
            }
        }
    }

    fun checkServerHealth() {
        viewModelScope.launch {
            val result = repository.healthCheck()
            _serverReachable.value = result.isSuccess
        }
    }

    fun updateServerUrl(url: String) {
        viewModelScope.launch { settingsManager.setServerUrl(url) }
    }

    fun updateWsUrl(url: String) {
        viewModelScope.launch { settingsManager.setWsUrl(url) }
    }

    fun updateModelOverride(model: String?) {
        viewModelScope.launch { settingsManager.setModelOverride(model) }
    }

    fun updateShowRoutingInfo(show: Boolean) {
        viewModelScope.launch { settingsManager.setShowRoutingInfo(show) }
    }

    fun clearError() {
        _error.value = null
    }

    private fun addMessage(message: ChatMessage) {
        _messages.value = _messages.value + message
    }

    override fun onCleared() {
        super.onCleared()
        audioRecorder.release()
        repository.disconnectWebSocket()
    }
}
