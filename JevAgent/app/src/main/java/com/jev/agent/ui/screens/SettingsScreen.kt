package com.jev.agent.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jev.agent.ui.theme.*
import com.jev.agent.viewmodel.ChatViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: ChatViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val serverUrl by viewModel.serverUrl.collectAsState()
    val wsUrl by viewModel.wsUrl.collectAsState()
    val showRoutingInfo by viewModel.showRoutingInfo.collectAsState()
    val modelOverride by viewModel.modelOverride.collectAsState()
    val serverReachable by viewModel.serverReachable.collectAsState()

    var inputServerUrl by remember(serverUrl) { mutableStateOf(serverUrl) }
    var inputWsUrl by remember(wsUrl) { mutableStateOf(wsUrl) }
    var selectedOverride by remember(modelOverride) { mutableStateOf(modelOverride ?: "Auto (Jev Router)") }

    val availableModels = listOf(
        "Auto (Jev Router)",
        "claude-opus-5-5",
        "claude-sonnet-5-5",
        "claude-haiku-5-5",
        "gpt-6.1-sol",
        "gpt-6-luna",
        "gemini-4-argon",
        "gemini-3.8-flash",
        "deepseek-flash",
        "kimi-k3"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings & Harness Config", fontWeight = FontWeight.Bold, color = TextPrimary) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkBackground)
            )
        },
        containerColor = DarkBackground
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Harness Connection Section
            Text("Harness Server", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)

            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = inputServerUrl,
                        onValueChange = { inputServerUrl = it },
                        label = { Text("HTTP REST URL") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = inputWsUrl,
                        onValueChange = { inputWsUrl = it },
                        label = { Text("WebSocket Streaming URL") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                viewModel.updateServerUrl(inputServerUrl)
                                viewModel.updateWsUrl(inputWsUrl)
                                viewModel.checkServerHealth()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                        ) {
                            Text("Save & Connect")
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { viewModel.checkServerHealth() }) {
                                Icon(Icons.Default.Refresh, contentDescription = "Health Check", tint = TextSecondary)
                            }
                            Text(
                                text = when (serverReachable) {
                                    true -> "Online"
                                    false -> "Offline"
                                    null -> "Checking..."
                                },
                                color = when (serverReachable) {
                                    true -> AccentGreen
                                    false -> AccentRed
                                    null -> TextSecondary
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Routing & Model Control Section
            Text("Jev Multi-Model Routing", color = AccentCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)

            Card(
                colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Show Jev Routing Badge", color = TextPrimary, fontWeight = FontWeight.Medium)
                            Text("Displays domain, complexity, tools and model picked", color = TextSecondary, fontSize = 11.sp)
                        }
                        Switch(
                            checked = showRoutingInfo,
                            onCheckedChange = { viewModel.updateShowRoutingInfo(it) }
                        )
                    }

                    HorizontalDivider(color = BorderColor)

                    Text("Model Override (Hard Rule)", color = TextPrimary, fontWeight = FontWeight.Medium)
                    Text("Pin a specific model to bypass Jev automatic classification", color = TextSecondary, fontSize = 11.sp)

                    availableModels.forEach { model ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            RadioButton(
                                selected = (model == selectedOverride),
                                onClick = {
                                    selectedOverride = model
                                    if (model == "Auto (Jev Router)") {
                                        viewModel.updateModelOverride(null)
                                    } else {
                                        viewModel.updateModelOverride(model)
                                    }
                                }
                            )
                            Text(
                                text = model,
                                color = if (model == selectedOverride) AccentCyan else TextPrimary,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
