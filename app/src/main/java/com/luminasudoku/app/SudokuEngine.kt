package com.luminasudoku.app

import kotlin.random.Random

enum class Difficulty(
    val displayName: String,
    val minClues: Int,
    val maxClues: Int,
    val id: Int,
    val boardSize: Int,
    val blockRows: Int,
    val blockCols: Int
) {
    /** 4×4 with 2×2 blocks — beginner */
    EASY("Leicht", 8, 11, 0, 4, 2, 2),
    /** 6×6 with 2×3 blocks — intermediate */
    MEDIUM("Mittel", 18, 24, 1, 6, 2, 3),
    /** Classic 9×9 — advanced */
    HARD("Schwer", 24, 32, 2, 9, 3, 3),
    /** 12×12 with 3×4 blocks */
    EXPERT("Sehr schwer", 58, 75, 3, 12, 3, 4),
    /** 16×16 with 4×4 blocks */
    EXTREME("Extrem schwer", 130, 165, 4, 16, 4, 4),
    /**
     * 25×25 with 5×5 blocks — giant grid.
     * Branding "Unlösbar" — huge, still uniquely solvable.
     */
    IMPOSSIBLE("Unlösbar", 380, 430, 5, 25, 5, 5);

    val gridLabel: String get() = "${boardSize}×${boardSize}"
}

data class SudokuPuzzle(
    val puzzle: List<List<Int>>,   // 0 = leer
    val solution: List<List<Int>>,
    val puzzleNumber: Int = 0,      // only used for display / daily
    val difficulty: Difficulty
) {
    val size: Int get() = difficulty.boardSize
    val clues: Int get() = puzzle.sumOf { row -> row.count { it != 0 } }
}

/**
 * Core Sudoku Engine — 4×4 … 25×25.
 * Guarantees unique solutions via dig-and-check (small) or
 * remove-then-repair uniqueness (large boards).
 */
object SudokuEngine {

    fun generate(difficulty: Difficulty, puzzleNumber: Int = 0): SudokuPuzzle {
        val seed = System.currentTimeMillis() + (difficulty.id * 99991L) + puzzleNumber * 17L
        val random = Random(seed)
        return generateWithRandom(difficulty, puzzleNumber, random)
    }

    /**
     * Deterministic daily challenge for a given day + difficulty.
     * Same date+difficulty always yields the same puzzle (all players / restarts).
     */
    fun generateDaily(date: java.time.LocalDate, difficulty: Difficulty = Difficulty.HARD): SudokuPuzzle {
        val epoch = date.toEpochDay()
        val seed = epoch * 9973L + 123456789L + difficulty.id * 1_000_003L
        val random = Random(seed)
        val dayOfYear = date.dayOfYear
        val year = date.year % 100
        val puzzleNumber = year * 1000 + dayOfYear + difficulty.id * 100_000
        return generateWithRandom(difficulty, puzzleNumber, random)
    }

    private fun generateWithRandom(
        difficulty: Difficulty,
        puzzleNumber: Int,
        random: Random
    ): SudokuPuzzle {
        val size = difficulty.boardSize
        val blockH = difficulty.blockRows
        val blockW = difficulty.blockCols

        val solved = generateFullSolution(size, blockH, blockW, random)
        val puzzle = removeNumbersKeepingUniqueSolution(solved, difficulty, random, size, blockH, blockW)

        return SudokuPuzzle(
            puzzle = puzzle.map { it.toList() },
            solution = solved.map { it.toList() },
            puzzleNumber = puzzleNumber,
            difficulty = difficulty
        )
    }

    // ==================== SOLUTION GENERATION ====================

    private fun generateFullSolution(size: Int, blockH: Int, blockW: Int, random: Random): Array<IntArray> {
        // Prefer structured fill for square-block boards (9, 16, 25).
        if (blockH == blockW && size % blockH == 0) {
            for (attempt in 0 until 8) {
                val board = Array(size) { IntArray(size) }
                fillDiagonalBlocks(board, size, blockH, blockW, random)
                if (solveBoardFast(board, size, blockH, blockW, random)) {
                    return board
                }
            }
        }
        // Fallback / non-square blocks (6×6, 12×12): pure backtracking
        for (attempt in 0 until 12) {
            val board = Array(size) { IntArray(size) }
            if (solveBoardFast(board, size, blockH, blockW, random)) {
                return board
            }
        }
        // Last resort: empty board + deterministic order (should almost never hit)
        val board = Array(size) { IntArray(size) }
        solveBoardFast(board, size, blockH, blockW, Random(1))
        return board
    }

