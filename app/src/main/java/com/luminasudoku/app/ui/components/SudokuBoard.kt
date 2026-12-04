package com.luminasudoku.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luminasudoku.app.SudokuSymbols
import com.luminasudoku.app.ui.theme.*

@Composable
fun SudokuBoard(
    board: List<List<Int>>,
    given: List<List<Boolean>>,
    notes: Map<Pair<Int, Int>, Set<Int>>,
    selected: Pair<Int, Int>?,
    conflicts: Set<Pair<Int, Int>>,
    gridSize: Int = 9,
    blockH: Int = 3,
    blockW: Int = 3,
    onCellClick: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val density = LocalDensity.current

        // Prefer full width; for large grids enforce a readable min cell and allow h-scroll.
        val minReadableCell: Dp = when {
            gridSize <= 9 -> 0.dp
            gridSize <= 12 -> 24.dp
            gridSize <= 16 -> 22.dp
            else -> 18.dp // 25×25
        }
        val fitCell = maxWidth / gridSize
        val maxCell: Dp = when {
            gridSize <= 4 -> 68.dp
            gridSize <= 6 -> 52.dp
            gridSize <= 9 -> 40.dp
            else -> 320.dp // no practical cap for large grids
        }
        val cellSize = when {
            gridSize <= 9 -> minOf(fitCell, maxCell)
            else -> maxOf(fitCell, minReadableCell).coerceAtMost(maxCell)
        }
        val boardWidth = cellSize * gridSize
        val needsHScroll = boardWidth > maxWidth + 0.5.dp

        // Font ~55–62% of cell for crisp digits/letters
        val numberSp: TextUnit = with(density) {
            val px = cellSize.toPx()
            val factor = when {
                gridSize <= 9 -> 0.48f
                gridSize <= 12 -> 0.52f
                gridSize <= 16 -> 0.58f
                else -> 0.62f
            }
            (px * factor / density.density).sp
        }
        val givenSp = numberSp * 1.05f

        val thickStroke = when {
            gridSize <= 9 -> 3.2f
            gridSize <= 16 -> 2.2f
            else -> 1.6f
        }
        val thinStroke = when {
            gridSize <= 9 -> 1.1f
            gridSize <= 16 -> 0.8f
            else -> 0.55f
        }

        val boardContent = @Composable {
            Box(
                modifier = Modifier
                    .size(boardWidth)
                    .clip(RoundedCornerShape(if (gridSize <= 9) 20.dp else 12.dp))
                    .background(SurfaceVariant)
                    .border(
                        if (gridSize <= 9) 2.dp else 1.dp,
                        Color(0xFF334155),
                        RoundedCornerShape(if (gridSize <= 9) 20.dp else 12.dp)
                    )
                    .drawBehind {
                        val cell = size.width / gridSize.toFloat()
                        val numBlockRows = gridSize / blockH
                        val numBlockCols = gridSize / blockW

                        for (b in 1 until numBlockRows) {
                            val y = cell * (b * blockH)
                            drawLine(
                                color = Color(0xFF64748B),
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = thickStroke
                            )
                        }
                        for (b in 1 until numBlockCols) {
                            val x = cell * (b * blockW)
                            drawLine(
                                color = Color(0xFF64748B),
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = thickStroke
                            )
                        }

                        for (i in 1 until gridSize) {
                            val isThickH = (i % blockH == 0)
                            val isThickW = (i % blockW == 0)
                            if (!isThickH) {
                                drawLine(
                                    color = Color(0xFF334155),
                                    start = Offset(0f, cell * i),
                                    end = Offset(size.width, cell * i),
                                    strokeWidth = thinStroke
                                )
                            }
                            if (!isThickW) {
                                drawLine(
                                    color = Color(0xFF334155),
                                    start = Offset(cell * i, 0f),
                                    end = Offset(cell * i, size.height),
                                    strokeWidth = thinStroke
                                )
                            }
                        }
                    }
            ) {
                Column {
                    repeat(gridSize) { row ->
                        Row {
                            repeat(gridSize) { col ->
                                val value = board.getOrNull(row)?.getOrNull(col) ?: 0
                                val isGiven = given.getOrNull(row)?.getOrNull(col) ?: false
                                val isSelected = selected == row to col
                                val isConflict = (row to col) in conflicts
                                val cellNotes = notes[row to col] ?: emptySet()

                                val isPeer = selected?.let { (sr, sc) ->
                                    row == sr || col == sc ||
                                        (row / blockH == sr / blockH && col / blockW == sc / blockW)
                                } ?: false

                                SudokuCell(
                                    value = value,
                                    isGiven = isGiven,
                                    isSelected = isSelected,
                                    isPeer = isPeer && !isSelected,
                                    isConflict = isConflict,
                                    notes = cellNotes,
                                    gridSize = gridSize,
                                    fontSize = if (isGiven) givenSp else numberSp,
                                    onClick = { onCellClick(row, col) },
                                    modifier = Modifier.size(cellSize)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (needsHScroll) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.Center
            ) {
                boardContent()
            }
        } else {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                boardContent()
            }
        }
    }
}

@Composable
private fun SudokuCell(
    value: Int,
    isGiven: Boolean,
    isSelected: Boolean,
    isPeer: Boolean,
    isConflict: Boolean,
    notes: Set<Int>,
    gridSize: Int,
    fontSize: TextUnit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected && gridSize <= 12) 1.06f else 1f,
        animationSpec = tween(durationMillis = 160),
        label = "cellScale"
    )

    val bgColor = when {
        isSelected -> SelectedCell.copy(alpha = 0.95f)
        isPeer -> HighlightPeer.copy(alpha = if (gridSize >= 16) 0.5f else 0.38f)
        else -> Color.Transparent
    }

    // Higher contrast on large grids so symbols stay readable
    val textColor = when {
        isConflict -> CellError
        isGiven -> if (gridSize >= 16) Color(0xFFF8FAFC) else CellGiven
        else -> if (gridSize >= 16) Color(0xFFC7D2FE) else CellUser
    }

    // Notes on every board size (4×4 … 25×25)
    val noteCols = when {
        gridSize <= 4 -> 2
        gridSize <= 6 -> 3
        gridSize <= 9 -> 3
        gridSize <= 12 -> 4
        gridSize <= 16 -> 4
        else -> 5
    }
    val noteRows = (gridSize + noteCols - 1) / noteCols
    val noteFont = when {
        gridSize <= 4 -> 10.sp
        gridSize <= 6 -> 9.sp
        gridSize <= 9 -> 8.sp
        gridSize <= 12 -> 6.sp
        gridSize <= 16 -> 5.sp
        else -> 4.sp
    }

    val glyphStyle = TextStyle(
        color = textColor,
        fontSize = fontSize,
        fontWeight = if (isGiven || gridSize >= 16) FontWeight.Bold else FontWeight.SemiBold,
        fontFamily = FontFamily.SansSerif,
        textAlign = TextAlign.Center,
        lineHeight = fontSize,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.Both
        )
    )

    Box(
        modifier = modifier
            .scale(scale)
            .background(bgColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (value != 0) {
            Text(
                text = SudokuSymbols.label(value),
                style = glyphStyle,
                maxLines = 1,
                softWrap = false
            )
        } else if (notes.isNotEmpty()) {
            // Fixed candidate positions so notes stay scannable (1 top-left, …)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (gridSize >= 16) 0.5.dp else 1.dp),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                for (blockRow in 0 until noteRows) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (blockCol in 0 until noteCols) {
                            val noteNum = blockRow * noteCols + blockCol + 1
                            val show = noteNum in notes && noteNum <= gridSize
                            Text(
                                text = if (show) SudokuSymbols.label(noteNum) else "",
                                color = if (isSelected) Color(0xFFC7D2FE) else Color(0xFF93C5FD),
                                fontSize = noteFont,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                style = TextStyle(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    lineHeight = noteFont
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
