package com.jev.agent.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.jev.agent.ui.theme.AccentCyan
import com.jev.agent.ui.theme.PrimaryPurple
import kotlin.random.Random

@Composable
fun VoiceWaveform(
    isRecording: Boolean,
    amplitude: Float,
    modifier: Modifier = Modifier
) {
    if (!isRecording) return

    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 24.dp)
    ) {
        val barCount = 32
        val barWidth = size.width / (barCount * 1.6f)
        val space = (size.width - barCount * barWidth) / (barCount - 1)
        val centerY = size.height / 2

        for (i in 0 until barCount) {
            val offsetRatio = i.toFloat() / barCount
            val dynamicFactor = kotlin.math.sin(Math.toRadians((phase + offsetRatio * 360.0)).toFloat())
            val height = ((amplitude.coerceIn(0.1f, 1f) * size.height * 0.8f) * (0.4f + 0.6f * kotlin.math.abs(dynamicFactor)))
                .coerceAtLeast(4f)

            val x = i * (barWidth + space)
            val y = centerY - (height / 2)

            val color = if (i % 2 == 0) PrimaryPurple else AccentCyan

            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f)
            )
        }
    }
}
