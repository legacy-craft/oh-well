package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.game.Card
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.GameUiState
import com.example.game.Seat
import com.example.ui.components.CompactBidSelector
import com.example.ui.components.DealingPillBar
import com.example.ui.components.DeckCutOverlay
import com.example.ui.components.ExitConfirmOverlay
import com.example.ui.components.GameOverOverlay
import com.example.ui.components.HandSummaryBanner
import com.example.ui.components.PlayerBadge
import com.example.ui.components.PlayingCardFace
import com.example.ui.components.TableDealingDeck
import com.example.ui.components.TrumpIndicator
import com.example.ui.theme.AntiqueBrass
import com.example.ui.theme.AntiqueBrassBright
import com.example.ui.theme.BrassBorderSubtle
import com.example.ui.theme.ClubBaizeDeep
import com.example.ui.theme.ClubOverlayScrim
import com.example.ui.theme.ClubSurfaceDark
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.IvoryText
import com.example.ui.theme.IvoryTextMuted

@Composable
fun GameTableScreen(
    state: GameUiState,
    onTrumpTap: () -> Unit,
    onOpenScorepad: () -> Unit,
    onToggleMute: () -> Unit,
    onReturnMenu: () -> Unit,
    onCancelExit: () -> Unit,
    onConfirmExit: () -> Unit,
    onSelectBid: (Int) -> Unit,
    onCutDeck: (Int) -> Unit,
    onSkipDealing: () -> Unit,
    onPlayCard: (Card) -> Unit,
    onNextHand: () -> Unit,
    onNewMatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        when {
            state.showExitConfirm -> onCancelExit()
            state.showScorepad -> onOpenScorepad()
            else -> onReturnMenu()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Club green wool baize background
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
                        colors = listOf(Color.Transparent, ClubBaizeDeep.copy(alpha = 0.55f))
                    )
                )
        )
        // Subtle brass club table pinstripe oval
        Canvas(modifier = Modifier.fillMaxSize()) {
            val insetX = size.width * 0.045f
            val insetY = size.height * 0.055f
            drawRoundRect(
                color = AntiqueBrass.copy(alpha = 0.16f),
                topLeft = Offset(insetX, insetY),
                size = Size(size.width - insetX * 2, size.height - insetY * 2),
                cornerRadius = CornerRadius(64f, 64f),
                style = Stroke(width = 2f)
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            val compactLayout = maxHeight < 430.dp || maxWidth < 600.dp
            val isDealing = state.phase == GamePhase.DEALING

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // ===== TOP PERIMETER BAR =====
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp)
                ) {
                    // Left: Trump suit indicator (5 rapid taps -> Audit Easter Egg)
                    TrumpIndicator(
                        trumpSuit = state.trumpSuit,
                        trumpCard = state.trumpCard,
                        mode = state.mode,
                        handNumber = state.handNumber,
                        cardsInHand = state.cardsInHand,
                        isTieBreaker = state.isTieBreaker,
                        diagnosticActive = state.diagnosticMode,
                        hideTrump = state.phase == GamePhase.CUTTING || isDealing,
                        onTap = onTrumpTap,
                        modifier = Modifier.align(Alignment.CenterStart)
                    )

                    // Center: North seat badge + compact card backs
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        PlayerBadge(
                            seat = Seat.NORTH,
                            isDealer = state.dealer == Seat.NORTH,
                            isCurrentTurn = state.currentTurn == Seat.NORTH && (state.phase == GamePhase.BIDDING || state.phase == GamePhase.PLAYING),
                            bid = state.bids[Seat.NORTH],
                            tricksWon = state.tricksWon[Seat.NORTH] ?: 0,
                            totalScore = state.totalScores[Seat.NORTH] ?: 0,
                            showOhWellFlash = Seat.NORTH in state.ohWellFlashes,
                            showSadTromboneBadge = Seat.NORTH in state.sadTromboneSeats,
                            compact = compactLayout,
                            dealingCardsCount = if (isDealing) (state.dealingDealtCounts[Seat.NORTH] ?: 0) else null,
                            dealingTotalPerSeat = state.cardsInHand,
                            isReceivingDeal = isDealing && state.dealingTargetSeat == Seat.NORTH
                        )
                    }

                    // Right: Two compact primary icons (Scribe's Notebook + Mute) & small Home
                    Row(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = ClubSurfaceDark.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BrassBorderSubtle)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onOpenScorepad,
                                    modifier = Modifier.testTag("open_scorepad_button")
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_scorepad),
                                        contentDescription = "Open scribe scorepad",
                                        tint = AntiqueBrassBright,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onToggleMute,
                                    modifier = Modifier.testTag("table_mute_button")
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
                                    onClick = onReturnMenu,
                                    modifier = Modifier.testTag("return_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Home,
                                        contentDescription = "Return to main menu",
                                        tint = IvoryTextMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // ===== MIDDLE TABLE ARENA: West | Center Trick & Bid Selector | East =====
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .zIndex(if (isDealing) 2f else 0f)
                ) {
                    // West seat badge (left edge)
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 2.dp),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PlayerBadge(
                            seat = Seat.WEST,
                            isDealer = state.dealer == Seat.WEST,
                            isCurrentTurn = state.currentTurn == Seat.WEST && (state.phase == GamePhase.BIDDING || state.phase == GamePhase.PLAYING),
                            bid = state.bids[Seat.WEST],
                            tricksWon = state.tricksWon[Seat.WEST] ?: 0,
                            totalScore = state.totalScores[Seat.WEST] ?: 0,
                            showOhWellFlash = Seat.WEST in state.ohWellFlashes,
                            showSadTromboneBadge = Seat.WEST in state.sadTromboneSeats,
                            compact = compactLayout,
                            dealingCardsCount = if (isDealing) (state.dealingDealtCounts[Seat.WEST] ?: 0) else null,
                            dealingTotalPerSeat = state.cardsInHand,
                            isReceivingDeal = isDealing && state.dealingTargetSeat == Seat.WEST
                        )
                        // Visual indicator if West is dealer holding exposed trump card in Classic 1930
                        ExposedDealerCardChip(state = state, seat = Seat.WEST)
                    }

                    // East seat badge (right edge)
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 2.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PlayerBadge(
                            seat = Seat.EAST,
                            isDealer = state.dealer == Seat.EAST,
                            isCurrentTurn = state.currentTurn == Seat.EAST && (state.phase == GamePhase.BIDDING || state.phase == GamePhase.PLAYING),
                            bid = state.bids[Seat.EAST],
                            tricksWon = state.tricksWon[Seat.EAST] ?: 0,
                            totalScore = state.totalScores[Seat.EAST] ?: 0,
                            showOhWellFlash = Seat.EAST in state.ohWellFlashes,
                            showSadTromboneBadge = Seat.EAST in state.sadTromboneSeats,
                            compact = compactLayout,
                            dealingCardsCount = if (isDealing) (state.dealingDealtCounts[Seat.EAST] ?: 0) else null,
                            dealingTotalPerSeat = state.cardsInHand,
                            isReceivingDeal = isDealing && state.dealingTargetSeat == Seat.EAST
                        )
                        ExposedDealerCardChip(state = state, seat = Seat.EAST)
                    }

                    if (isDealing) {
                        // Live on-table center deck + animated flying card toward N/E/S/W
                        TableDealingDeck(
                            mode = state.mode,
                            targetSeat = state.dealingTargetSeat,
                            dealingStepIndex = state.dealingStepIndex,
                            dealtTotal = state.dealingTotalDealt,
                            compactLayout = compactLayout,
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(6f)
                        )

                        // Bottom-center compact Dealing X / N pill + Skip button
                        DealingPillBar(
                            dealtTotal = state.dealingTotalDealt,
                            totalCards = state.dealingTotalCards,
                            onSkip = onSkipDealing,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 2.dp)
                                .zIndex(12f)
                        )
                    } else {
                        // Center Trick Arena + Floating Bid Selector ABOVE center
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            // Subtle status pill (keeps center airy & readable)
                            if (state.phase != GamePhase.HAND_SUMMARY && state.phase != GamePhase.GAME_OVER) {
                                val isSouthBidding = state.phase == GamePhase.BIDDING && state.currentTurn == Seat.SOUTH
                                if (isSouthBidding) {
                                    CompactBidSelector(
                                        maxBid = state.cardsInHand,
                                        forbiddenBid = state.forbiddenBidForCurrentSeat,
                                        currentBidsSum = state.bids.values.sum(),
                                        onSelectBid = onSelectBid,
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                } else {
                                    Surface(
                                        color = ClubSurfaceDark.copy(alpha = 0.72f),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(0.8.dp, BrassBorderSubtle),
                                        modifier = Modifier.padding(bottom = 2.dp)
                                    ) {
                                        Text(
                                            text = state.statusMessage,
                                            fontFamily = InterFontFamily,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 11.sp,
                                            color = if (state.currentTurn == Seat.SOUTH) AntiqueBrassBright else IvoryText,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            // Exposed North dealer card badge if Classic 1930
                            ExposedDealerCardChip(state = state, seat = Seat.NORTH)

                            // Trick area (4 cardinal slots)
                            val trickCardW = if (compactLayout) 50.dp else 62.dp
                            val trickCardH = if (compactLayout) 70.dp else 86.dp
                            TrickCompassZone(
                                state = state,
                                cardW = trickCardW,
                                cardH = trickCardH,
                                compact = compactLayout
                            )
                        }
                    }
                }

                // ===== BOTTOM BAND (SOUTH — HUMAN PLAYER) =====
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Compact inline South status strip
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlayerBadge(
                            seat = Seat.SOUTH,
                            isDealer = state.dealer == Seat.SOUTH,
                            isCurrentTurn = state.currentTurn == Seat.SOUTH && (state.phase == GamePhase.BIDDING || state.phase == GamePhase.PLAYING),
                            bid = state.bids[Seat.SOUTH],
                            tricksWon = state.tricksWon[Seat.SOUTH] ?: 0,
                            totalScore = state.totalScores[Seat.SOUTH] ?: 0,
                            showOhWellFlash = Seat.SOUTH in state.ohWellFlashes,
                            showSadTromboneBadge = Seat.SOUTH in state.sadTromboneSeats,
                            compact = true,
                            dealingCardsCount = if (isDealing) (state.dealingDealtCounts[Seat.SOUTH] ?: 0) else null,
                            dealingTotalPerSeat = state.cardsInHand,
                            isReceivingDeal = isDealing && state.dealingTargetSeat == Seat.SOUTH
                        )
                        if (state.phase == GamePhase.PLAYING && state.currentTurn == Seat.SOUTH) {
                            Text(
                                text = "Tap a lit card to play",
                                fontFamily = InterFontFamily,
                                fontSize = 11.sp,
                                color = AntiqueBrassBright
                            )
                        }
                    }

                    // Single well-spaced, easy-to-tap horizontal card row (even with 13 cards!)
                    SouthHandSingleRow(
                        hand = state.hands[Seat.SOUTH].orEmpty(),
                        playableCards = state.southPlayableCards,
                        isMyTurnToPlay = state.phase == GamePhase.PLAYING && state.currentTurn == Seat.SOUTH,
                        mode = state.mode,
                        dealerIsSouth = state.dealer == Seat.SOUTH,
                        trumpCard = state.trumpCard,
                        compactHeight = compactLayout,
                        onPlayCard = onPlayCard
                    )
                }
            }
        }

        // ===== FULL-SCREEN CENTERED MODAL OVERLAYS (never clipped by middle row height!) =====
        val hasCenterModal = state.showExitConfirm ||
            state.phase == GamePhase.CUTTING ||
            (state.phase == GamePhase.HAND_SUMMARY && state.lastHandSummaryRecord != null) ||
            state.phase == GamePhase.GAME_OVER

        if (hasCenterModal) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ClubOverlayScrim)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .zIndex(20f),
                contentAlignment = Alignment.Center
            ) {
                when {
                    state.showExitConfirm -> ExitConfirmOverlay(
                        onCancel = onCancelExit,
                        onConfirmLeave = onConfirmExit
                    )
                    state.phase == GamePhase.CUTTING -> DeckCutOverlay(
                        mode = state.mode,
                        dealer = state.dealer,
                        cutter = state.cutter,
                        targetCutIndex = state.cutIndex,
                        isAnimating = state.isCutAnimating,
                        onSouthCutConfirmed = onCutDeck
                    )
                    state.phase == GamePhase.HAND_SUMMARY && state.lastHandSummaryRecord != null -> HandSummaryBanner(
                        record = state.lastHandSummaryRecord,
                        mode = state.mode,
                        onNextHand = onNextHand,
                        onOpenScorepad = onOpenScorepad
                    )
                    state.phase == GamePhase.GAME_OVER -> GameOverOverlay(
                        mode = state.mode,
                        winners = state.winners,
                        totalScores = state.totalScores,
                        onNewMatch = onNewMatch,
                        onOpenScorepad = onOpenScorepad,
                        onMainMenu = onConfirmExit
                    )
                }
            }
        }
    }
}