    private fun fillDiagonalBlocks(board: Array<IntArray>, size: Int, blockH: Int, blockW: Int, random: Random) {
        val step = blockH
        var b = 0
        while (b * step < size) {
            val nums = (1..size).shuffled(random)
            var idx = 0
            for (i in 0 until blockH) {
                for (j in 0 until blockW) {
                    val r = b * blockH + i
                    val c = b * blockW + j
                    if (r < size && c < size) {
                        board[r][c] = nums[idx++]
                    }
                }
            }
            b++
        }
    }

    /** Fast solver with bitmasks + MRV (minimum remaining values). */
    private fun solveBoardFast(
        board: Array<IntArray>,
        size: Int,
        blockH: Int,
        blockW: Int,
        random: Random
    ): Boolean {
        val rowMask = IntArray(size)
        val colMask = IntArray(size)
        val boxMask = IntArray(size)
        val boxesPerRow = size / blockW

        fun boxIndex(r: Int, c: Int) = (r / blockH) * boxesPerRow + (c / blockW)

        for (r in 0 until size) {
            for (c in 0 until size) {
                val v = board[r][c]
                if (v != 0) {
                    val bit = 1 shl v
                    rowMask[r] = rowMask[r] or bit
                    colMask[c] = colMask[c] or bit
                    boxMask[boxIndex(r, c)] = boxMask[boxIndex(r, c)] or bit
                }
            }
        }

        fun candidates(r: Int, c: Int): Int {
            val used = rowMask[r] or colMask[c] or boxMask[boxIndex(r, c)]
            // bits 1..size available
            return ((1 shl (size + 1)) - 2) and used.inv()
        }

        fun findBestEmpty(): Pair<Int, Int>? {
            var bestR = -1
            var bestC = -1
            var bestCount = Int.MAX_VALUE
            for (r in 0 until size) {
                for (c in 0 until size) {
                    if (board[r][c] == 0) {
                        val mask = candidates(r, c)
                        val cnt = Integer.bitCount(mask)
                        if (cnt == 0) return r to c // dead end, but return to fail fast
                        if (cnt < bestCount) {
                            bestCount = cnt
                            bestR = r
                            bestC = c
                            if (cnt == 1) return bestR to bestC
                        }
                    }
                }
            }
            return if (bestR >= 0) bestR to bestC else null
        }

        fun place(r: Int, c: Int, v: Int) {
            board[r][c] = v
            val bit = 1 shl v
            rowMask[r] = rowMask[r] or bit
            colMask[c] = colMask[c] or bit
            boxMask[boxIndex(r, c)] = boxMask[boxIndex(r, c)] or bit
        }

        fun unplace(r: Int, c: Int, v: Int) {
            board[r][c] = 0
            val bit = 1 shl v
            rowMask[r] = rowMask[r] and bit.inv()
            colMask[c] = colMask[c] and bit.inv()
            boxMask[boxIndex(r, c)] = boxMask[boxIndex(r, c)] and bit.inv()
        }

        fun dfs(): Boolean {
            val cell = findBestEmpty() ?: return true
            val (r, c) = cell
            var mask = candidates(r, c)
            if (mask == 0) return false

            // Build shuffled candidate list
            val nums = ArrayList<Int>(size)
            var m = mask
            while (m != 0) {
                val v = Integer.numberOfTrailingZeros(m)
                nums.add(v)
                m = m and (m - 1)
            }
            nums.shuffle(random)

            for (v in nums) {
                place(r, c, v)
                if (dfs()) return true
                unplace(r, c, v)
            }
            return false
        }

        return dfs()
    }

    // ==================== PUZZLE CREATION ====================

    private fun removeNumbersKeepingUniqueSolution(
        solved: Array<IntArray>,
        difficulty: Difficulty,
        random: Random,
        size: Int,
        blockH: Int,
        blockW: Int
    ): Array<IntArray> {
        val puzzle = Array(size) { row -> solved[row].clone() }
        val targetClues = random.nextInt(difficulty.minClues, difficulty.maxClues + 1)

        // Large boards: bulk-remove then repair uniqueness (much faster than dig-per-cell).
        if (size >= 12) {
            bulkRemoveThenRepair(puzzle, solved, targetClues, difficulty.minClues, random, size, blockH, blockW)
            return puzzle
        }

        val positions = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until size) for (c in 0 until size) positions.add(r to c)
        positions.shuffle(random)

