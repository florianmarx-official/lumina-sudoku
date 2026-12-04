package com.luminasudoku.app.ui

import androidx.compose.ui.graphics.Color
import com.luminasudoku.app.Difficulty
import com.luminasudoku.app.R
import com.luminasudoku.app.ui.theme.Secondary
import com.luminasudoku.app.ui.theme.Tertiary

fun difficultyAccent(difficulty: Difficulty): Color = when (difficulty) {
    Difficulty.EASY -> Secondary
    Difficulty.MEDIUM -> Tertiary
    Difficulty.HARD -> Color(0xFFF472B6)
    Difficulty.EXPERT -> Color(0xFFA78BFA)
    Difficulty.EXTREME -> Color(0xFFF97316)
    Difficulty.IMPOSSIBLE -> Color(0xFFEF4444)
}

fun difficultyIconRes(difficulty: Difficulty): Int = when (difficulty) {
    Difficulty.EASY -> R.drawable.ic_diff_easy
    Difficulty.MEDIUM -> R.drawable.ic_diff_medium
    Difficulty.HARD -> R.drawable.ic_diff_hard
    Difficulty.EXPERT -> R.drawable.ic_diff_expert
    Difficulty.EXTREME -> R.drawable.ic_diff_extreme
    Difficulty.IMPOSSIBLE -> R.drawable.ic_diff_impossible
}

fun difficultyBackgroundRes(difficulty: Difficulty): Int = when (difficulty) {
    Difficulty.EASY -> R.drawable.bg_diff_easy
    Difficulty.MEDIUM -> R.drawable.bg_diff_medium
    Difficulty.HARD -> R.drawable.bg_diff_hard
    Difficulty.EXPERT -> R.drawable.bg_diff_expert
    Difficulty.EXTREME -> R.drawable.bg_diff_extreme
    Difficulty.IMPOSSIBLE -> R.drawable.bg_diff_impossible
}
