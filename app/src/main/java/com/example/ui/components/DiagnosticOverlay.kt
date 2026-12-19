package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BotDiagnosticInfo
import com.example.game.Card
import com.example.game.Seat
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.AntiqueBrassBright
import com.example.ui.theme.ClubSurfaceDark
import com.example.ui.theme.IvoryText
import com.example.ui.theme.IvoryTextMuted

/**
 * Discreet Easter Egg diagnostic panel toggled by 5 rapid taps on the trump indicator.
 * Shows SHA-256 CSPRNG deck fingerprint, bot hands face-up, and Monte Carlo estimates.
 */
@Composable
fun DiagnosticOverlay(
    fingerprint: String,
    hands: Map<Seat, List<Card>>,
    botDiagnostics: Map<Seat, BotDiagnosticInfo>,
    cutSummary: String = "",
    seatDifficulties: Map<Seat, com.example.game.BotDifficulty> = emptyMap(),
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .widthIn(max = 310.dp)
            .testTag("diagnostic_overlay"),
        color = ClubSurfaceDark.copy(alpha = 0.90f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, AntiqueBrass)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (cutSummary.isNotEmpty()) "RNG · $cutSummary" else "RNG Audit · Fisher-Yates",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = AntiqueBrassBright
                )
                Text(
                    text = "#$fingerprint",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    color = IvoryTextMuted
                )
            }
            listOf(Seat.WEST, Seat.NORTH, Seat.EAST).forEach { seat ->
                val cards = hands[seat].orEmpty()
                val diag = botDiagnostics[seat]
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.24f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp, vertical = 3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val assignedLabel = seatDifficulties[seat]?.label?.let { " · $it" } ?: ""
                        Text(
                            text = "${seat.shortCode} (${cards.size})$assignedLabel",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueBrass
                        )
                        if (diag != null && diag.lastActionNote.isNotEmpty()) {
                            Text(
                                text = diag.lastActionNote,
                                fontSize = 8.sp,
                                color = IvoryTextMuted,
                                maxLines = 1
                            )
                        }
                    }
                    Text(
                        text = cards.joinToString(" ") { it.id },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        color = IvoryText,
                        lineHeight = 11.sp
                    )
                }
            }
        }
    }
}