        var cluesLeft = size * size

        for ((row, col) in positions) {
            if (cluesLeft <= targetClues) break

            val backup = puzzle[row][col]
            if (backup == 0) continue

            puzzle[row][col] = 0
            cluesLeft--

            val solutions = countSolutions(puzzle, size, blockH, blockW, limit = 2)
            if (solutions != 1) {
                puzzle[row][col] = backup
                cluesLeft++
            }
        }

        while (cluesLeft < difficulty.minClues) {
            val empties = mutableListOf<Pair<Int, Int>>()
            for (r in 0 until size) for (c in 0 until size) if (puzzle[r][c] == 0) empties.add(r to c)
            if (empties.isEmpty()) break
            val (r, c) = empties.random(random)
            puzzle[r][c] = solved[r][c]
            cluesLeft++
        }

        return puzzle
    }

    /**
     * Remove down to targetClues without checks, then re-add solution cells
     * until the puzzle has exactly one solution (or minClues floor).
     */
    private fun bulkRemoveThenRepair(
        puzzle: Array<IntArray>,
        solved: Array<IntArray>,
        targetClues: Int,
        minClues: Int,
        random: Random,
        size: Int,
        blockH: Int,
        blockW: Int
    ) {
        val positions = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until size) for (c in 0 until size) positions.add(r to c)
        positions.shuffle(random)

        var cluesLeft = size * size
        for ((row, col) in positions) {
            if (cluesLeft <= targetClues) break
            if (puzzle[row][col] == 0) continue
            puzzle[row][col] = 0
            cluesLeft--
        }

        // Repair uniqueness by putting clues back
        val empties = positions.filter { (r, c) -> puzzle[r][c] == 0 }.toMutableList()
        empties.shuffle(random)

        var guard = 0
        while (guard++ < size * size) {
            val sols = countSolutions(puzzle, size, blockH, blockW, limit = 2)
            if (sols == 1) break
            if (empties.isEmpty()) break
            // Multi-solution or unsolvable — re-add a clue
            val (r, c) = empties.removeAt(empties.lastIndex)
            puzzle[r][c] = solved[r][c]
            cluesLeft++
            if (cluesLeft >= size * size) break
        }

        // Optional careful dig — skip on giant 25×25 (repair already slow enough)
        if (cluesLeft > minClues && size <= 16) {
            val filled = mutableListOf<Pair<Int, Int>>()
            for (r in 0 until size) for (c in 0 until size) {
                if (puzzle[r][c] != 0) filled.add(r to c)
            }
            filled.shuffle(random)
            var tries = 0
            val maxTries = if (size <= 12) filled.size else minOf(filled.size, 80)
            for ((row, col) in filled) {
                if (cluesLeft <= minClues || tries++ >= maxTries) break
                val backup = puzzle[row][col]
                puzzle[row][col] = 0
                val sols = countSolutions(puzzle, size, blockH, blockW, limit = 2)
                if (sols == 1) {
                    cluesLeft--
                } else {
                    puzzle[row][col] = backup
                }
            }
        }
    }

    // ==================== GENERALIZED SOLVER (MRV + bitmasks) ====================

    private fun isSafe(board: Array<IntArray>, row: Int, col: Int, num: Int, size: Int, blockH: Int, blockW: Int): Boolean {
        for (c in 0 until size) if (board[row][c] == num) return false
        for (r in 0 until size) if (board[r][col] == num) return false
        val startRow = (row / blockH) * blockH
        val startCol = (col / blockW) * blockW
        for (r in 0 until blockH) {
            for (c in 0 until blockW) {
                if (board[startRow + r][startCol + c] == num) return false
            }
        }
        return true
    }

    fun countSolutions(board: Array<IntArray>, size: Int, blockH: Int, blockW: Int, limit: Int = 2): Int {
        val rowMask = IntArray(size)
        val colMask = IntArray(size)
        val boxMask = IntArray(size)
        val boxesPerRow = size / blockW
        // Budget prevents multi-second hangs on giant sparse boards
        val nodeBudget = when {
            size <= 9 -> 500_000
            size <= 12 -> 300_000
            size <= 16 -> 200_000
            else -> 120_000
        }
        var nodes = 0

        fun boxIndex(r: Int, c: Int) = (r / blockH) * boxesPerRow + (c / blockW)

        val work = Array(size) { board[it].clone() }
        for (r in 0 until size) {
            for (c in 0 until size) {
                val v = work[r][c]
                if (v != 0) {
                    val bit = 1 shl v
                    if ((rowMask[r] and bit) != 0 || (colMask[c] and bit) != 0 ||
                        (boxMask[boxIndex(r, c)] and bit) != 0
                    ) {
                        return 0
                    }
                    rowMask[r] = rowMask[r] or bit
                    colMask[c] = colMask[c] or bit
                    boxMask[boxIndex(r, c)] = boxMask[boxIndex(r, c)] or bit
                }
            }
        }

        var count = 0
        val allMask = (1 shl (size + 1)) - 2 // bits 1..size

        fun candidates(r: Int, c: Int): Int {
            val used = rowMask[r] or colMask[c] or boxMask[boxIndex(r, c)]
            return allMask and used.inv()
        }

        fun findBestEmpty(): Pair<Int, Int>? {
            var bestR = -1
            var bestC = -1
            var bestCount = Int.MAX_VALUE
            for (r in 0 until size) {
                for (c in 0 until size) {
                    if (work[r][c] == 0) {
                        val mask = candidates(r, c)
                        val cnt = Integer.bitCount(mask)
                        if (cnt == 0) return r to c
                        if (cnt < bestCount) {
                            bestCount = cnt
                            bestR = r
                            bestC = c
                            if (cnt == 1) return bestR to bestC
                        }
                    }
                }
            }
            return if (bestR >= 0) bestR to bestC else null
        }

        fun dfs(): Boolean {
            if (count >= limit) return true
            if (++nodes > nodeBudget) {
                // Treat timeout as "not unique enough" so repair adds clues
                count = maxOf(count, 2)
                return true
            }
            val cell = findBestEmpty()
            if (cell == null) {
                count++
                return count >= limit
            }
            val (r, c) = cell
            var mask = candidates(r, c)
            if (mask == 0) return false

            while (mask != 0) {
                val v = Integer.numberOfTrailingZeros(mask)
                mask = mask and (mask - 1)
                val bit = 1 shl v
                work[r][c] = v
                rowMask[r] = rowMask[r] or bit
                colMask[c] = colMask[c] or bit
                boxMask[boxIndex(r, c)] = boxMask[boxIndex(r, c)] or bit

                if (dfs() && count >= limit) {
                    work[r][c] = 0
                    rowMask[r] = rowMask[r] and bit.inv()
                    colMask[c] = colMask[c] and bit.inv()
                    boxMask[boxIndex(r, c)] = boxMask[boxIndex(r, c)] and bit.inv()
                    return true
                }

                work[r][c] = 0
                rowMask[r] = rowMask[r] and bit.inv()
                colMask[c] = colMask[c] and bit.inv()
                boxMask[boxIndex(r, c)] = boxMask[boxIndex(r, c)] and bit.inv()
            }
            return count >= limit
        }

        dfs()
        return count
    }

    fun solve(board: Array<IntArray>, size: Int, blockH: Int, blockW: Int): Boolean {
        return solveBoardFast(board, size, blockH, blockW, Random.Default)
    }

    // ==================== HELPER FOR GAME (size-aware) ====================

    fun getConflicts(
        board: List<List<Int>>,
        given: List<List<Boolean>>,
        difficulty: Difficulty
    ): Set<Pair<Int, Int>> {
        val size = difficulty.boardSize
        val blockH = difficulty.blockRows
        val blockW = difficulty.blockCols

        val conflicts = mutableSetOf<Pair<Int, Int>>()
        for (r in 0 until size) {
            for (c in 0 until size) {
                val v = board[r][c]
                if (v == 0 || given[r][c]) continue
                if (!isValidPlacement(board, r, c, v, size, blockH, blockW)) {
                    conflicts.add(r to c)
                }
            }
        }
        return conflicts
    }

    private fun isValidPlacement(
        board: List<List<Int>>,
        row: Int,
        col: Int,
        num: Int,
        size: Int,
        blockH: Int,
        blockW: Int
    ): Boolean {
        if (num == 0) return true

        for (c in 0 until size) if (c != col && board[row][c] == num) return false
        for (r in 0 until size) if (r != row && board[r][col] == num) return false

        val sr = (row / blockH) * blockH
        val sc = (col / blockW) * blockW
        for (r in 0 until blockH) {
            for (c in 0 until blockW) {
                val rr = sr + r
                val cc = sc + c
                if ((rr != row || cc != col) && board[rr][cc] == num) return false
            }
        }
        return true
    }
}
