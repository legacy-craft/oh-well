package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.HandRecord
import com.example.game.Seat
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.ClassicClubRed
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LedgerHeaderBg
import com.example.ui.theme.LedgerInk
import com.example.ui.theme.LedgerPaper
import com.example.ui.theme.LedgerRowAlt
import com.example.ui.theme.LedgerRuleLine
import com.example.ui.theme.LibreBaskervilleFontFamily
import com.example.ui.theme.PlayfairDisplayFontFamily

private val ledgerColumns = listOf(Seat.NORTH, Seat.EAST, Seat.SOUTH, Seat.WEST)

@Composable
fun ScorepadDialog(
    mode: GameMode,
    phase: GamePhase,
    handHistory: List<HandRecord>,
    totalScores: Map<Seat, Int>,
    onDismiss: () -> Unit
) {
    val showLeaderDiffs = mode == GameMode.CLASSIC_1930 && phase == GamePhase.GAME_OVER
    val leaderScore = totalScores.values.maxOrNull() ?: 0

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .testTag("scorepad_dialog"),
            shape = RoundedCornerShape(12.dp),
            color = LedgerPaper,
            border = BorderStroke(1.8.dp, AntiqueBrass)
        ) {
            Column {
                // Compact Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LedgerHeaderBg)
                        .padding(start = 12.dp, end = 0.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Scribe's Notebook",
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = LedgerInk,
                            maxLines = 1
                        )
                        Text(
                            text = "Won/Bid · Tot",
                            fontFamily = InterFontFamily,
                            fontSize = 9.sp,
                            color = LedgerInk.copy(alpha = 0.7f),
                            maxLines = 1
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_scorepad_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close scorepad",
                            tint = LedgerInk
                        )
                    }
                }

                // Compact Column Headers: Hand | N | E | S | W
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LedgerHeaderBg.copy(alpha = 0.6f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Hand",
                        fontFamily = LibreBaskervilleFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = LedgerInk,
                        modifier = Modifier.weight(0.82f)
                    )
                    ledgerColumns.forEach { seat ->
                        Text(
                            text = seat.shortCode,
                            fontFamily = LibreBaskervilleFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (seat == Seat.SOUTH) ClassicClubRed else LedgerInk,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                HorizontalDivider(color = LedgerRuleLine, thickness = 0.8.dp)

                // Body rows — compact single-line per hand!
                if (handHistory.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No completed hands recorded yet.",
                            fontFamily = PlayfairDisplayFontFamily,
                            fontStyle = FontStyle.Italic,
                            fontSize = 13.sp,
                            color = LedgerInk.copy(alpha = 0.6f)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        itemsIndexed(handHistory) { idx, record ->
                            val bg = if (idx % 2 == 1) LedgerRowAlt else LedgerPaper
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(bg)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${if (record.isTieBreaker) "TB" else "#${record.handNumber}"} ${record.cardsDealt}${record.trumpSuit.symbol}",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    color = if (record.trumpSuit.isRed) ClassicClubRed else LedgerInk,
                                    maxLines = 1,
                                    modifier = Modifier.weight(0.82f)
                                )
                                ledgerColumns.forEach { seat ->
                                    val cell = record.scores[seat]
                                    if (cell != null) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${cell.tricks}/${cell.bid}",
                                                fontFamily = InterFontFamily,
                                                fontWeight = if (cell.exact) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = 10.sp,
                                                color = if (cell.exact) LedgerInk.copy(alpha = 0.72f) else ClassicClubRed,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = "  ${cell.cumulative}",
                                                fontFamily = LibreBaskervilleFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = LedgerInk,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = LedgerRuleLine.copy(alpha = 0.5f), thickness = 0.5.dp)
                        }
                    }
                }

                // Totals Footer (always anchored at bottom)
                HorizontalDivider(color = LedgerInk.copy(alpha = 0.45f), thickness = 1.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LedgerHeaderBg)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TOTAL",
                        fontFamily = LibreBaskervilleFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = LedgerInk,
                        modifier = Modifier.weight(0.82f)
                    )
                    ledgerColumns.forEach { seat ->
                        val sc = totalScores[seat] ?: 0
                        Text(
                            text = "$sc",
                            fontFamily = LibreBaskervilleFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (sc == leaderScore && leaderScore > 0) ClassicClubRed else LedgerInk,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // English Club Differences from Leader at game end in Classic 1930 mode
                if (showLeaderDiffs) {
                    HorizontalDivider(color = LedgerRuleLine, thickness = 0.8.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(LedgerPaper)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "vs Lead",
                            fontFamily = PlayfairDisplayFontFamily,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            color = LedgerInk.copy(alpha = 0.8f),
                            modifier = Modifier.weight(0.82f)
                        )
                        ledgerColumns.forEach { seat ->
                            val diff = (totalScores[seat] ?: 0) - leaderScore
                            Text(
                                text = if (diff == 0) "Leader" else "$diff",
                                fontFamily = InterFontFamily,
                                fontWeight = if (diff == 0) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 10.sp,
                                color = if (diff == 0) LedgerInk else ClassicClubRed,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
