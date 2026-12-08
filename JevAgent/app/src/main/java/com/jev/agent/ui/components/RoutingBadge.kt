package com.jev.agent.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jev.agent.data.models.JevVerdict
import com.jev.agent.ui.theme.*

@Composable
fun RoutingBadge(
    modelUsed: String?,
    verdict: JevVerdict?,
    cost: Double? = null,
    modifier: Modifier = Modifier
) {
    if (modelUsed == null && verdict == null) return

    val domainColor = when (verdict?.domain?.lowercase()) {
        "dev", "code" -> AccentCyan
        "writing", "creative" -> AccentOrange
        "ops", "calendar", "gmail" -> AccentGreen
        "research", "study" -> PrimaryPurpleLight
        else -> TextSecondary
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(DarkSurfaceVariant)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Model Indicator Pill
        Text(
            text = modelUsed ?: "Auto-Routed",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = AccentCyan
        )

        verdict?.let { v ->
            Text(text = "•", color = TextSecondary, fontSize = 10.sp)
            Text(
                text = "${v.domain.uppercase()} (${v.complexity})",
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = domainColor
            )

            if (v.needsTools.isNotEmpty()) {
                Text(text = "•", color = TextSecondary, fontSize = 10.sp)
                Text(
                    text = "${v.needsTools.size} tools",
                    fontSize = 10.sp,
                    color = AccentGreen
                )
            }
        }

        cost?.let { c ->
            Text(text = "•", color = TextSecondary, fontSize = 10.sp)
            Text(
                text = "\$${String.format("%.4f", c)}",
                fontSize = 10.sp,
                color = TextSecondary
            )
        }
    }
}
