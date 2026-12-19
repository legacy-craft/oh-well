package com.example.ui.components

import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.game.GameMode
import com.example.game.Seat
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.AntiqueBrassBright
import com.example.ui.theme.ClubSurfaceDark
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.IvoryText
import com.example.ui.theme.IvoryTextMuted
import com.example.ui.theme.PlayfairDisplayFontFamily
import kotlin.math.roundToInt

/**
 * Brisk clockwise card-dealing simulation from a center deck stack.
 * Shows live card counts for W, N, E, S and lets the player tap to skip straight to bidding.
 */
@Composable
fun DealingOverlay(
    mode: GameMode,
    dealer: Seat,
    cardsEach: Int,
    targetSeat: Seat?,
    dealtCounts: Map<Seat, Int>,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val targetOffset = when (targetSeat) {
        Seat.NORTH -> Offset(0f, -155f)
        Seat.SOUTH -> Offset(0f, 155f)
        Seat.WEST -> Offset(-210f, 0f)
        Seat.EAST -> Offset(210f, 0f)
        null -> Offset.Zero
    }
    val animatedCardOffset by animateOffsetAsState(
        targetValue = targetOffset,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 480f),
        label = "deal_fly"
    )

    Surface(
        modifier = modifier
            .testTag("dealing_overlay")
            .clickable(onClick = onSkip),
        color = ClubSurfaceDark.copy(alpha = 0.90f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.4.dp, AntiqueBrass)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "${dealer.fullName} Deals",
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = AntiqueBrassBright
            )

            Box(
                modifier = Modifier.size(width = 210.dp, height = 104.dp),
                contentAlignment = Alignment.Center
            ) {
                // Static center deck stack
                repeat(4) { i ->
                    PlayingCardBack(
                        mode = mode,
                        width = 48.dp,
                        height = 68.dp,
                        modifier = Modifier.offset(x = (-i * 1.4f).dp, y = (-i * 1.8f).dp)
                    )
                }
                // Flying card packet moving smoothly clockwise
                if (targetSeat != null) {
                    PlayingCardBack(
                        mode = mode,
                        width = 42.dp,
                        height = 58.dp,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (animatedCardOffset.x * 0.35f).roundToInt(),
                                    (animatedCardOffset.y * 0.25f).roundToInt()
                                )
                            }
                            .zIndex(5f)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(Seat.WEST, Seat.NORTH, Seat.EAST, Seat.SOUTH).forEach { s ->
                    val cnt = dealtCounts[s] ?: 0
                    val active = targetSeat == s
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = s.shortCode,
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (active) AntiqueBrassBright else IvoryTextMuted
                        )
                        Text(
                            text = "$cnt/$cardsEach",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = if (active) AntiqueBrassBright else IvoryText
                        )
                    }
                }
            }

            Text(
                text = "Tap to skip",
                fontFamily = InterFontFamily,
                fontStyle = FontStyle.Italic,
                fontSize = 9.sp,
                color = IvoryTextMuted.copy(alpha = 0.78f)
            )
        }
    }
}
