package com.luminasudoku.app

/**
 * Display symbols for board values 1..N.
 * 1–9 stay digits; 10+ become A, B, C… (standard for large Sudoku).
 */
object SudokuSymbols {
    fun label(value: Int): String = when {
        value <= 0 -> ""
        value <= 9 -> value.toString()
        else -> ('A' + (value - 10)).toString()
    }
}