@Composable
private fun TrickCompassZone(
    state: GameUiState,
    cardW: Dp,
    cardH: Dp,
    compact: Boolean
) {
    val trickBySeat = state.currentTrick.associateBy { it.seat }
    val zoneW = if (compact) 216.dp else 258.dp
    val zoneH = if (compact) 116.dp else 152.dp
    val offsetX = if (compact) 68.dp else 74.dp
    val offsetY = if (compact) 19.dp else 28.dp

    Box(
        modifier = Modifier.size(width = zoneW, height = zoneH),
        contentAlignment = Alignment.Center
    ) {
        // North card
        trickBySeat[Seat.NORTH]?.let { play ->
            PlayingCardFace(
                card = play.card,
                mode = state.mode,
                width = cardW,
                height = cardH,
                isHighlighted = state.lastWinningCard == play.card,
                modifier = Modifier.offset(y = -offsetY)
            )
        }
        // West card
        trickBySeat[Seat.WEST]?.let { play ->
            PlayingCardFace(
                card = play.card,
                mode = state.mode,
                width = cardW,
                height = cardH,
                isHighlighted = state.lastWinningCard == play.card,
                modifier = Modifier.offset(x = -offsetX)
            )
        }
        // East card
        trickBySeat[Seat.EAST]?.let { play ->
            PlayingCardFace(
                card = play.card,
                mode = state.mode,
                width = cardW,
                height = cardH,
                isHighlighted = state.lastWinningCard == play.card,
                modifier = Modifier.offset(x = offsetX)
            )
        }
        // South card
        trickBySeat[Seat.SOUTH]?.let { play ->
            PlayingCardFace(
                card = play.card,
                mode = state.mode,
                width = cardW,
                height = cardH,
                isHighlighted = state.lastWinningCard == play.card,
                modifier = Modifier.offset(y = offsetY)
            )
        }
    }
}

