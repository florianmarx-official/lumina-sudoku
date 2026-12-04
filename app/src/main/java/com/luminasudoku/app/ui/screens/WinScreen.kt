package com.luminasudoku.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luminasudoku.app.GameViewModel
import com.luminasudoku.app.R
import com.luminasudoku.app.SudokuPuzzle
import com.luminasudoku.app.data.GameRepository
import com.luminasudoku.app.ui.components.ConfettiExplosion
import com.luminasudoku.app.ui.components.LuminaCard
import com.luminasudoku.app.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun WinScreen(
    puzzle: SudokuPuzzle,
    timeMillis: Long,
    hintsUsed: Int,
    isDaily: Boolean,
    viewModel: GameViewModel,
    onNextLevel: () -> Unit,
    onReplay: () -> Unit,
    onMenu: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { GameRepository(context) }
    var showRateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        delay(120)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        // ASO: prompt after a positive moment (win without spam)
        if (hintsUsed == 0) {
            delay(900)
            if (repo.recordWinForRatePrompt()) {
                showRateDialog = true
            }
        }
    }

    val minutes = timeMillis / 60000
    val seconds = (timeMillis % 60000) / 1000
    val scroll = rememberScrollState()

    if (showRateDialog) {
        AlertDialog(
            onDismissRequest = {
                showRateDialog = false
                scope.launch { repo.markRatePromptDone() }
            },
            shape = RoundedCornerShape(28.dp),
            containerColor = SurfaceContainerHigh,
            title = { Text("Gefällt dir Lumina Sudoku?", color = Color.White) },
            text = {
                Text(
                    "Eine kurze Bewertung im Play Store hilft uns enorm. Danke!",
                    color = Color.White.copy(alpha = 0.8f)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showRateDialog = false
                    scope.launch { repo.markRatePromptDone() }
                    try {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("market://details?id=com.luminasudoku.app")
                            )
                        )
                    } catch (_: Exception) {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://play.google.com/store/apps/details?id=com.luminasudoku.app")
                            )
                        )
                    }
                }) { Text("Jetzt bewerten", color = Secondary) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showRateDialog = false
                    scope.launch { repo.markRatePromptDone() }
                }) { Text("Später", color = Color.White.copy(alpha = 0.7f)) }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        DifficultyAtmosphere(difficulty = puzzle.difficulty)

        ConfettiExplosion(
            modifier = Modifier.fillMaxSize(),
            isActive = true,
            particleCount = 140
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(scroll)
                .padding(horizontal = 24.dp)
                .padding(top = 28.dp, bottom = 28.dp)
        ) {
            Text(
                text = if (isDaily) "HÖCHSTE EHRE" else "PERFEKT",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDaily) Warning else Tertiary,
                letterSpacing = 3.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (isDaily) "Tägliche Challenge gemeistert" else "Puzzle abgeschlossen",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (isDaily) {
                    "Daily ${puzzle.difficulty.displayName} · ${puzzle.difficulty.gridLabel}"
                } else {
                    "${puzzle.difficulty.displayName} · ${puzzle.difficulty.gridLabel}"
                },
                color = Primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(Modifier.height(22.dp))

            Image(
                painter = painterResource(id = R.drawable.ic_win_trophy),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(148.dp)
                    .clip(RoundedCornerShape(28.dp))
            )

            Spacer(Modifier.height(22.dp))

            LuminaCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "%02d:%02d".format(minutes, seconds),
                        fontSize = 52.sp,
                        fontWeight = FontWeight.Bold,
                        color = Secondary
                    )
                    Text(
                        text = "Zeit",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (hintsUsed > 0) Warning.copy(alpha = 0.15f) else Success.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = if (hintsUsed > 0) "$hintsUsed Tipp(s) verwendet" else "Ohne Tipps gelöst",
                            color = if (hintsUsed > 0) Warning else Success,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            if (isDaily) {
                Button(
                    onClick = onMenu,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = Primary)
                ) {
                    Text("Zurück zum Menü", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Button(
                    onClick = onNextLevel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = Primary)
                ) {
                    Text("Neues Puzzle", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(10.dp))

            OutlinedButton(
                onClick = onReplay,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(50)
            ) {
                Text(if (isDaily) "Challenge erneut" else "Nochmal versuchen")
            }

            Spacer(Modifier.height(6.dp))

            TextButton(onClick = onMenu) {
                Text("Zum Menü", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Spacer(Modifier.height(4.dp))

            OutlinedButton(
                onClick = {
                    val shareIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TEXT, viewModel.getShareText())
                        type = "text/plain"
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Teilen mit..."))
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth()
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_share),
                    contentDescription = null,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.width(10.dp))
                Text("Erfolg teilen", color = Secondary)
            }
        }
    }
}
