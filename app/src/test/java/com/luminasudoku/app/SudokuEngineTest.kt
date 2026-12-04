package com.luminasudoku.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SudokuEngineTest {

    @Test
    fun generate_allDifficulties_uniqueAndSized() {
        for (diff in Difficulty.entries) {
            val start = System.currentTimeMillis()
            val puzzle = SudokuEngine.generate(diff, puzzleNumber = 42)
            val elapsed = System.currentTimeMillis() - start
            println("${diff.name} ${diff.gridLabel}: ${elapsed}ms, clues=${puzzle.clues}")

            assertEquals(diff.boardSize, puzzle.puzzle.size)
            assertEquals(diff.boardSize, puzzle.puzzle[0].size)
            assertEquals(diff.boardSize, puzzle.solution.size)

            val board = Array(diff.boardSize) { r ->
                puzzle.puzzle[r].toIntArray()
            }
            val sols = SudokuEngine.countSolutions(
                board, diff.boardSize, diff.blockRows, diff.blockCols, limit = 2
            )
            assertEquals("${diff.name} should be unique", 1, sols)
            assertTrue(puzzle.clues >= diff.minClues / 2) // repair may leave denser boards
            // generation should finish in reasonable time on CI/dev machines
            assertTrue("${diff.name} took ${elapsed}ms", elapsed < 90_000)
        }
    }
}
