package com.luminasudoku.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luminasudoku.app.Difficulty
import com.luminasudoku.app.R
import com.luminasudoku.app.data.GameRepository
import com.luminasudoku.app.data.Progress
import com.luminasudoku.app.ui.components.OnboardingDialog
import com.luminasudoku.app.ui.difficultyAccent
import com.luminasudoku.app.ui.difficultyBackgroundRes
import com.luminasudoku.app.ui.difficultyIconRes
import com.luminasudoku.app.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

private const val PRIVACY_URL = "https://lumina-sudoku-80585.web.app/"
private const val TERMS_URL = "https://lumina-sudoku-80585.web.app/terms.html"
private const val PLAY_STORE_WEB =
    "https://play.google.com/store/apps/details?id=com.luminasudoku.app"

@Composable
fun HomeScreen(
    progress: Progress,
    pausedDifficulties: Set<Difficulty> = emptySet(),
    onResume: (Difficulty) -> Unit,
    onRestart: (Difficulty) -> Unit,
    onEndGame: (Difficulty) -> Unit = {},
    onDaily: (Difficulty) -> Unit,
    onOpenStats: () -> Unit,
    onOpenLeaderboard: () -> Unit = {},
    onExitApp: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { GameRepository(context) }
    val scroll = rememberScrollState()

    var showOnboarding by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        showOnboarding = !repo.isOnboardingDone()
    }

    BackHandler {
        showExitConfirm = true
    }

    if (showOnboarding) {
        OnboardingDialog(
            onFinished = {
                scope.launch {
                    repo.setOnboardingDone(true)
                    showOnboarding = false
                }
            }
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = SurfaceContainerHigh,
            title = { Text("App beenden?", color = Color.White) },
            text = {
                Text(
                    "Möchtest du Lumina Sudoku wirklich schließen? Pausierte Spiele bleiben gespeichert.",
                    color = Color.White.copy(alpha = 0.8f)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showExitConfirm = false
                    onExitApp()
                }) {
                    Text("Beenden", color = Color(0xFFF87171))
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) {
                    Text("Abbrechen", color = Primary)
                }
            }
        )
    }

    fun openUrl(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
        }
    }

    fun openPlayStoreRating() {
        try {
            context.startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("market://details?id=com.luminasudoku.app")
                )
            )
        } catch (_: Exception) {
            openUrl(PLAY_STORE_WEB)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {
        val wide = maxWidth >= 840.dp
        // Subtle top glow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Primary.copy(alpha = 0.18f), Color.Transparent)
                    )
                )
        )

        if (wide) {
            HomeWide(
                progress = progress,
                pausedDifficulties = pausedDifficulties,
                onResume = onResume,
                onRestart = onRestart,
                onEndGame = onEndGame,
                onDaily = onDaily,
                onOpenStats = onOpenStats,
                onOpenLeaderboard = onOpenLeaderboard,
                infoLinks = {
                    LuminaInfoLinks(
                        onRate = { openPlayStoreRating() },
                        onPrivacy = { openUrl(PRIVACY_URL) },
                        onTerms = { openUrl(TERMS_URL) },
                        onShowTutorial = {
                            scope.launch {
                                repo.setOnboardingDone(false)
                                showOnboarding = true
                            }
                        }
                    )
                }
            )
        } else Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(12.dp))

            // Top bar: highscore | brand | stats
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconActionButton(
                    iconRes = R.drawable.ic_highscore,
                    contentDescription = "Highscores",
                    onClick = onOpenLeaderboard
                )

                Spacer(Modifier.weight(1f))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "LUMINA",
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White,
                        letterSpacing = 4.sp
                    )
                    Text(
                        text = "SUDOKU",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Primary,
                        letterSpacing = 4.sp
                    )
                }

                Spacer(Modifier.weight(1f))

                IconActionButton(
                    iconRes = R.drawable.ic_stats,
                    contentDescription = "Statistiken",
                    onClick = onOpenStats
                )
            }

            Spacer(Modifier.height(20.dp))

            // === DAILY CHALLENGES — alle 6 Schwierigkeiten ===
            DailyChallengeHero(
                progress = progress,
                onDaily = onDaily
            )

            Spacer(Modifier.height(28.dp))

            Text(
                text = "Schwierigkeit wählen",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp)
            )
            Spacer(Modifier.height(12.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Difficulty.entries.forEach { diff ->
                    MaterialDifficultyCard(
                        difficulty = diff,
                        solvedCount = progress.puzzlesSolved(diff),
                        bestTime = progress.bestTimes[diff.name],
                        hasPaused = diff in pausedDifficulties,
                        onResume = { onResume(diff) },
                        onRestart = { onRestart(diff) },
                        onEndGame = { onEndGame(diff) }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            StatsSummary(progress = progress)
            Spacer(Modifier.height(20.dp))

            // Legal + rate (tester feedback)
            LuminaInfoLinks(
                onRate = { openPlayStoreRating() },
                onPrivacy = { openUrl(PRIVACY_URL) },
                onTerms = { openUrl(TERMS_URL) },
                onShowTutorial = {
                    scope.launch {
                        repo.setOnboardingDone(false)
                        showOnboarding = true
                    }
                }
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun HomeWide(
    progress: Progress,
    pausedDifficulties: Set<Difficulty>,
    onResume: (Difficulty) -> Unit,
    onRestart: (Difficulty) -> Unit,
    onEndGame: (Difficulty) -> Unit,
    onDaily: (Difficulty) -> Unit,
    onOpenStats: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    infoLinks: @Composable () -> Unit,
) {
    val rightScroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconActionButton(
                iconRes = R.drawable.ic_highscore,
                contentDescription = "Highscores",
                onClick = onOpenLeaderboard
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "LUMINA",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                    letterSpacing = 4.sp
                )
                Text(
                    text = "SUDOKU",
                    style = MaterialTheme.typography.labelLarge,
                    color = Primary,
                    letterSpacing = 4.sp
                )
            }
            IconActionButton(
                iconRes = R.drawable.ic_stats,
                contentDescription = "Statistiken",
                onClick = onOpenStats
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DailyChallengeHero(progress = progress, onDaily = onDaily)
                StatsSummary(progress = progress)
                infoLinks()
            }
            Column(
                modifier = Modifier
                    .weight(0.58f)
                    .verticalScroll(rightScroll)
            ) {
                Text(
                    text = "Schwierigkeit wählen",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Difficulty.entries.forEach { diff ->
                        MaterialDifficultyCard(
                            difficulty = diff,
                            solvedCount = progress.puzzlesSolved(diff),
                            bestTime = progress.bestTimes[diff.name],
                            hasPaused = diff in pausedDifficulties,
                            onResume = { onResume(diff) },
                            onRestart = { onRestart(diff) },
                            onEndGame = { onEndGame(diff) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LuminaInfoLinks(
    onRate: () -> Unit,
    onPrivacy: () -> Unit,
    onTerms: () -> Unit,
    onShowTutorial: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = SurfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                "Mehr",
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            Spacer(Modifier.height(4.dp))
            InfoLinkRow("⭐  App bewerten", onRate)
            InfoLinkRow("📖  Kurzanleitung anzeigen", onShowTutorial)
            InfoLinkRow("🔒  Datenschutz", onPrivacy)
            InfoLinkRow("📄  Nutzungsbedingungen", onTerms)
        }
    }
}

@Composable
private fun InfoLinkRow(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.88f),
            fontSize = 14.sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 4.dp)
        )
    }
}

@Composable
private fun IconActionButton(
    iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = SurfaceContainerHigh,
        modifier = Modifier.size(56.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
        }
    }
}

@Composable
private fun DailyChallengeHero(
    progress: Progress,
    onDaily: (Difficulty) -> Unit
) {
    val today = LocalDate.now()
    val todayStr = today.toString()
    val formatter = DateTimeFormatter.ofPattern("EEEE, d. MMMM", Locale.GERMANY)
    val completedCount = progress.dailyCompletedCountToday(todayStr)
    val streak = progress.dailyStreak

    Surface(
        shape = RoundedCornerShape(28.dp),
        tonalElevation = 6.dp,
        shadowElevation = 12.dp,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 230.dp)
    ) {
        Box(modifier = Modifier.clip(RoundedCornerShape(28.dp))) {
            Image(
                painter = painterResource(id = R.drawable.hero_home),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xCC0B1120),
                                Color(0x990B1120),
                                Color(0xF00B1120)
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Primary.copy(alpha = 0.55f),
                                Secondary.copy(alpha = 0.25f),
                                Color.Transparent
                            )
                        ),
                        shape = RoundedCornerShape(28.dp)
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Secondary.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = "HEUTE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Secondary,
                            letterSpacing = 1.5.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = if (streak > 0) "🔥 $streak Tage" else "🔥 Streak",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (streak > 0) Warning else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = "Tägliche Challenges",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = today.format(formatter) + " · $completedCount/${Difficulty.entries.size} erledigt",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.78f)
                )

                Spacer(Modifier.height(12.dp))

                // Two rows of three: Leicht/Mittel/Schwer · Sehr schwer/Extrem/Unlösbar
                Difficulty.entries.chunked(3).forEach { row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { diff ->
                            val done = progress.isDailyCompletedToday(diff, todayStr)
                            val accent = difficultyAccent(diff)
                            Surface(
                                onClick = { onDaily(diff) },
                                shape = RoundedCornerShape(20.dp),
                                color = if (done) accent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(76.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = if (done) "✓" else "▶",
                                        fontSize = if (done) 16.sp else 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (done) Success else accent
                                    )
                                    Text(
                                        text = diff.displayName,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun difficultySubtitle(difficulty: Difficulty): String = when (difficulty) {
    Difficulty.EASY -> "Einstieg"
    Difficulty.MEDIUM -> "Aufbau"
    Difficulty.HARD -> "Klassisch"
    Difficulty.EXPERT -> "Großes Raster"
    Difficulty.EXTREME -> "Riesen-Sudoku"
    Difficulty.IMPOSSIBLE -> "Maximale Challenge"
}

@Composable
private fun MaterialDifficultyCard(
    difficulty: Difficulty,
    solvedCount: Int,
    bestTime: Long?,
    hasPaused: Boolean,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onEndGame: () -> Unit
) {
    val accent = difficultyAccent(difficulty)
    val shape = RoundedCornerShape(28.dp)

    Surface(
        shape = shape,
        color = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
        ) {
            Image(
                painter = painterResource(id = difficultyBackgroundRes(difficulty)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xE00B1120),
                                Color(0xB00B1120),
                                Color(0x700B1120)
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                accent.copy(alpha = 0.55f),
                                accent.copy(alpha = 0.15f),
                                Color.White.copy(alpha = 0.08f)
                            )
                        ),
                        shape = shape
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = difficultyIconRes(difficulty)),
                        contentDescription = difficulty.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.5.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    )

                    Spacer(Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = difficulty.displayName,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            if (hasPaused) {
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = accent.copy(alpha = 0.25f)
                                ) {
                                    Text(
                                        text = "Pausiert",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = difficultySubtitle(difficulty),
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        Text(
                            text = if (solvedCount > 0) "$solvedCount Puzzle gelöst" else "Noch nicht gespielt",
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.68f)
                        )
                        bestTime?.let {
                            val totalSec = it / 1000
                            Text(
                                text = "Bestzeit %02d:%02d".format(totalSec / 60, totalSec % 60),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = accent
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (hasPaused) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = onResume,
                            shape = RoundedCornerShape(50),
                            color = accent.copy(alpha = 0.9f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Weiterspielen",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp)
                            )
                        }
                        Surface(
                            onClick = onRestart,
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.12f),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                Color.White.copy(alpha = 0.22f)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Neu starten",
                                color = Color.White.copy(alpha = 0.92f),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 11.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        onClick = onEndGame,
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF7F1D1D).copy(alpha = 0.55f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            Color(0xFFEF4444).copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Spiel beenden",
                            color = Color(0xFFFECACA),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 11.dp)
                        )
                    }
                } else {
                    Surface(
                        onClick = onRestart,
                        shape = RoundedCornerShape(50),
                        color = accent.copy(alpha = 0.9f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Spielen",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsSummary(progress: Progress) {
    val totalGames = progress.gamesCompleted.values.sum()
    val totalMinutes = progress.totalPlayTimeMillis / 60000
    if (totalGames == 0) return

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = SurfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(vertical = 16.dp, horizontal = 12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatItem(label = "Gelöst", value = totalGames.toString())
            StatItem(label = "Streak", value = "${progress.dailyStreak}")
            StatItem(label = "Spielzeit", value = "${totalMinutes}m")
        }
    }
}

@Composable
private fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = Primary
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
