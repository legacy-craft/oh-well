package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.game.GameMode
import com.example.game.Seat
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.AntiqueBrassBright
import com.example.ui.theme.BrassBorderSubtle
import com.example.ui.theme.ClubBaizeDeep
import com.example.ui.theme.ClubSurfaceDark
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.IvoryText
import com.example.ui.theme.IvoryTextMuted
import com.example.ui.theme.PlayfairDisplayFontFamily
import kotlin.math.roundToInt

/**
 * Tactile 1930s English club deck-cutting ritual overlay.
 * - When South sits to the dealer's right, lets the player pick the cut depth and tap Cut (or tap the deck).
 * - When a bot sits to the dealer's right, plays a brisk automated split-and-swap animation.
 */
@Composable
fun DeckCutOverlay(
    mode: GameMode,
    dealer: Seat,
    cutter: Seat,
    targetCutIndex: Int,
    isAnimating: Boolean,
    onSouthCutConfirmed: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isHumanCut = cutter.isHuman && !isAnimating
    var sliderVal by remember(dealer, cutter) { mutableFloatStateOf(26f) }
    val displayCut = if (cutter.isHuman) sliderVal.roundToInt().coerceIn(8, 44) else targetCutIndex

    // Split animation offsets for the two halves of the 52-card deck
    val topHalfX by animateDpAsState(
        targetValue = if (isAnimating) 54.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "cut_top_x"
    )
    val bottomHalfX by animateDpAsState(
        targetValue = if (isAnimating) (-54).dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "cut_bottom_x"
    )
    val topHalfY by animateDpAsState(
        targetValue = if (isAnimating) (-10).dp else (-4).dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "cut_top_y"
    )
    val bottomHalfY by animateDpAsState(
        targetValue = if (isAnimating) 10.dp else 4.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "cut_bottom_y"
    )

    // Subtle visual stack thickness ratio reflecting the chosen cut point
    val topLayers = ((displayCut / 10f).roundToInt()).coerceIn(1, 5)
    val bottomLayers = (((52 - displayCut) / 10f).roundToInt()).coerceIn(1, 5)

    Surface(
        modifier = modifier
            .widthIn(min = 250.dp, max = 330.dp)
            .testTag("deck_cut_overlay"),
        color = ClubSurfaceDark.copy(alpha = 0.92f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, AntiqueBrass)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (cutter.isHuman) "Cut the Deck" else "${cutter.fullName} Cuts the Deck",
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = AntiqueBrassBright
                )
                Text(
                    text = if (cutter.isHuman) {
                        "Right of dealer (${dealer.fullName}) · $displayCut / ${52 - displayCut}"
                    } else {
                        "Right of dealer (${dealer.fullName})"
                    },
                    fontFamily = InterFontFamily,
                    fontSize = 10.sp,
                    color = IvoryTextMuted
                )
            }

            // Animated split 52-card deck
            Box(
                modifier = Modifier
                    .size(width = 200.dp, height = 96.dp)
                    .clickable(enabled = isHumanCut) { onSouthCutConfirmed(displayCut) },
                contentAlignment = Alignment.Center
            ) {
                // Bottom half
                Box(
                    modifier = Modifier
                        .offset(x = bottomHalfX, y = bottomHalfY)
                        .zIndex(if (isAnimating) 2f else 1f),
                    contentAlignment = Alignment.Center
                ) {
                    repeat(bottomLayers) { i ->
                        PlayingCardBack(
                            mode = mode,
                            width = 52.dp,
                            height = 72.dp,
                            modifier = Modifier.offset(x = (i * 1.4f).dp, y = (-i * 1.8f).dp)
                        )
                    }
                }
                // Top half
                Box(
                    modifier = Modifier
                        .offset(x = topHalfX, y = topHalfY)
                        .zIndex(if (isAnimating) 1f else 2f),
                    contentAlignment = Alignment.Center
                ) {
                    repeat(topLayers) { i ->
                        PlayingCardBack(
                            mode = mode,
                            width = 52.dp,
                            height = 72.dp,
                            modifier = Modifier.offset(x = (-i * 1.2f).dp, y = (-i * 2.1f).dp)
                        )
                    }
                }
            }

            if (cutter.isHuman) {
                Slider(
                    value = sliderVal,
                    onValueChange = { sliderVal = it },
                    valueRange = 8f..44f,
                    enabled = !isAnimating,
                    colors = SliderDefaults.colors(
                        thumbColor = AntiqueBrassBright,
                        activeTrackColor = AntiqueBrass,
                        inactiveTrackColor = BrassBorderSubtle
                    ),
                    modifier = Modifier
                        .width(210.dp)
                        .height(28.dp)
                        .testTag("deck_cut_slider")
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { onSouthCutConfirmed(displayCut) },
                        enabled = !isAnimating,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AntiqueBrass,
                            contentColor = ClubBaizeDeep
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("confirm_cut_button")
                    ) {
                        Text(
                            text = if (isAnimating) "Cutting…" else "Cut & Deal",
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Splitting deck…",
                    fontFamily = PlayfairDisplayFontFamily,
                    fontStyle = FontStyle.Italic,
                    fontSize = 11.sp,
                    color = IvoryText
                )
            }
        }
    }
}
