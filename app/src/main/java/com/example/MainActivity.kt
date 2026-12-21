package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.GamePhase
import com.example.ui.components.DiagnosticDialog
import com.example.ui.components.ScorepadDialog
import com.example.ui.components.StatsDialog
import com.example.ui.screens.GameTableScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.theme.OhWellTheme
import com.example.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OhWellTheme {
                val viewModel: GameViewModel = viewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                Crossfade(
                    targetState = state.phase == GamePhase.MENU,
                    modifier = Modifier.fillMaxSize(),
                    label = "screen_transition"
                ) { inMenu ->
                    if (inMenu) {
                        MenuScreen(
                            state = state,
                            onSelectMode = viewModel::selectMode,
                            onSelectDifficulty = viewModel::selectDifficulty,
                            onSelectSpeed = viewModel::selectSpeed,
                            onStartMatch = viewModel::startNewMatch,
                            onOpenStats = { viewModel.setStatsVisible(true) },
                            onToggleMute = viewModel::toggleMute,
                            onExitApp = { finishAndRemoveTask() }
                        )
                    } else {
                        GameTableScreen(
                            state = state,
                            onTrumpTap = viewModel::onTrumpIndicatorTapped,
                            onOpenScorepad = { viewModel.setScorepadVisible(!state.showScorepad) },
                            onToggleMute = viewModel::toggleMute,
                            onReturnMenu = viewModel::requestReturnMenu,
                            onCancelExit = viewModel::cancelExitConfirm,
                            onConfirmExit = viewModel::returnToMenu,
                            onSelectBid = viewModel::submitSouthBid,
                            onCutDeck = viewModel::performSouthCut,
                            onSkipDealing = viewModel::skipDealing,
                            onPlayCard = viewModel::playSouthCard,
                            onNextHand = viewModel::startNextHand,
                            onNewMatch = viewModel::startNewMatch
                        )
                    }
                }

                if (state.showScorepad) {
                    ScorepadDialog(
                        mode = state.mode,
                        phase = state.phase,
                        handHistory = state.handHistory,
                        totalScores = state.totalScores,
                        onDismiss = { viewModel.setScorepadVisible(false) }
                    )
                }

                if (state.showStats) {
                    StatsDialog(
                        stats = state.stats,
                        onResetConfirmed = viewModel::resetStatistics,
                        onDismiss = { viewModel.setStatsVisible(false) }
                    )
                }

                if (state.showDiagnosticDialog) {
                    DiagnosticDialog(
                        fingerprint = state.deckAuditFingerprint,
                        hands = state.hands,
                        botDiagnostics = state.botDiagnostics,
                        cutSummary = state.lastCutSummary,
                        seatDifficulties = state.seatDifficulties,
                        onTurnOffAudit = viewModel::turnOffAuditMode,
                        onDismiss = { viewModel.setDiagnosticDialogVisible(false) }
                    )
                }
            }
        }
    }
}
