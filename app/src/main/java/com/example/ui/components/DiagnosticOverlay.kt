package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.BotDiagnosticInfo
import com.example.game.BotDifficulty
import com.example.game.Card
import com.example.game.Seat
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.AntiqueBrassBright
import com.example.ui.theme.BrassBorderSubtle
import com.example.ui.theme.ClubBaizeDeep
import com.example.ui.theme.ClubSurfaceDark
import com.example.ui.theme.ClubSurfaceElevated
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.IvoryText
import com.example.ui.theme.IvoryTextMuted
import com.example.ui.theme.PlayfairDisplayFontFamily

/**
 * Opaque, scrollable Easter Egg audit dialog toggled by 5 rapid taps on the trump indicator
 * (or a single tap on the AUDIT badge while active).
 * Shows SHA-256 CSPRNG deck fingerprint, cut summary, assigned bot levels, bot hands,
 * and Monte Carlo estimates without overlapping bidding controls or clipping seats.
 */
@Composable
fun DiagnosticDialog(
    fingerprint: String,
    hands: Map<Seat, List<Card>>,
    botDiagnostics: Map<Seat, BotDiagnosticInfo>,
    cutSummary: String = "",
    seatDifficulties: Map<Seat, BotDifficulty> = emptyMap(),
    onTurnOffAudit: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .testTag("diagnostic_dialog"),
            color = ClubSurfaceDark,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, AntiqueBrass)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "RNG & Bot Audit",
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = AntiqueBrassBright
                        )
                        Text(
                            text = buildString {
                                append("CSPRNG Fisher-Yates")
                                if (cutSummary.isNotEmpty()) append(" · $cutSummary")
                                append(" · #${fingerprint.ifEmpty { "—" }}")
                            },
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = IvoryTextMuted
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_diagnostic_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close audit dialog",
                            tint = AntiqueBrassBright
                        )
                    }
                }

                // Scrollable bot hands & AI notes
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(Seat.WEST, Seat.NORTH, Seat.EAST).forEach { seat ->
                        val cards = hands[seat].orEmpty()
                        val diag = botDiagnostics[seat]
                        val assignedLabel = seatDifficulties[seat]?.label ?: "—"

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ClubSurfaceElevated, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${seat.fullName} (${seat.shortCode}) · ${cards.size} cards · $assignedLabel",
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AntiqueBrassBright
                                )
                                if (diag != null && diag.lastActionNote.isNotEmpty()) {
                                    Text(
                                        text = diag.lastActionNote,
                                        fontFamily = InterFontFamily,
                                        fontSize = 10.sp,
                                        color = IvoryTextMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                            Text(
                                text = if (cards.isEmpty()) "No cards remaining" else cards.joinToString("  ") { it.id },
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = IvoryText,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                // Action footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onTurnOffAudit,
                        border = BorderStroke(1.dp, BrassBorderSubtle),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = IvoryTextMuted),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("turn_off_audit_button")
                    ) {
                        Text(
                            text = "Turn Off Audit",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AntiqueBrass,
                            contentColor = ClubBaizeDeep
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dismiss_diagnostic_button")
                    ) {
                        Text(
                            text = "Back to Table",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

