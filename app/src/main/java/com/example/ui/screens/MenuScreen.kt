package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.game.BotDifficulty
import com.example.game.Card
import com.example.game.GameMode
import com.example.game.GameSpeed
import com.example.game.GameUiState
import com.example.game.Rank
import com.example.game.Suit
import com.example.ui.components.PlayingCardBack
import com.example.ui.components.PlayingCardFace
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.AntiqueBrassBright
import com.example.ui.theme.BrassBorderSubtle
import com.example.ui.theme.ClubBaizeDeep
import com.example.ui.theme.ClubSurfaceDark
import com.example.ui.theme.ClubSurfaceElevated
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.IvoryText
import com.example.ui.theme.IvoryTextMuted
import com.example.ui.theme.PlayfairDisplayFontFamily

@Composable
fun MenuScreen(
    state: GameUiState,
    onSelectMode: (GameMode) -> Unit,
    onSelectDifficulty: (BotDifficulty) -> Unit,
    onSelectSpeed: (GameSpeed) -> Unit,
    onStartMatch: () -> Unit,
    onOpenStats: () -> Unit,
    onToggleMute: () -> Unit,
    onExitApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Green baize wool background texture
        Image(
            painter = painterResource(id = R.drawable.img_club_felt),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color.Transparent, ClubBaizeDeep.copy(alpha = 0.62f))
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            val isCompactHeight = maxHeight < 460.dp
            val useSideBySide = maxWidth >= 560.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Header: Crest + Title
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_oh_well_crest_vector),
                        contentDescription = "Oh! Well Club Crest",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(if (isCompactHeight) 52.dp else 62.dp)
                            .clip(CircleShape)
                            .background(ClubBaizeDeep)
                    )
                    Column {
                        Text(
                            text = "Oh! Well",
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isCompactHeight) 28.sp else 36.sp,
                            lineHeight = if (isCompactHeight) 30.sp else 38.sp,
                            color = AntiqueBrassBright
                        )
                        Text(
                            text = "B. C. Westall · English Club Game · Circa 1930 · 100% Offline",
                            fontFamily = PlayfairDisplayFontFamily,
                            fontStyle = FontStyle.Italic,
                            fontSize = if (isCompactHeight) 11.sp else 12.sp,
                            color = IvoryTextMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 12.dp else 18.dp))

                // Mode Selection Cards (side-by-side on landscape, stacked on narrow portrait)
                if (useSideBySide) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 780.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GameMode.entries.forEach { mode ->
                            ModeCard(
                                mode = mode,
                                selected = state.mode == mode,
                                compact = isCompactHeight,
                                onClick = { onSelectMode(mode) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 420.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GameMode.entries.forEach { mode ->
                            ModeCard(
                                mode = mode,
                                selected = state.mode == mode,
                                compact = false,
                                onClick = { onSelectMode(mode) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 16.dp))

                // Difficulty selector row
                Surface(
                    color = ClubSurfaceDark.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BrassBorderSubtle)
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Bot Level",
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = AntiqueBrass
                        )
                        BotDifficulty.entries.forEach { diff ->
                            val active = state.difficulty == diff
                            Surface(
                                color = if (active) AntiqueBrass else ClubSurfaceElevated,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (active) AntiqueBrassBright else BrassBorderSubtle),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("difficulty_${diff.name.lowercase()}")
                                    .clickable { onSelectDifficulty(diff) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = diff.label,
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (active) ClubBaizeDeep else IvoryText
                                    )
                                    Text(
                                        text = when (diff) {
                                            BotDifficulty.EASY -> "Heuristic"
                                            BotDifficulty.MEDIUM -> "Counting"
                                            BotDifficulty.HARD -> "Monte Carlo"
                                            BotDifficulty.MIXED -> "Club mix"
                                        },
                                        fontFamily = InterFontFamily,
                                        fontSize = 9.sp,
                                        color = if (active) ClubBaizeDeep.copy(alpha = 0.82f) else IvoryTextMuted
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 6.dp else 10.dp))

                // Table pace selector (default Club = ~2x slower & calmer than before)
                Surface(
                    color = ClubSurfaceDark.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BrassBorderSubtle)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Table Pace",
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            color = AntiqueBrass
                        )
                        GameSpeed.entries.forEach { sp ->
                            val active = state.gameSpeed == sp
                            Surface(
                                color = if (active) AntiqueBrass else ClubSurfaceElevated,
                                shape = RoundedCornerShape(7.dp),
                                border = BorderStroke(1.dp, if (active) AntiqueBrassBright else BrassBorderSubtle),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("speed_${sp.name.lowercase()}")
                                    .clickable { onSelectSpeed(sp) }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = sp.label,
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (active) ClubBaizeDeep else IvoryText
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 16.dp))

                // Primary Action Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onOpenStats,
                        border = BorderStroke(1.dp, AntiqueBrass),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = IvoryText),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("open_stats_button")
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_bar_chart),
                            contentDescription = null,
                            tint = AntiqueBrass,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Statistics", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }

                    Button(
                        onClick = onStartMatch,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AntiqueBrass,
                            contentColor = ClubBaizeDeep
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("start_game_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Deal & Play",
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Cryptographic Fisher-Yates shuffle · Four seats (N, E, S, W)",
                    fontFamily = InterFontFamily,
                    fontSize = 10.sp,
                    color = IvoryTextMuted.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center
                )
            }

            // Top-right mute & exit toolbar rendered above scrollable Column so taps are never intercepted
            Surface(
                color = ClubSurfaceDark.copy(alpha = 0.85f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BrassBorderSubtle),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .zIndex(2f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier.testTag("menu_mute_button")
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (state.isMuted) R.drawable.ic_volume_off else R.drawable.ic_volume_up
                            ),
                            contentDescription = if (state.isMuted) "Unmute audio" else "Mute audio",
                            tint = if (state.isMuted) IvoryTextMuted else AntiqueBrassBright,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(
                        onClick = onExitApp,
                        modifier = Modifier.testTag("menu_exit_button")
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_exit_app),
                            contentDescription = "Exit Oh! Well",
                            tint = IvoryTextMuted,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeCard(
    mode: GameMode,
    selected: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isClassic = mode == GameMode.CLASSIC_1930
    Surface(
        modifier = modifier
            .testTag("mode_${mode.name.lowercase()}")
            .clickable(onClick = onClick),
        color = if (selected) ClubSurfaceElevated else ClubSurfaceDark.copy(alpha = 0.84f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) AntiqueBrassBright else BrassBorderSubtle
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = if (compact) 8.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Differentiated mini card preview (ivory serif club vs pure white modern)
            Box(
                modifier = Modifier.size(width = 58.dp, height = 62.dp),
                contentAlignment = Alignment.Center
            ) {
                PlayingCardBack(
                    mode = mode,
                    width = 36.dp,
                    height = 50.dp,
                    modifier = Modifier
                        .offset(x = (-10).dp, y = 2.dp)
                        .rotate(-10f)
                )
                PlayingCardFace(
                    card = if (isClassic) Card(Suit.SPADES, Rank.ACE) else Card(Suit.HEARTS, Rank.QUEEN),
                    mode = mode,
                    width = 38.dp,
                    height = 52.dp,
                    modifier = Modifier
                        .offset(x = 8.dp, y = (-2).dp)
                        .rotate(7f)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = mode.title,
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 14.sp else 16.sp,
                        color = if (selected) AntiqueBrassBright else IvoryText
                    )
                    if (isClassic) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(AntiqueBrass.copy(alpha = 0.22f))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "DEFAULT",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp,
                                color = AntiqueBrassBright
                            )
                        }
                    }
                }
                Text(
                    text = if (isClassic) {
                        "All 52 cards (13 each) · Dealer's last card turns up for trump · No hook · First to 100 pts"
                    } else {
                        "19 hands (10 → 1 → 10) · Talon card sets trump · Dealer hook active · Highest score wins"
                    },
                    fontFamily = InterFontFamily,
                    fontSize = if (compact) 10.sp else 11.sp,
                    lineHeight = if (compact) 13.sp else 15.sp,
                    color = IvoryTextMuted
                )
            }
        }
    }
}
