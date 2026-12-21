package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.Seat
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.AntiqueBrassBright
import com.example.ui.theme.BrassBorderSubtle
import com.example.ui.theme.BustedRed
import com.example.ui.theme.BustedRedDark
import com.example.ui.theme.ClubBaizeDeep
import com.example.ui.theme.ClubSurfaceDark
import com.example.ui.theme.ExactBidGold
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.IvoryText
import com.example.ui.theme.IvoryTextMuted
import com.example.ui.theme.PlayfairDisplayFontFamily

@Composable
fun PlayerBadge(
    seat: Seat,
    isDealer: Boolean,
    isCurrentTurn: Boolean,
    bid: Int?,
    tricksWon: Int,
    totalScore: Int,
    showOhWellFlash: Boolean,
    showSadTromboneBadge: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    dealingCardsCount: Int? = null,
    dealingTotalPerSeat: Int = 0,
    isReceivingDeal: Boolean = false
) {
    var showOhWellPill by remember { mutableStateOf(false) }
    LaunchedEffect(showOhWellFlash) {
        if (showOhWellFlash) {
            showOhWellPill = true
            delay(3000L)
            showOhWellPill = false
        } else {
            showOhWellPill = false
        }
    }

    val isHighlighted = isCurrentTurn || isReceivingDeal
    val borderColor = when {
        showOhWellFlash -> BustedRed
        isHighlighted -> AntiqueBrassBright
        else -> BrassBorderSubtle
    }
    val statusColor = when {
        dealingCardsCount != null -> if (isReceivingDeal) AntiqueBrassBright else IvoryText
        bid == null -> IvoryTextMuted
        tricksWon > bid -> BustedRed
        tricksWon == bid -> ExactBidGold
        else -> IvoryText
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Surface(
            color = ClubSurfaceDark.copy(alpha = 0.90f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(if (isHighlighted || showOhWellFlash) 1.6.dp else 1.dp, borderColor)
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = if (compact) 8.dp else 10.dp,
                    vertical = if (compact) 4.dp else 6.dp
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Seat name + Dealer puck
                Column(horizontalAlignment = Alignment.Start) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (compact) seat.shortCode else seat.fullName,
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (compact) 12.sp else 13.sp,
                            color = if (isHighlighted) AntiqueBrassBright else IvoryText,
                            maxLines = 1
                        )
                        if (isDealer) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(AntiqueBrass),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "D",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    color = ClubBaizeDeep
                                )
                            }
                        }
                    }
                    Text(
                        text = "$totalScore pts",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.sp,
                        color = IvoryTextMuted,
                        maxLines = 1
                    )
                }

                // Divider dot
                Box(
                    modifier = Modifier
                        .size(width = 1.dp, height = 22.dp)
                        .background(BrassBorderSubtle)
                )

                // Tricks won / bid indicator (or progressive dealt cards counter during DEALING)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.widthIn(min = if (compact) 34.dp else 38.dp)
                ) {
                    Text(
                        text = when {
                            dealingCardsCount != null -> "$dealingCardsCount/$dealingTotalPerSeat"
                            bid != null -> "$tricksWon/$bid"
                            else -> "—"
                        },
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (compact) 12.sp else 13.sp,
                            color = statusColor,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = when {
                            dealingCardsCount != null -> "CARDS"
                            bid != null -> "TRICKS"
                            else -> "BID"
                        },
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 8.sp,
                        color = IvoryTextMuted,
                        letterSpacing = 0.4.sp,
                        maxLines = 1
                    )
                }
            }
        }

        // Temporary "Oh! Well…" pill in Classic 1930 mode (fades out while keeping the red border)
        AnimatedVisibility(
            visible = showOhWellPill,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(BustedRedDark.copy(alpha = 0.92f))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "Oh! Well…",
                    fontFamily = PlayfairDisplayFontFamily,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    color = Color(0xFFFFD9D4)
                )
            }
        }

        // Discreet sad trombone tag in Modern mode when 0 bid takes 1 trick
        AnimatedVisibility(
            visible = !showOhWellFlash && showSadTromboneBadge,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(BustedRedDark.copy(alpha = 0.92f))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "Wah-wah (0→1)",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 9.sp,
                    color = Color(0xFFFFD9D4)
                )
            }
        }
    }
}
