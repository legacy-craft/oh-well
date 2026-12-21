package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.game.GameMode
import com.example.game.Seat
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.AntiqueBrassBright
import com.example.ui.theme.BrassBorderSubtle
import com.example.ui.theme.ClubSurfaceDark
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.IvoryText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Immutable
private data class FlyingDealCard(
    val step: Int,
    val seat: Seat
)

private const val DEAL_FLIGHT_LIFETIME_MS = 280L

/**
 * Center face-down deck stack and animated card-by-card clockwise deal toward N, E, S, W
 * using `animateDpAsState` + `spring(dampingRatio = 0.7f, stiffness = 420f)` on X and Y.
 * Keeps briefly overlapping in-flight cards alive so fast deal speeds never clip mid-air.
 */
@Composable
fun TableDealingDeck(
    mode: GameMode,
    targetSeat: Seat?,
    dealingStepIndex: Int,
    dealtTotal: Int,
    compactLayout: Boolean,
    modifier: Modifier = Modifier
) {
    val stackW = if (compactLayout) 44.dp else 54.dp
    val stackH = if (compactLayout) 62.dp else 76.dp
    val flyW = if (compactLayout) 38.dp else 46.dp
    val flyH = if (compactLayout) 54.dp else 64.dp
    val deckYOffset = if (compactLayout) (-20).dp else (-10).dp

    // Show actual remaining deck thickness (empties completely on Classic 52-card deal, leaves talon in Modern)
    val remainingInPack = (52 - dealtTotal).coerceAtLeast(0)
    val layers = if (remainingInPack == 0) 0 else ((remainingInPack + 12) / 13).coerceIn(1, 5)

    val activeFlights = remember { mutableStateListOf<FlyingDealCard>() }
    val flightScope = rememberCoroutineScope()
    LaunchedEffect(dealingStepIndex, targetSeat) {
        if (dealingStepIndex <= 0 || targetSeat == null) {
            activeFlights.clear()
            return@LaunchedEffect
        }
        val entry = FlyingDealCard(dealingStepIndex, targetSeat)
        if (activeFlights.none { it.step == entry.step }) {
            activeFlights.add(entry)
            while (activeFlights.size > 6) {
                activeFlights.removeAt(0)
            }
            flightScope.launch {
                delay(DEAL_FLIGHT_LIFETIME_MS)
                activeFlights.remove(entry)
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Static center deck stack (shrinks subtly as cards are dealt)
        repeat(layers) { i ->
            PlayingCardBack(
                mode = mode,
                width = stackW,
                height = stackH,
                modifier = Modifier.offset(
                    x = (-i * 1.4f).dp,
                    y = deckYOffset + (-i * 1.8f).dp
                )
            )
        }

        val sideTargetX = (maxWidth * 0.5f - if (compactLayout) 34.dp else 44.dp).coerceAtLeast(48.dp)
        val northTargetY = -(maxHeight * 0.5f + 22.dp)
        val southTargetY = maxHeight * 0.5f + 34.dp

        // Animated face-down cards flying clockwise from the center stack to each receiving seat
        activeFlights.forEachIndexed { idx, flight ->
            val destX: Dp
            val destY: Dp
            when (flight.seat) {
                Seat.NORTH -> {
                    destX = 0.dp
                    destY = northTargetY
                }
                Seat.EAST -> {
                    destX = sideTargetX
                    destY = 0.dp
                }
                Seat.SOUTH -> {
                    destX = 0.dp
                    destY = southTargetY
                }
                Seat.WEST -> {
                    destX = -sideTargetX
                    destY = 0.dp
                }
            }

            key(flight.step) {
                var launched by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    launched = true
                }
                val animX by animateDpAsState(
                    targetValue = if (launched) destX else 0.dp,
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
                    label = "deal_card_x"
                )
                val animY by animateDpAsState(
                    targetValue = if (launched) destY else deckYOffset,
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
                    label = "deal_card_y"
                )
                val fadeAlpha by animateFloatAsState(
                    targetValue = if (launched) 0f else 1f,
                    animationSpec = tween(durationMillis = 85, delayMillis = 190),
                    label = "deal_card_alpha"
                )
                PlayingCardBack(
                    mode = mode,
                    width = flyW,
                    height = flyH,
                    modifier = Modifier
                        .offset(x = animX, y = animY)
                        .graphicsLayer { alpha = fadeAlpha }
                        .zIndex(10f + idx * 0.1f)
                )
            }
        }
    }
}

/**
 * Compact bottom-center status pill ("Dealing X / N") paired with an accessible "Skip" button.
 */
@Composable
fun DealingPillBar(
    dealtTotal: Int,
    totalCards: Int,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            color = ClubSurfaceDark.copy(alpha = 0.90f),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, BrassBorderSubtle),
            modifier = Modifier
                .widthIn(min = 112.dp)
                .testTag("dealing_status_pill")
        ) {
            Text(
                text = "Dealing $dealtTotal / $totalCards",
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = IvoryText,
                    fontFeatureSettings = "tnum",
                    textAlign = TextAlign.Center
                ),
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("skip_dealing_button")
                .semantics { contentDescription = "Skip dealing animation" }
                .clickable(onClick = onSkip),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = AntiqueBrass.copy(alpha = 0.22f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.2.dp, AntiqueBrassBright)
            ) {
                Text(
                    text = "Skip",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = AntiqueBrassBright,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}
