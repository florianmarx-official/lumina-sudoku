package com.luminasudoku.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luminasudoku.app.SudokuSymbols
import com.luminasudoku.app.ui.theme.Primary
import com.luminasudoku.app.ui.theme.SurfaceContainerHigh

@Composable
fun NumberPad(
    size: Int = 9,
    onNumberClick: (Int) -> Unit,
    remainingCounts: Map<Int, Int>,
    notesMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val cols = when {
        size <= 6 -> size
        size <= 9 -> 5
        size <= 12 -> 6
        size <= 16 -> 8
        else -> 9
    }
    val rows = (size + cols - 1) / cols
    val fontSize = when {
        size <= 9 -> 20.sp
        size <= 12 -> 16.sp
        size <= 16 -> 14.sp
        else -> 12.sp
    }
    val gap = if (size <= 9) 8.dp else 4.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        if (notesMode) {
            Text(
                text = "Notiz-Modus · Ziffer tippen zum Markieren",
                color = Primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
        var n = 1
        repeat(rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val start = n
                val end = minOf(n + cols - 1, size)
                val countInRow = end - start + 1
                if (countInRow < cols) {
                    Spacer(Modifier.weight((cols - countInRow) / 2f))
                }
                for (num in start..end) {
                    NumberButton(
                        number = num,
                        remaining = remainingCounts[num] ?: 0,
                        fontSize = fontSize,
                        compact = size > 9,
                        notesMode = notesMode,
                        onClick = { onNumberClick(num) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (countInRow < cols) {
                    Spacer(Modifier.weight((cols - countInRow) / 2f))
                }
                n = end + 1
            }
        }
    }
}

@Composable
private fun NumberButton(
    number: Int,
    remaining: Int,
    fontSize: androidx.compose.ui.unit.TextUnit,
    compact: Boolean,
    notesMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    // In notes mode every digit stays tappable (even if "used up" on the board)
    val exhausted = !notesMode && remaining <= 0
    val shape = if (compact) RoundedCornerShape(16.dp) else RoundedCornerShape(22.dp)
    val bg = when {
        notesMode -> Primary.copy(alpha = 0.22f)
        exhausted -> SurfaceContainerHigh.copy(alpha = 0.45f)
        else -> SurfaceContainerHigh
    }
    Box(
        modifier = modifier
            .padding(horizontal = if (compact) 1.dp else 3.dp)
            .aspectRatio(if (compact) 1.15f else 1f)
            .clip(shape)
            .background(bg)
            .then(
                if (notesMode) {
                    Modifier.border(1.dp, Primary.copy(alpha = 0.45f), shape)
                } else Modifier
            )
            .clickable(enabled = !exhausted) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = SudokuSymbols.label(number),
                color = if (exhausted) Color.White.copy(alpha = 0.35f) else Color.White,
                fontSize = fontSize,
                fontWeight = FontWeight.SemiBold
            )
            if (!notesMode && (!compact || remaining > 0)) {
                Text(
                    text = remaining.coerceAtLeast(0).toString(),
                    color = if (exhausted) Color.White.copy(alpha = 0.25f) else Primary.copy(alpha = 0.85f),
                    fontSize = if (compact) 8.sp else 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
