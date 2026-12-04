package com.luminasudoku.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luminasudoku.app.Difficulty
import com.luminasudoku.app.GameViewModel
import com.luminasudoku.app.ui.components.GameToolbar
import com.luminasudoku.app.ui.components.NumberPad
import com.luminasudoku.app.ui.components.SudokuBoard
import com.luminasudoku.app.ui.difficultyAccent
import com.luminasudoku.app.ui.difficultyBackgroundRes
import com.luminasudoku.app.ui.theme.*

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val haptic = LocalHapticFeedback.current

    val puzzle = state.puzzle
    if (puzzle == null || state.isGenerating) {
        LoadingScreen(
            onBack = onBack,
            difficulty = state.generatingDifficulty ?: puzzle?.difficulty
        )
        return
    }

    val given = puzzle.puzzle.map { row -> row.map { it != 0 } }
    val diff = puzzle.difficulty
    val accent = difficultyAccent(diff)

    val remaining = remember(state.currentBoard, puzzle) {
        val size = diff.boardSize
        val count = IntArray(size + 1)
        for (r in 0 until size) for (c in 0 until size) {
            val v = state.currentBoard[r][c]
            if (v in 1..size) count[v]++
        }
        (1..size).associateWith { size - count[it] }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        DifficultyAtmosphere(difficulty = diff)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 12.dp)
                .padding(top = 4.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Zurück",
                    )
                }

                Spacer(Modifier.weight(1f))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.4f),
                    tonalElevation = 0.dp
                ) {
                    Text(
                        text = if (state.isDaily) {
                            "Daily ${diff.displayName} · ${diff.gridLabel}"
                        } else {
                            "${diff.displayName} · ${diff.gridLabel}"
                        },
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accent
                    )
                }

                Spacer(Modifier.weight(1f))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.4f)
                ) {
                    Text(
                        text = formatTime(state.elapsedMillis),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Secondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Board in glass surface for depth over art
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color.Black.copy(alpha = 0.42f),
                tonalElevation = 0.dp,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier.padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    SudokuBoard(
                        board = state.currentBoard,
                        given = given,
                        notes = state.notes,
                        selected = state.selectedCell,
                        conflicts = state.conflicts,
                        gridSize = diff.boardSize,
                        blockH = diff.blockRows,
                        blockW = diff.blockCols,
                        onCellClick = { r, c ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.selectCell(r, c)
                        }
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color.Black.copy(alpha = 0.45f),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                GameToolbar(
                    isNotesMode = state.isNotesMode,
                    canUndo = true,
                    onToggleNotes = { viewModel.toggleNotesMode() },
                    onUndo = { viewModel.undo() },
                    onErase = { viewModel.eraseCell() },
                    onHint = { viewModel.useHint() }
                )
            }

            Spacer(Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color.Black.copy(alpha = 0.38f),
                modifier = Modifier.fillMaxWidth()
            ) {
                NumberPad(
                    size = diff.boardSize,
                    onNumberClick = { num -> viewModel.inputNumber(num) },
                    remainingCounts = remaining,
                    notesMode = state.isNotesMode,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
fun DifficultyAtmosphere(
    difficulty: Difficulty,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = difficultyBackgroundRes(difficulty)),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Keep board / controls readable over vivid art
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xCC0B1120),
                            Color(0xB80B1120),
                            Color(0xD00B1120)
                        )
                    )
                )
        )
        // Soft accent glow at top matching difficulty
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            difficultyAccent(difficulty).copy(alpha = 0.18f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

@Composable
private fun LoadingScreen(
    onBack: () -> Unit,
    difficulty: Difficulty? = null
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (difficulty != null) {
            DifficultyAtmosphere(difficulty = difficulty)
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Background)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Primary.copy(alpha = 0.18f), Color.Transparent)
                        )
                    )
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.align(Alignment.Center)
        ) {
            CircularProgressIndicator(
                color = difficulty?.let { difficultyAccent(it) } ?: Primary,
                strokeWidth = 3.dp
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Generiere Puzzle…",
                color = Color.White,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "Einzigartiges Rätsel wird erstellt\n(große Raster brauchen etwas länger)",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp)
            )
            TextButton(onClick = onBack, modifier = Modifier.padding(top = 32.dp)) {
                Text("Abbrechen", color = Color.White.copy(alpha = 0.9f))
            }
        }
    }
}

private fun formatTime(millis: Long): String {
    val totalSeconds = millis / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}