@Composable
private fun ExposedDealerCardChip(
    state: GameUiState,
    seat: Seat
) {
    val trumpCard = state.trumpCard
    val show = state.mode == GameMode.CLASSIC_1930 &&
        state.dealer == seat &&
        trumpCard != null &&
        trumpCard.isExposedTrump &&
        (state.hands[seat]?.contains(trumpCard) == true)

    if (show && trumpCard != null) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .background(ClubSurfaceDark.copy(alpha = 0.88f), RoundedCornerShape(6.dp))
                .padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            PlayingCardFace(
                card = trumpCard,
                mode = state.mode,
                width = 30.dp,
                height = 42.dp,
                showExposedTrumpBadge = false,
                compactIndices = true
            )
            Column {
                Text(
                    text = "TURN-UP",
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.sp,
                    color = AntiqueBrassBright
                )
                Text(
                    text = "TRUMP",
                    fontFamily = InterFontFamily,
                    fontSize = 7.sp,
                    color = IvoryTextMuted
                )
            }
        }
    }
}

@Composable
private fun SouthHandSingleRow(
    hand: List<Card>,
    playableCards: Set<Card>,
    isMyTurnToPlay: Boolean,
    mode: GameMode,
    dealerIsSouth: Boolean,
    trumpCard: Card?,
    compactHeight: Boolean,
    onPlayCard: (Card) -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (compactHeight) 82.dp else 98.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        if (hand.isEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            return@BoxWithConstraints
        }
        val availableW = maxWidth - 8.dp
        val count = hand.size
        // Target card dimensions: crisp and legible even with 13 cards
        val baseCardW = if (compactHeight) 52.dp else 62.dp
        val cardH = if (compactHeight) 72.dp else 86.dp

        // Calculate suit-group breaks so alternating suits stay unmistakable without tiny duplicate suit symbols
        val suitBreakCount = (1 until count).count { hand[it].suit != hand[it - 1].suit }
        val suitGap = if (count >= 8) 5.dp else 8.dp
        val totalSuitGap = suitGap * suitBreakCount

        val step = if (count <= 1) {
            0.dp
        } else {
            val idealTotal = baseCardW * count + 6.dp * (count - 1) + totalSuitGap
            if (idealTotal <= availableW) {
                baseCardW + 6.dp
            } else {
                ((availableW - baseCardW - totalSuitGap) / (count - 1)).coerceAtLeast(26.dp)
            }
        }
        val totalSpan = if (count <= 1) baseCardW else baseCardW + step * (count - 1) + totalSuitGap
        val startOffset = ((maxWidth - totalSpan) / 2f).coerceAtLeast(0.dp)

        Box(modifier = Modifier.fillMaxSize()) {
            var accumulatedGap = 0.dp
            hand.forEachIndexed { index, card ->
                if (index > 0 && hand[index].suit != hand[index - 1].suit) {
                    accumulatedGap += suitGap
                }
                val targetX = startOffset + step * index + accumulatedGap
                val isPlayable = !isMyTurnToPlay || card in playableCards
                val showExposed = mode == GameMode.CLASSIC_1930 &&
                    dealerIsSouth &&
                    trumpCard != null &&
                    trumpCard.isExposedTrump &&
                    card == trumpCard

                key(card) {
                    val animX by animateDpAsState(
                        targetValue = targetX,
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = 460f),
                        label = "card_x"
                    )
                    val liftDp by animateDpAsState(
                        targetValue = if (isMyTurnToPlay && isPlayable) (-6).dp else 0.dp,
                        animationSpec = spring(stiffness = 500f),
                        label = "card_lift"
                    )

                    PlayingCardFace(
                        card = card,
                        mode = mode,
                        width = baseCardW,
                        height = cardH,
                        isPlayable = isPlayable,
                        showExposedTrumpBadge = showExposed,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = animX, y = liftDp)
                            .zIndex(index.toFloat())
                            .testTag("hand_card_${card.id}")
                            .clickable(enabled = isMyTurnToPlay && isPlayable) {
                                onPlayCard(card)
                            }
                    )
                }
            }
        }
    }
}
