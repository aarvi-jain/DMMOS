package com.jev.agent.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jev.agent.data.api.WebSocketManager
import com.jev.agent.data.models.ChatMessage
import com.jev.agent.data.models.MessageRole
import com.jev.agent.ui.components.ConfirmationCard
import com.jev.agent.ui.components.RoutingBadge
import com.jev.agent.ui.components.VoiceWaveform
import com.jev.agent.ui.theme.*
import com.jev.agent.viewmodel.ChatViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val messages by viewModel.messages.collectAsState()
    val isProcessing by viewModel.isProcessing.collectAsState()
    val streamText by viewModel.currentStreamText.collectAsState()
    val connectionState by viewModel.connectionStatus.collectAsState()
    val isRecording by viewModel.audioRecorder.isRecording.collectAsState()
    val amplitude by viewModel.audioRecorder.amplitude.collectAsState()
    val showRoutingInfo by viewModel.showRoutingInfo.collectAsState()
    val error by viewModel.error.collectAsState()

    var textInput by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val view = LocalView.current

    LaunchedEffect(messages.size, streamText) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "JEV HARNESS",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            color = TextPrimary
                        )

                        // Connection status pill
                        val statusColor = when (connectionState) {
                            WebSocketManager.ConnectionState.CONNECTED -> AccentGreen
                            WebSocketManager.ConnectionState.CONNECTING -> AccentOrange
                            else -> AccentRed
                        }
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = TextSecondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkBackground
                )
            )
        },
        containerColor = DarkBackground
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Error banner if any
            error?.let { err ->
                Surface(
                    color = AccentRed.copy(alpha = 0.15f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = err, color = AccentRed, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = { viewModel.clearError() },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = AccentRed)
                        }
                    }
                }
            }

            // Message List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    MessageBubble(
                        message = msg,
                        showRouting = showRoutingInfo,
                        onConfirm = { id, app -> viewModel.handleConfirmation(id, app) },
                        onFeedback = { id, up -> viewModel.submitFeedback(id, up) }
                    )
                }

                // Streaming / Processing indicator
                if (isProcessing || streamText.isNotBlank()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(0.85f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                if (streamText.isNotBlank()) {
                                    Text(
                                        text = streamText,
                                        color = TextPrimary,
                                        fontSize = 14.sp
                                    )
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = AccentCyan
                                        )
                                        Text(
                                            text = "Jev routing & executing...",
                                            color = TextSecondary,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Waveform indicator during voice input
            VoiceWaveform(isRecording = isRecording, amplitude = amplitude)

            // Input Bar (Voice Button + Quick Text Bar)
            Surface(
                color = DarkSurface,
                modifier = Modifier.fillMaxWidth(),
                tonalElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        placeholder = { Text("Command or prompt...", color = TextSecondary) },
                        modifier = Modifier.weight(1f),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = DarkSurfaceVariant,
                            unfocusedContainerColor = DarkSurfaceVariant,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        shape = RoundedCornerShape(24.dp),
                        singleLine = true
                    )

                    if (textInput.isNotBlank()) {
                        IconButton(
                            onClick = {
                                viewModel.sendTextCommand(textInput)
                                textInput = ""
                            },
                            colors = IconButtonDefaults.iconButtonColors(containerColor = PrimaryPurple)
                        ) {
                            Icon(Icons.Default.Send, contentDescription = "Send", tint = TextPrimary)
                        }
                    } else {
                        // High-speed Voice Push-To-Talk Button
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(if (isRecording) AccentRed else PrimaryPurple)
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onPress = {
                                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                            val started = viewModel.startVoiceRecording()
                                            tryAwaitRelease()
                                            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                            viewModel.stopVoiceAndSend()
                                        }
                                    )
                                }
                        ) {
                            Icon(
                                imageVector = if (isRecording) Icons.Default.Mic else Icons.Default.MicNone,
                                contentDescription = "Push To Talk",
                                tint = TextPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MessageBubble(
    message: ChatMessage,
    showRouting: Boolean,
    onConfirm: (String, Boolean) -> Unit,
    onFeedback: (String, Boolean) -> Unit
) {
    val isUser = message.role == MessageRole.USER
    val isSystem = message.role == MessageRole.SYSTEM

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = when {
            isUser -> Alignment.End
            isSystem -> Alignment.CenterHorizontally
            else -> Alignment.Start
        }
    ) {
        if (isSystem) {
            Text(
                text = message.content,
                color = TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            return
        }

        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (isUser) PrimaryPurple.copy(alpha = 0.35f) else DarkSurfaceVariant
            ),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            modifier = Modifier.fillMaxWidth(if (isUser) 0.8f else 0.95f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                // Main Content
                Text(
                    text = message.content,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )

                // Irreversible confirmation prompt if needed
                if (message.requiresConfirmation && message.responseId != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    ConfirmationCard(
                        details = message.confirmationDetails,
                        onConfirm = { onConfirm(message.responseId, true) },
                        onReject = { onConfirm(message.responseId, false) }
                    )
                }

                // Routing Badge & Feedback (Assistant only)
                if (!isUser && (showRouting || message.responseId != null)) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showRouting) {
                            RoutingBadge(
                                modelUsed = message.modelUsed,
                                verdict = message.verdict,
                                cost = message.cost
                            )
                        }

                        // Thumbs up / down feedback
                        message.responseId?.let { resId ->
                            Row {
                                IconButton(
                                    onClick = { onFeedback(resId, true) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ThumbUp,
                                        contentDescription = "Thumbs Up",
                                        tint = if (message.feedbackGiven == true) AccentGreen else TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onFeedback(resId, false) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ThumbDown,
                                        contentDescription = "Thumbs Down",
                                        tint = if (message.feedbackGiven == false) AccentRed else TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
