package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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

/**
 * Clean, overlap-free playing card face with generous breathing room:
 * - Single bold top-left rank (no duplicate tiny suit symbols underneath or in the bottom corner)
 * - Balanced single center suit glyph positioned strictly below the rank header
 * - Differentiated classic 1930 warm ivory serif vs modern crisp white sans-serif
 */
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

    val rankSize = (width.value * (if (compactIndices) 0.30f else 0.31f)).coerceIn(11f, 19f).sp
    val centerSuitSize = (width.value * 0.42f).coerceIn(15f, 28f).sp
    val padH = (width.value * 0.11f).coerceIn(3f, 6f).dp
    val padTop = (height.value * 0.06f).coerceIn(2.5f, 5f).dp

    Surface(
        modifier = modifier
            .size(width = width, height = height)
            .shadow(
                elevation = if (isHighlighted) 8.dp else if (isPlayable) 4.dp else 1.dp,
                shape = shape,
                ambientColor = Color.Black,
                spotColor = Color.Black
            )
            .alpha(if (isPlayable) 1f else 0.50f),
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
                        .padding((width.value * 0.06f).coerceIn(2f, 3.5f).dp)
                ) {
                    drawRoundRect(
                        color = IvoryInnerFrame,
                        cornerRadius = CornerRadius(5f, 5f),
                        style = Stroke(width = 1.1f)
                    )
                }
            }

            // Strictly separated two-zone vertical layout: rank top-left, single suit centered below
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = padH, vertical = padTop),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = card.rank.label,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = rankSize,
                    lineHeight = rankSize,
                    color = suitColor,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth()
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(bottom = if (showExposedTrumpBadge) 10.dp else 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = card.suit.symbol,
                        fontSize = centerSuitSize,
                        lineHeight = centerSuitSize,
                        color = suitColor,
                        textAlign = TextAlign.Center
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
