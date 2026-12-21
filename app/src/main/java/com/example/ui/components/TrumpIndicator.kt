package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.Card
import com.example.game.GameMode
import com.example.game.Suit
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.AntiqueBrassBright
import com.example.ui.theme.BrassBorderSubtle
import com.example.ui.theme.ClassicClubRed
import com.example.ui.theme.ClassicInkBlack
import com.example.ui.theme.ClubSurfaceDark
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.IvoryCardBg
import com.example.ui.theme.IvoryText
import com.example.ui.theme.IvoryTextMuted
import com.example.ui.theme.ModernCardBg
import com.example.ui.theme.ModernInkBlack
import com.example.ui.theme.ModernSuitRed

/**
 * Prominent trump suit indicator in the table perimeter.
 * Tapping 5 times rapidly toggles the Monte Carlo / CSPRNG diagnostic Easter Egg.
 */
@Composable
fun TrumpIndicator(
    trumpSuit: Suit,
    trumpCard: Card?,
    mode: GameMode,
    handNumber: Int,
    cardsInHand: Int,
    isTieBreaker: Boolean,
    diagnosticActive: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    hideTrump: Boolean = false
) {
    val isClassic = mode == GameMode.CLASSIC_1930
    val cardBg = if (isClassic) IvoryCardBg else ModernCardBg
    val suitColor = if (trumpSuit.isRed) {
        if (isClassic) ClassicClubRed else ModernSuitRed
    } else {
        if (isClassic) ClassicInkBlack else ModernInkBlack
    }

    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag("trump_indicator")
            .semantics {
                contentDescription = if (hideTrump) {
                    "Trump pending. Hand $handNumber"
                } else {
                    "Trump suit ${trumpSuit.displayName}. Hand $handNumber"
                }
            }
            .clickable(onClick = onTap),
        color = ClubSurfaceDark.copy(alpha = 0.92f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(if (diagnosticActive) 1.6.dp else 1.dp, if (diagnosticActive) AntiqueBrassBright else BrassBorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Crisp card-stock trump chip (hidden face-down placeholder during cut/deal)
            Box(
                modifier = Modifier
                    .size(width = 30.dp, height = 38.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (hideTrump) ClubSurfaceDark else cardBg),
                contentAlignment = Alignment.Center
            ) {
                if (hideTrump) {
                    Text(
                        text = "?",
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = AntiqueBrass.copy(alpha = 0.85f)
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = trumpSuit.symbol,
                            fontSize = 18.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = suitColor
                        )
                        if (trumpCard != null) {
                            Text(
                                text = trumpCard.rank.label,
                                fontFamily = InterFontFamily,
                                fontSize = 9.sp,
                                lineHeight = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = suitColor
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "TRUMP",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 0.6.sp,
                        color = AntiqueBrass
                    )
                    if (diagnosticActive) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(AntiqueBrass)
                                .padding(horizontal = 3.dp)
                        ) {
                            Text(
                                text = "AUDIT",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 7.sp,
                                color = ClubSurfaceDark
                            )
                        }
                    }
                }
                Text(
                    text = if (hideTrump) "Pending" else trumpSuit.displayName,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = if (hideTrump) IvoryTextMuted else IvoryText,
                    maxLines = 1
                )
                Text(
                    text = when {
                        isTieBreaker -> "Tie-break · ${cardsInHand}c"
                        isClassic -> "Hand $handNumber · ${cardsInHand}c"
                        else -> "H$handNumber/19 · ${cardsInHand}c"
                    },
                    fontFamily = InterFontFamily,
                    fontSize = 9.sp,
                    color = IvoryTextMuted,
                    maxLines = 1
                )
            }
        }
    }
}
