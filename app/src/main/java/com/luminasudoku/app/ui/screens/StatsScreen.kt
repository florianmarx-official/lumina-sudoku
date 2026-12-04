package com.luminasudoku.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luminasudoku.app.Difficulty
import com.luminasudoku.app.GameViewModel
import com.luminasudoku.app.R
import com.luminasudoku.app.ui.components.LuminaCard
import com.luminasudoku.app.ui.components.LuminaScreen
import com.luminasudoku.app.ui.components.LuminaTopBar
import com.luminasudoku.app.ui.difficultyAccent
import com.luminasudoku.app.ui.theme.*

@Composable
fun StatsScreen(
    viewModel: GameViewModel,
    onBack: () -> Unit
) {
    val stats = viewModel.getStatistics()
    val scroll = rememberScrollState()

    LuminaScreen {
        LuminaTopBar(title = "Statistiken", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
        ) {
            Spacer(Modifier.height(8.dp))

            LuminaCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_stats),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Deine Fortschritte",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            "Lokal & in der Cloud (nach Login)",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryCard(
                    title = "Gelöst",
                    value = stats.totalSolved.toString(),
                    subtitle = "Puzzles",
                    accent = Primary,
                    modifier = Modifier.weight(1f)
                )
                SummaryCard(
                    title = "Spielzeit",
                    value = "${stats.totalPlayMinutes}",
                    subtitle = "Minuten",
                    accent = Secondary,
                    modifier = Modifier.weight(1f)
                )
                SummaryCard(
                    title = "Streak",
                    value = stats.currentStreak.toString(),
                    subtitle = "Tage",
                    accent = Warning,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(22.dp))

            Text(
                text = "Erfolge pro Schwierigkeit",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier.padding(start = 4.dp)
            )
            Spacer(Modifier.height(10.dp))

            // Auto-height for all 6 difficulties — no fixed clip
            BarChart(
                data = stats.perDifficulty,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(22.dp))

            Text(
                text = "Details",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier.padding(start = 4.dp)
            )
            Spacer(Modifier.height(10.dp))

            Difficulty.entries.forEach { diff ->
                val dStats = stats.perDifficulty[diff] ?: return@forEach
                DifficultyStatRow(
                    difficulty = diff,
                    stats = dStats,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Weiter so! Jedes gelöste Puzzle zählt.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SummaryCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    LuminaCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                title,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                value,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BarChart(
    data: Map<Difficulty, GameViewModel.DiffStats>,
    modifier: Modifier = Modifier
) {
    val maxCompleted = (data.values.maxOfOrNull { it.completed } ?: 1).coerceAtLeast(1)
    // Stable order: enum order
    val rows = Difficulty.entries.mapNotNull { d -> data[d]?.let { d to it } }

    LuminaCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            rows.forEach { (diff, stats) ->
                val fraction = (stats.completed.toFloat() / maxCompleted).coerceIn(0f, 1f)
                val accent = difficultyAccent(diff)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = diff.displayName,
                        fontSize = 12.sp,
                        color = Color.White,
                        maxLines = 2,
                        lineHeight = 14.sp,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.widthIn(min = 88.dp, max = 110.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1F2937))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    Brush.horizontalGradient(listOf(accent.copy(alpha = 0.7f), accent))
                                )
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${stats.completed}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        maxLines = 1,
                        modifier = Modifier.widthIn(min = 28.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.End
                    )
                }
            }
        }
    }
}

@Composable
private fun DifficultyStatRow(
    difficulty: Difficulty,
    stats: GameViewModel.DiffStats,
    modifier: Modifier = Modifier
) {
    val accent = difficultyAccent(difficulty)

    LuminaCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = difficulty.gridLabel,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = difficulty.displayName,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    maxLines = 2,
                    lineHeight = 18.sp
                )
                Text(
                    text = "${stats.completed} gelöst",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                stats.bestTimeMillis?.let {
                    val totalSec = it / 1000
                    Text(
                        text = "%02d:%02d".format(totalSec / 60, totalSec % 60),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                        maxLines = 1
                    )
                    Text(
                        text = "Bestzeit",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                } ?: Text(
                    text = "—",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            }
        }
    }
}
