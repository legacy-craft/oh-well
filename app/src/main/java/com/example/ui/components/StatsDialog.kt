package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.BotDifficulty
import com.example.game.GameMode
import com.example.game.StatsData
import com.example.game.Suit
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.AntiqueBrassBright
import com.example.ui.theme.BrassBorderSubtle
import com.example.ui.theme.BustedRed
import com.example.ui.theme.BustedRedDark
import com.example.ui.theme.ClubBaizeDeep
import com.example.ui.theme.ClubSurfaceDark
import com.example.ui.theme.ClubSurfaceElevated
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.IvoryText
import com.example.ui.theme.IvoryTextMuted
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.SafeEmerald

@Composable
fun StatsDialog(
    stats: StatsData,
    onResetConfirmed: () -> Unit,
    onDismiss: () -> Unit
) {
    var confirmingReset by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .testTag("stats_dialog"),
            shape = RoundedCornerShape(16.dp),
            color = ClubSurfaceDark,
            border = BorderStroke(1.5.dp, AntiqueBrass)
        ) {
            Column {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ClubSurfaceElevated)
                        .padding(start = 18.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Club Statistics",
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = AntiqueBrassBright
                        )
                        Text(
                            text = "Stored locally on device · 100% offline",
                            fontFamily = InterFontFamily,
                            fontSize = 11.sp,
                            color = IvoryTextMuted
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_stats_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close statistics",
                            tint = IvoryText
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Key summary metrics row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricTile(
                            label = "Matches",
                            value = "${stats.totalGamesWon}/${stats.totalGamesPlayed}",
                            sub = "Won / Played",
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Bid Accuracy",
                            value = "${stats.bidAccuracyPercent}%",
                            sub = "${stats.totalExactBids}/${stats.totalHandsPlayed} hands",
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "High Score",
                            value = "${maxOf(stats.highScoreClassic, stats.highScoreModern)}",
                            sub = "C:${stats.highScoreClassic} · M:${stats.highScoreModern}",
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "0→1 Busts",
                            value = "${stats.failedZeroOneTrick}",
                            sub = "Sad trombone",
                            accent = if (stats.failedZeroOneTrick > 0) BustedRed else IvoryTextMuted,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Breakdown by mode & difficulty
                    Surface(
                        color = ClubSurfaceElevated.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BrassBorderSubtle)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Matches by Mode & Difficulty",
                                fontFamily = PlayfairDisplayFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = AntiqueBrass
                            )
                            GameMode.entries.forEach { mode ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = mode.shortTitle,
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.sp,
                                        color = IvoryText,
                                        maxLines = 1,
                                        modifier = Modifier.width(74.dp)
                                    )
                                    BotDifficulty.entries.forEach { diff ->
                                        val b = stats.getBucket(mode, diff)
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(ClubBaizeDeep.copy(alpha = 0.7f))
                                                .padding(horizontal = 4.dp, vertical = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${diff.label}: ${b.won}/${b.played}",
                                                fontFamily = InterFontFamily,
                                                fontSize = 9.sp,
                                                color = IvoryTextMuted,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Historical trump suit distribution
                    val totalTrumps = stats.trumpDistribution.values.sum().coerceAtLeast(1)
                    Surface(
                        color = ClubSurfaceElevated.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BrassBorderSubtle)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Trump Suit Distribution (${stats.trumpDistribution.values.sum()} deals)",
                                fontFamily = PlayfairDisplayFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = AntiqueBrass
                            )
                            Suit.entries.forEach { suit ->
                                val count = stats.trumpDistribution[suit] ?: 0
                                val frac = count.toFloat() / totalTrumps.toFloat()
                                val pct = if (stats.trumpDistribution.values.sum() == 0) 0 else ((count * 100f) / totalTrumps).toInt()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${suit.symbol} ${suit.displayName}",
                                        fontFamily = InterFontFamily,
                                        fontSize = 11.sp,
                                        color = if (suit.isRed) Color(0xFFE78A8A) else IvoryText,
                                        modifier = Modifier.width(82.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(ClubBaizeDeep)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(frac.coerceIn(0f, 1f))
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(if (suit.isRed) Color(0xFFC04848) else SafeEmerald)
                                        )
                                    }
                                    Text(
                                        text = "$count ($pct%)",
                                        fontFamily = InterFontFamily,
                                        fontSize = 10.sp,
                                        color = IvoryTextMuted,
                                        modifier = Modifier.width(58.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = BrassBorderSubtle)

                    // Reset confirmation
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!confirmingReset) {
                            OutlinedButton(
                                onClick = { confirmingReset = true },
                                border = BorderStroke(1.dp, BustedRed.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = BustedRed),
                                modifier = Modifier.testTag("reset_stats_button")
                            ) {
                                Text("Reset Statistics", fontSize = 12.sp)
                            }
                        } else {
                            Text(
                                text = "Clear all records?",
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                color = IvoryTextMuted
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { confirmingReset = false },
                                border = BorderStroke(1.dp, BrassBorderSubtle)
                            ) {
                                Text("Cancel", fontSize = 12.sp, color = IvoryText)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = {
                                    onResetConfirmed()
                                    confirmingReset = false
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BustedRedDark,
                                    contentColor = IvoryText
                                ),
                                modifier = Modifier.testTag("confirm_reset_stats_button")
                            ) {
                                Text("Confirm", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
    accent: Color = AntiqueBrassBright
) {
    Surface(
        modifier = modifier,
        color = ClubSurfaceElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BrassBorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = accent
            )
            Text(
                text = label,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                color = IvoryText,
                maxLines = 1
            )
            Text(
                text = sub,
                fontFamily = InterFontFamily,
                fontSize = 9.sp,
                color = IvoryTextMuted,
                maxLines = 1
            )
        }
    }
}
