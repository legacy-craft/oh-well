package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.Card
import com.example.game.GameMode
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.AntiqueBrassBright
import com.example.ui.theme.BurgundyBackDark
import com.example.ui.theme.BurgundyBackLight
import com.example.ui.theme.ClassicClubRed
import com.example.ui.theme.ClassicInkBlack
import com.example.ui.theme.ClubGreenBackDark
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.IvoryCardBg
import com.example.ui.theme.IvoryCardEdge
import com.example.ui.theme.IvoryInnerFrame
import com.example.ui.theme.LibreBaskervilleFontFamily
import com.example.ui.theme.ModernBackAccent
import com.example.ui.theme.ModernBackNavy
import com.example.ui.theme.ModernCardBg
import com.example.ui.theme.ModernCardEdge
import com.example.ui.theme.ModernInkBlack
import com.example.ui.theme.ModernSuitRed

@Composable
fun PlayingCardFace(
    card: Card,
    mode: GameMode,
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
    isPlayable: Boolean = true,
    isHighlighted: Boolean = false,
    showExposedTrumpBadge: Boolean = false,
    compactIndices: Boolean = false
) {
    val isClassic = mode == GameMode.CLASSIC_1930
    val cardBg = if (isClassic) IvoryCardBg else ModernCardBg
    val borderColor = when {
        isHighlighted -> AntiqueBrassBright
        showExposedTrumpBadge -> AntiqueBrass
        isClassic -> IvoryCardEdge
        else -> ModernCardEdge
    }
    val borderWidth = if (isHighlighted || showExposedTrumpBadge) 2.dp else 1.dp
    val suitColor = if (card.suit.isRed) {
        if (isClassic) ClassicClubRed else ModernSuitRed
    } else {
        if (isClassic) ClassicInkBlack else ModernInkBlack
    }
    val fontFamily = if (isClassic) LibreBaskervilleFontFamily else InterFontFamily
    val cornerRadius = (width.value * 0.11f).coerceIn(5f, 10f).dp
    val shape = RoundedCornerShape(cornerRadius)

    val rankSize = if (compactIndices) {
        (width.value * 0.25f).coerceIn(10f, 15f).sp
    } else {
        (width.value * 0.27f).coerceIn(11f, 18f).sp
    }
    val smallSuitSize = (width.value * 0.22f).coerceIn(9f, 15f).sp
    val centerSuitSize = (width.value * 0.50f).coerceIn(16f, 34f).sp

    Surface(
        modifier = modifier
            .size(width = width, height = height)
            .shadow(
                elevation = if (isHighlighted) 8.dp else if (isPlayable) 4.dp else 1.dp,
                shape = shape,
                ambientColor = Color.Black,
                spotColor = Color.Black
            )
            .alpha(if (isPlayable) 1f else 0.54f),
        shape = shape,
        color = cardBg,
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Classic 1930 subtle sepia inner border frame
            if (isClassic) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding((width.value * 0.06f).coerceIn(2f, 4f).dp)
                ) {
                    drawRoundRect(
                        color = IvoryInnerFrame,
                        cornerRadius = CornerRadius(6f, 6f),
                        style = Stroke(width = 1.2f)
                    )
                }
            }

            // Top-left index (always crisp & legible, great when fanned in hand)
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = (width.value * 0.08f).coerceIn(2.5f, 5f).dp, top = (height.value * 0.04f).coerceIn(2f, 4f).dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy((-3).dp)
            ) {
                Text(
                    text = card.rank.label,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = rankSize,
                    lineHeight = rankSize,
                    color = suitColor,
                    maxLines = 1
                )
                Text(
                    text = card.suit.symbol,
                    fontSize = smallSuitSize,
                    lineHeight = smallSuitSize,
                    color = suitColor,
                    maxLines = 1
                )
            }

            // Center emblem
            if (!compactIndices) {
                Text(
                    text = card.suit.symbol,
                    fontSize = centerSuitSize,
                    color = suitColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Bottom-right subtle mirrored index (compact mode keeps top-left dominant)
            if (width >= 48.dp) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            end = (width.value * 0.08f).coerceIn(2.5f, 5f).dp,
                            bottom = (height.value * 0.04f).coerceIn(2f, 4f).dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy((-3).dp)
                ) {
                    Text(
                        text = card.suit.symbol,
                        fontSize = (smallSuitSize.value * 0.85f).sp,
                        lineHeight = (smallSuitSize.value * 0.85f).sp,
                        color = suitColor,
                        maxLines = 1
                    )
                }
            }

            // Visual badge for the dealer's turned-up trump card in Classic 1930 until played
            if (showExposedTrumpBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 3.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(AntiqueBrass)
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "TRUMP",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 7.sp,
                        color = Color(0xFF1A140B),
                        letterSpacing = 0.4.sp
                    )
                }
            }
        }
    }
}

@Composable
fun PlayingCardBack(
    mode: GameMode,
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier
) {
    val isClassic = mode == GameMode.CLASSIC_1930
    val shape = RoundedCornerShape((width.value * 0.11f).coerceIn(4f, 8f).dp)
    val frameColor = if (isClassic) IvoryCardBg else ModernCardBg
    val mainBack = if (isClassic) BurgundyBackDark else ModernBackNavy
    val accent = if (isClassic) AntiqueBrass else ModernBackAccent

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .shadow(2.dp, shape)
            .clip(shape)
            .background(frameColor)
            .border(1.dp, if (isClassic) IvoryCardEdge else ModernCardEdge, shape)
            .padding(2.5.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(4.dp))
                .background(mainBack)
        ) {
            if (isClassic) {
                // Dark club-green & burgundy geometric diamond lattice
                val step = 10f
                var y = 0f
                while (y < size.height) {
                    var x = 0f
                    while (x < size.width) {
                        drawLine(
                            color = ClubGreenBackDark.copy(alpha = 0.7f),
                            start = Offset(x, y + step / 2f),
                            end = Offset(x + step / 2f, y),
                            strokeWidth = 1.2f
                        )
                        drawLine(
                            color = BurgundyBackLight.copy(alpha = 0.6f),
                            start = Offset(x + step / 2f, y),
                            end = Offset(x + step, y + step / 2f),
                            strokeWidth = 1.2f
                        )
                        x += step
                    }
                    y += step
                }
                drawRoundRect(
                    color = accent.copy(alpha = 0.85f),
                    topLeft = Offset(3f, 3f),
                    size = Size(size.width - 6f, size.height - 6f),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(width = 1.4f)
                )
            } else {
                // Clean contemporary minimal card back
                drawRoundRect(
                    color = accent.copy(alpha = 0.55f),
                    topLeft = Offset(4f, 4f),
                    size = Size(size.width - 8f, size.height - 8f),
                    cornerRadius = CornerRadius(5f, 5f),
                    style = Stroke(width = 1.5f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = size.minDimension * 0.22f,
                    center = Offset(size.width / 2f, size.height / 2f)
                )
            }
        }
    }
}
