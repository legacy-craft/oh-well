package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.GameMode
import com.example.game.HandRecord
import com.example.game.Seat
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.AntiqueBrassBright
import com.example.ui.theme.BrassBorderSubtle
import com.example.ui.theme.BustedRed
import com.example.ui.theme.BustedRedDark
import com.example.ui.theme.ClubBaizeDeep
import com.example.ui.theme.ClubSurfaceDark
import com.example.ui.theme.ClubSurfaceElevated
import com.example.ui.theme.ExactBidGold
import com.example.ui.theme.HookDisabledBg
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.IvoryText
import com.example.ui.theme.IvoryTextMuted
import com.example.ui.theme.PlayfairDisplayFontFamily

/**
 * Compact numeric bid selector placed ABOVE the center of the table so South's
 * full hand remains completely visible below at all times.
 */
@Composable
fun CompactBidSelector(
    maxBid: Int,
    forbiddenBid: Int?,
    currentBidsSum: Int,
    onSelectBid: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .widthIn(max = 560.dp)
            .testTag("bid_selector_panel"),
        color = ClubSurfaceDark.copy(alpha = 0.94f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.4.dp, AntiqueBrass)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Your Bid",
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = AntiqueBrassBright
                )
                Text(
                    text = if (forbiddenBid != null) {
                        "Bids: $currentBidsSum · Hook: $forbiddenBid blocked"
                    } else {
                        "Bids: $currentBidsSum / $maxBid"
                    },
                    fontFamily = InterFontFamily,
                    fontSize = 10.sp,
                    color = if (forbiddenBid != null) BustedRed else IvoryTextMuted
                )
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (b in 0..maxBid) {
                    val isBlocked = b == forbiddenBid
                    Box(
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isBlocked) HookDisabledBg else ClubSurfaceElevated)
                            .testTag("bid_option_$b")
                            .clickable(enabled = !isBlocked) { onSelectBid(b) },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = Color.Transparent,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                width = if (isBlocked) 1.5.dp else 1.dp,
                                color = if (isBlocked) BustedRed else AntiqueBrass.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier.matchParentSize()
                        ) {}
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$b",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = if (isBlocked) BustedRed.copy(alpha = 0.75f) else IvoryText
                            )
                            if (isBlocked) {
                                Text(
                                    text = "HOOK",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 7.sp,
                                    color = BustedRed
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact, scrollable, height-safe Hand Summary card shown over a full-screen scrim
 * so the Scorepad and Next Hand buttons are ALWAYS visible even on short landscape phones.
 */
@Composable
fun HandSummaryBanner(
    record: HandRecord,
    mode: GameMode,
    onNextHand: () -> Unit,
    onOpenScorepad: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .widthIn(max = 400.dp)
            .fillMaxWidth()
            .heightIn(max = 310.dp)
            .testTag("hand_summary_panel"),
        color = ClubSurfaceDark.copy(alpha = 0.97f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.6.dp, AntiqueBrass)
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (record.isTieBreaker) "Tie-Breaker Complete" else "Hand ${record.handNumber} Summary",
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = AntiqueBrassBright
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Seat.entries.forEach { seat ->
                    val s = record.scores[seat]
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ClubSurfaceElevated)
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = seat.fullName,
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (seat == Seat.SOUTH) AntiqueBrassBright else IvoryText,
                            maxLines = 1
                        )
                        if (s != null) {
                            Text(
                                text = "${s.tricks}/${s.bid}",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (s.exact) ExactBidGold else BustedRed
                            )
                            Text(
                                text = "+${s.points} (${s.cumulative})",
                                fontFamily = InterFontFamily,
                                fontSize = 10.sp,
                                color = IvoryTextMuted,
                                maxLines = 1
                            )
                            if (!s.exact && mode == GameMode.CLASSIC_1930) {
                                Text(
                                    text = "Oh! Well…",
                                    fontFamily = PlayfairDisplayFontFamily,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 9.sp,
                                    color = BustedRed,
                                    maxLines = 1
                                )
                            } else if (s.bid == 0 && s.tricks == 1 && mode == GameMode.MODERN_UP_DOWN) {
                                Text(
                                    text = "Wah-wah!",
                                    fontFamily = InterFontFamily,
                                    fontSize = 9.sp,
                                    color = BustedRed,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onOpenScorepad,
                    border = BorderStroke(1.dp, BrassBorderSubtle),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Scorepad", color = IvoryText, fontSize = 12.sp)
                }
                Button(
                    onClick = onNextHand,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AntiqueBrass,
                        contentColor = ClubBaizeDeep
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("next_hand_button")
                ) {
                    Text("Next Hand", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun GameOverOverlay(
    mode: GameMode,
    winners: List<Seat>,
    totalScores: Map<Seat, Int>,
    onNewMatch: () -> Unit,
    onOpenScorepad: () -> Unit,
    onMainMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sorted = Seat.entries.sortedByDescending { totalScores[it] ?: 0 }
    val leaderScore = totalScores[sorted.first()] ?: 0
    val southWon = Seat.SOUTH in winners

    Surface(
        modifier = modifier
            .widthIn(max = 360.dp)
            .fillMaxWidth()
            .heightIn(max = 320.dp)
            .testTag("game_over_panel"),
        color = ClubSurfaceDark.copy(alpha = 0.97f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(2.dp, AntiqueBrassBright)
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = if (southWon) "Match Victory!" else "${winners.joinToString(" & ") { it.fullName }} Wins",
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = AntiqueBrassBright,
                textAlign = TextAlign.Center
            )
            Text(
                text = mode.title,
                fontFamily = InterFontFamily,
                fontSize = 10.sp,
                color = IvoryTextMuted
            )
            HorizontalDivider(color = BrassBorderSubtle)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                sorted.forEachIndexed { idx, seat ->
                    val score = totalScores[seat] ?: 0
                    val rank = 1 + sorted.indexOfFirst { (totalScores[it] ?: 0) == score }
                    val diff = score - leaderScore
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (score == leaderScore) ClubSurfaceElevated else Color.Transparent)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$rank. ${seat.fullName}",
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = if (score == leaderScore) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 13.sp,
                            color = if (seat == Seat.SOUTH) AntiqueBrassBright else IvoryText
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (mode == GameMode.CLASSIC_1930) {
                                Text(
                                    text = if (diff == 0) "Lead" else "$diff",
                                    fontFamily = InterFontFamily,
                                    fontSize = 11.sp,
                                    color = if (diff == 0) ExactBidGold else BustedRed
                                )
                            }
                            Text(
                                text = "$score pts",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = IvoryText
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onOpenScorepad,
                    border = BorderStroke(1.dp, AntiqueBrass),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Ledger", color = IvoryText, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onMainMenu,
                    border = BorderStroke(1.dp, BrassBorderSubtle),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Menu", color = IvoryTextMuted, fontSize = 12.sp)
                }
                Button(
                    onClick = onNewMatch,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AntiqueBrass,
                        contentColor = ClubBaizeDeep
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("play_again_button")
                ) {
                    Text("Rematch", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun ExitConfirmOverlay(
    onCancel: () -> Unit,
    onConfirmLeave: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .widthIn(min = 260.dp, max = 340.dp)
            .testTag("exit_confirm_panel"),
        color = ClubSurfaceDark.copy(alpha = 0.98f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, AntiqueBrass)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Leave Match?",
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = AntiqueBrassBright
            )
            Text(
                text = "Your current hand progress will be discarded.",
                fontFamily = InterFontFamily,
                fontSize = 12.sp,
                color = IvoryTextMuted,
                textAlign = TextAlign.Center
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onCancel,
                    border = BorderStroke(1.dp, BrassBorderSubtle),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Stay", color = IvoryText, fontSize = 12.sp)
                }
                Button(
                    onClick = onConfirmLeave,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BustedRedDark,
                        contentColor = IvoryText
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_leave_button")
                ) {
                    Text("Leave", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}
