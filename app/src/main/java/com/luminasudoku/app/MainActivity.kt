package com.luminasudoku.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.luminasudoku.app.data.AuthRepository
import com.luminasudoku.app.ui.screens.GameScreen
import com.luminasudoku.app.ui.screens.HomeScreen
import com.luminasudoku.app.ui.screens.LeaderboardScreen
import com.luminasudoku.app.ui.screens.StatsScreen
import com.luminasudoku.app.ui.screens.WinScreen
import com.luminasudoku.app.ui.theme.LuminaSudokuTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Restore Firebase session if user already signed in (auto-login)
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val auth = AuthRepository.getInstance(applicationContext)
                auth.ensureSignedIn()
                // Pull cloud progress when a real account is present
                if (auth.currentState().isSignedIn &&
                    auth.currentState().provider != com.luminasudoku.app.data.AuthProviderKind.ANONYMOUS
                ) {
                    com.luminasudoku.app.data.ProgressCloudSync
                        .getInstance(applicationContext)
                        .pullAndMerge()
                }
            } catch (_: Exception) {
            }
        }

        setContent {
            LuminaSudokuTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = androidx.compose.ui.graphics.Color(0xFF0B1120)
                ) {
                    val viewModel: GameViewModel = viewModel()
                    val screen by viewModel.screen.collectAsState()
                    val state by viewModel.uiState.collectAsState()
                    val progress by viewModel.progress.collectAsState()

                    // Play Games clients need an Activity reference
                    androidx.compose.runtime.LaunchedEffect(Unit) {
                        viewModel.setActivityProvider { this@MainActivity }
                    }

                    when (screen) {
                        Screen.HOME -> {
                            val paused by viewModel.pausedByDifficulty.collectAsState()
                            val pausedSet = paused.keys.mapNotNull {
                                try {
                                    Difficulty.valueOf(it)
                                } catch (_: Exception) {
                                    null
                                }
                            }.toSet()
                            HomeScreen(
                                progress = progress,
                                pausedDifficulties = pausedSet,
                                onResume = { diff -> viewModel.resumeGame(diff) },
                                onRestart = { diff -> viewModel.restartGame(diff) },
                                onEndGame = { diff -> viewModel.endPausedGame(diff) },
                                onDaily = { diff -> viewModel.startDailyChallenge(diff) },
                                onOpenStats = { viewModel.openStatistics() },
                                onOpenLeaderboard = { viewModel.openLeaderboard() },
                                onExitApp = { finish() }
                            )
                        }

                        Screen.GAME -> {
                            GameScreen(
                                viewModel = viewModel,
                                onBack = { viewModel.goToHome() }
                            )
                        }

                        Screen.WIN -> {
                            val puzzle = state.puzzle
                            if (puzzle != null) {
                                WinScreen(
                                    puzzle = puzzle,
                                    timeMillis = state.elapsedMillis,
                                    hintsUsed = state.hintsUsed,
                                    isDaily = state.isDaily,
                                    viewModel = viewModel,
                                    onNextLevel = { viewModel.goToNextLevel() },
                                    onReplay = { viewModel.replayCurrentLevel() },
                                    onMenu = { viewModel.goToHome() }
                                )
                            } else {
                                viewModel.goToHome()
                            }
                        }

                        Screen.STATS -> {
                            StatsScreen(
                                viewModel = viewModel,
                                onBack = { viewModel.closeStatistics() }
                            )
                        }

                        Screen.LEADERBOARD -> {
                            LeaderboardScreen(
                                context = this@MainActivity,
                                onBack = { viewModel.closeLeaderboard() }
                            )
                        }
                    }
                }
            }
        }
    }
}
