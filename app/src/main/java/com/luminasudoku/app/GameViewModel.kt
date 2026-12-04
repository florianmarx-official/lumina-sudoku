package com.luminasudoku.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.luminasudoku.app.data.GameRepository
import com.luminasudoku.app.data.SavedGame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Screen { HOME, GAME, WIN, STATS, LEADERBOARD }

data class GameUiState(
    val puzzle: SudokuPuzzle? = null,
    val currentBoard: List<List<Int>> = emptyList(),
    val notes: Map<Pair<Int, Int>, Set<Int>> = emptyMap(),
    val selectedCell: Pair<Int, Int>? = null,
    val isNotesMode: Boolean = false,
    val elapsedMillis: Long = 0L,
    val isGenerating: Boolean = false,
    /** Difficulty while generating (for themed loading background). */
    val generatingDifficulty: Difficulty? = null,
    val hintsUsed: Int = 0,
    /** Wrong number placements this game (for Play Games "Perfekt"). */
    val mistakes: Int = 0,
    val isWin: Boolean = false,
    val conflicts: Set<Pair<Int, Int>> = emptySet(),
    val isDaily: Boolean = false,
    val dailyDate: String = ""
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = GameRepository(application)
    private val playGames = com.luminasudoku.app.data.PlayGamesRepository.getInstance(application)

    private val _screen = MutableStateFlow(Screen.HOME)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val _progress = MutableStateFlow(com.luminasudoku.app.data.Progress())
    val progress = _progress.asStateFlow()

    /** Endless paused games keyed by Difficulty.name */
    private val _pausedByDifficulty = MutableStateFlow<Map<String, SavedGame>>(emptyMap())
    val pausedByDifficulty = _pausedByDifficulty.asStateFlow()

    private var history = mutableListOf<GameSnapshot>()
    private var timerJob: kotlinx.coroutines.Job? = null

    /** Activity for Play Games clients (set from MainActivity). */
    private var activityProvider: (() -> android.app.Activity?)? = null

    fun setActivityProvider(provider: () -> android.app.Activity?) {
        activityProvider = provider
    }

    fun hasPausedGame(difficulty: Difficulty): Boolean {
        val g = _pausedByDifficulty.value[difficulty.name]
        return g != null && g.isResumable && !g.isDaily
    }

    data class GameSnapshot(
        val board: List<List<Int>>,
        val notes: Map<Pair<Int, Int>, Set<Int>>
    )

    // Rich statistics for the Stats screen
    data class AppStatistics(
        val totalSolved: Int,
        val totalPlayMinutes: Long,
        val currentStreak: Int,
        val bestStreak: Int, // for future
        val perDifficulty: Map<Difficulty, DiffStats>
    )

    data class DiffStats(
        val completed: Int,
        val bestTimeMillis: Long?,
        val averageTimeMillis: Long?
    )

    init {
        viewModelScope.launch {
            repo.progressFlow.collect { _progress.value = it }
        }
        viewModelScope.launch {
            repo.savedGamesFlow.collect { map ->
                _pausedByDifficulty.value = map.filterValues { it.isResumable && !it.isDaily }
            }
        }
        // Restore cloud stats when already signed in (Google / Play Games)
        viewModelScope.launch {
            try {
                val sync = com.luminasudoku.app.data.ProgressCloudSync.getInstance(getApplication())
                if (sync.canSync()) {
                    sync.pullAndMerge()
                }
            } catch (_: Exception) {
            }
        }
        // Always open on home — resume only via "Weiterspielen" on tiles.
    }

    /** Call after successful Google / Play Games login to restore cloud progress. */
    fun syncProgressFromCloud() {
        viewModelScope.launch {
            try {
                com.luminasudoku.app.data.ProgressCloudSync.getInstance(getApplication())
                    .pullAndMerge()
            } catch (_: Exception) {
            }
        }
    }

    // ==================== NAVIGATION & LEVELS ====================

    /** Start a brand-new endless puzzle (clears any paused game for this difficulty). */
    fun startGame(difficulty: Difficulty) {
        startNewEndless(difficulty)
    }

    /** Explicit "Neu starten" from home tiles. */
    fun restartGame(difficulty: Difficulty) {
        startNewEndless(difficulty)
    }

    /** Discard paused endless game without starting a new one ("Spiel beenden"). */
    fun endPausedGame(difficulty: Difficulty) {
        viewModelScope.launch {
            repo.clearSavedGame(difficulty, isDaily = false)
        }
    }

    /** Resume a paused endless game if available; otherwise start new. */
    fun resumeGame(difficulty: Difficulty) {
        viewModelScope.launch {
            val saved = repo.getSavedGame(difficulty, isDaily = false)
            if (saved != null && saved.isResumable) {
                restoreFromSaved(saved)
            } else {
                startNewEndless(difficulty)
            }
        }
    }

    private fun startNewEndless(difficulty: Difficulty) {
        _uiState.update {
            it.copy(
                isGenerating = true,
                isWin = false,
                isDaily = false,
                generatingDifficulty = difficulty
            )
        }
        _screen.value = Screen.GAME

        viewModelScope.launch(Dispatchers.Default) {
            // Drop previous pause for this difficulty before generating
            repo.clearSavedGame(difficulty, isDaily = false)

            val puzzle = SudokuEngine.generate(difficulty)
            val initialBoard = puzzle.puzzle

            _uiState.update {
                GameUiState(
                    puzzle = puzzle,
                    currentBoard = initialBoard.map { row -> row.toList() },
                    selectedCell = null,
                    isNotesMode = false,
                    elapsedMillis = 0,
                    isGenerating = false,
                    generatingDifficulty = null,
                    hintsUsed = 0,
                    mistakes = 0,
                    isDaily = false,
                    dailyDate = "",
                    isWin = false,
                    conflicts = emptySet(),
                    notes = emptyMap()
                )
            }
            history.clear()
            startTimer()
            saveCurrentGameState()
        }
    }

    private fun restoreFromSaved(saved: SavedGame) {
        val diff = try {
            Difficulty.valueOf(saved.difficulty)
        } catch (_: IllegalArgumentException) {
            Difficulty.EASY
        }

        if (!saved.isResumable) {
            startNewEndless(diff)
            return
        }

        _uiState.update {
            it.copy(isGenerating = true, generatingDifficulty = diff, isWin = false)
        }
        _screen.value = Screen.GAME

        viewModelScope.launch(Dispatchers.Default) {
            try {
                val puzzle = SudokuPuzzle(
                    puzzle = saved.puzzle,
                    solution = saved.solution,
                    puzzleNumber = saved.level,
                    difficulty = diff
                )
                val notes = saved.notes.mapNotNull { (k, v) ->
                    val parts = k.split("_")
                    if (parts.size != 2) return@mapNotNull null
                    val r = parts[0].toIntOrNull() ?: return@mapNotNull null
                    val c = parts[1].toIntOrNull() ?: return@mapNotNull null
                    (r to c) to v.toSet()
                }.toMap()

                val conflicts = SudokuEngine.getConflicts(
                    saved.board,
                    List(puzzle.size) { r ->
                        List(puzzle.size) { c -> puzzle.puzzle[r][c] != 0 }
                    },
                    diff
                )

                _uiState.update {
                    GameUiState(
                        puzzle = puzzle,
                        currentBoard = saved.board,
                        notes = notes,
                        selectedCell = null,
                        isNotesMode = false,
                        elapsedMillis = saved.elapsedMillis,
                        isGenerating = false,
                        generatingDifficulty = null,
                        hintsUsed = saved.hintsUsed,
                        mistakes = saved.mistakes,
                        isWin = false,
                        conflicts = conflicts,
                        isDaily = saved.isDaily,
                        dailyDate = saved.dailyDate
                    )
                }
                history.clear()
                startTimer() // continues counting from paused elapsed
            } catch (_: Exception) {
                repo.clearSavedGame(diff, isDaily = saved.isDaily)
                startNewEndless(diff)
            }
        }
    }

    fun startDailyChallenge(difficulty: Difficulty = Difficulty.HARD) {
        _uiState.update {
            it.copy(
                isGenerating = true,
                isWin = false,
                generatingDifficulty = difficulty
            )
        }
        _screen.value = Screen.GAME

        viewModelScope.launch(Dispatchers.Default) {
            val today = java.time.LocalDate.now()
            val dateString = today.toString()

            // Resume today's daily if already started; otherwise discard stale daily saves
            val paused = repo.getSavedGame(difficulty, isDaily = true)
            if (paused != null && paused.isResumable && paused.dailyDate == dateString) {
                restoreFromSaved(paused)
                return@launch
            }
            if (paused != null) {
                repo.clearSavedGame(difficulty, isDaily = true)
            }

            val dailyPuzzle = SudokuEngine.generateDaily(today, difficulty)

            _uiState.update {
                GameUiState(
                    puzzle = dailyPuzzle,
                    currentBoard = dailyPuzzle.puzzle.map { it.toList() },
                    selectedCell = null,
                    isNotesMode = false,
                    elapsedMillis = 0,
                    isGenerating = false,
                    generatingDifficulty = null,
                    hintsUsed = 0,
                    mistakes = 0,
                    isDaily = true,
                    dailyDate = dateString,
                    isWin = false,
                    conflicts = emptySet(),
                    notes = emptyMap()
                )
            }
            history.clear()
            startTimer()
            saveCurrentGameState()
        }
    }

    /** Leave game → pause timer and persist progress for later resume. */
    fun goToHome() {
        stopTimer()
        saveCurrentGameState()
        _screen.value = Screen.HOME
    }

    fun replayCurrentLevel() {
        val state = _uiState.value
        val p = state.puzzle ?: return
        if (state.isDaily) {
            // Fresh daily of same difficulty (new day seed still same until date changes)
            viewModelScope.launch {
                repo.clearSavedGame(p.difficulty, isDaily = true)
                startDailyChallenge(p.difficulty)
            }
        } else {
            startNewEndless(p.difficulty)
        }
    }

    // ==================== GAME ACTIONS ====================

    fun selectCell(row: Int, col: Int) {
        _uiState.update { it.copy(selectedCell = row to col) }
    }

    fun toggleNotesMode() {
        _uiState.update { it.copy(isNotesMode = !it.isNotesMode) }
    }

    fun inputNumber(num: Int) {
        val state = _uiState.value
        val cell = state.selectedCell ?: return
        val (r, c) = cell
        val puzzle = state.puzzle ?: return
        val given = puzzle.puzzle[r][c] != 0
        if (given) return
        if (num !in 1..puzzle.size) return

        saveSnapshot()

        if (state.isNotesMode) {
            // Pencil mark toggle — clear any user digit so notes are visible
            val newBoard = state.currentBoard.map { it.toMutableList() }
            if (newBoard[r][c] != 0) {
                newBoard[r][c] = 0
            }
            val currentNotes = state.notes[cell] ?: emptySet()
            val newNotes = if (num in currentNotes) currentNotes - num else currentNotes + num
            val newMap = if (newNotes.isEmpty()) state.notes - cell else state.notes + (cell to newNotes)
            val conflicts = SudokuEngine.getConflicts(
                newBoard.map { it.toList() },
                givenMatrix(),
                puzzle.difficulty
            )
            _uiState.update {
                it.copy(
                    currentBoard = newBoard.map { row -> row.toList() },
                    notes = newMap,
                    conflicts = conflicts
                )
            }
        } else {
            // Place number or erase (toggle same digit)
            val newBoard = state.currentBoard.map { it.toMutableList() }
            val old = newBoard[r][c]
            val placed = if (old == num) 0 else num
            newBoard[r][c] = placed

            val newNotes = state.notes.toMutableMap()
            // Always clear notes on this cell when placing/clearing a real digit
            newNotes.remove(cell)
            if (placed != 0) {
                removeNotesForPeers(newNotes, r, c, placed)
            }

            val isMistake =
                placed != 0 && puzzle.solution.getOrNull(r)?.getOrNull(c)?.let { it != placed } == true
            val conflicts = SudokuEngine.getConflicts(
                newBoard.map { it.toList() },
                givenMatrix(),
                puzzle.difficulty
            )
            _uiState.update {
                it.copy(
                    currentBoard = newBoard.map { row -> row.toList() },
                    notes = newNotes,
                    conflicts = conflicts,
                    mistakes = if (isMistake) it.mistakes + 1 else it.mistakes
                )
            }

            checkWin()
        }
        saveCurrentGameState()
    }

    private fun removeNotesForPeers(notes: MutableMap<Pair<Int, Int>, Set<Int>>, row: Int, col: Int, num: Int) {
        val p = _uiState.value.puzzle ?: return
        val size = p.size
        val blockH = p.difficulty.blockRows
        val blockW = p.difficulty.blockCols

        fun strip(cell: Pair<Int, Int>) {
            val current = notes[cell] ?: return
            val next = current - num
            if (next.isEmpty()) notes.remove(cell) else notes[cell] = next
        }

        for (c in 0 until size) strip(row to c)
        for (r in 0 until size) strip(r to col)

        val sr = (row / blockH) * blockH
        val sc = (col / blockW) * blockW
        for (r in sr until sr + blockH) {
            for (c in sc until sc + blockW) strip(r to c)
        }
    }

    private fun givenMatrix(): List<List<Boolean>> {
        val p = _uiState.value.puzzle ?: return emptyList()
        val size = p.size
        return List(size) { row ->
            List(size) { col -> p.puzzle.getOrNull(row)?.getOrNull(col) != 0 }
        }
    }

    fun eraseCell() {
        val state = _uiState.value
        val cell = state.selectedCell ?: return
        val (r, c) = cell
        val puzzle = state.puzzle ?: return
        if (puzzle.puzzle[r][c] != 0) return // given

        saveSnapshot()
        val newBoard = state.currentBoard.map { it.toMutableList() }
        newBoard[r][c] = 0

        val newNotes = state.notes - cell
        val conflicts = SudokuEngine.getConflicts(newBoard.map { it.toList() }, givenMatrix(), puzzle.difficulty)

        _uiState.update {
            it.copy(currentBoard = newBoard.map { it.toList() }, notes = newNotes, conflicts = conflicts)
        }
        saveCurrentGameState()
    }

    fun useHint() {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        val size = puzzle.size

        val emptyCells = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (state.currentBoard.getOrNull(r)?.getOrNull(c) == 0 &&
                    puzzle.puzzle.getOrNull(r)?.getOrNull(c) == 0) {
                    emptyCells += r to c
                }
            }
        }
        if (emptyCells.isEmpty()) return

        // Pick first empty and fill correct value
        val (r, c) = emptyCells.first()
        saveSnapshot()

        val newBoard = state.currentBoard.map { it.toMutableList() }
        newBoard[r][c] = puzzle.solution[r][c]

        // Clear notes there
        val newNotes = state.notes - (r to c)

        _uiState.update {
            it.copy(
                currentBoard = newBoard.map { it.toList() },
                notes = newNotes,
                hintsUsed = it.hintsUsed + 1,
                selectedCell = r to c,
                conflicts = SudokuEngine.getConflicts(newBoard.map { it.toList() }, givenMatrix(), puzzle.difficulty)
            )
        }
        checkWin()
        saveCurrentGameState()
    }

    fun undo() {
        if (history.isEmpty()) return
        // Avoid Kotlin removeLast()/removeFirst() — conflict with Java on Android 14 and below
        val last = history.removeAt(history.lastIndex)
        _uiState.update {
            it.copy(currentBoard = last.board, notes = last.notes)
        }
        saveCurrentGameState()
    }

    private fun saveSnapshot() {
        val s = _uiState.value
        history.add(GameSnapshot(s.currentBoard, s.notes))
        if (history.size > 25) history.removeAt(0)
    }

    // ==================== TIMER ====================

    private fun startTimer() {
        stopTimer()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                _uiState.update { it.copy(elapsedMillis = it.elapsedMillis + 1000) }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    // ==================== WIN CONDITION ====================

    private fun checkWin() {
        val state = _uiState.value
        val p = state.puzzle ?: return
        val board = state.currentBoard

        val complete = board.flatten().none { it == 0 }
        if (!complete) return

        // Verify against solution (or use solver)
        val isCorrect = board.indices.all { r ->
            board[r].indices.all { c -> board[r][c] == p.solution[r][c] }
        }

        if (isCorrect) {
            stopTimer()
            _uiState.update { it.copy(isWin = true) }

            viewModelScope.launch {
                val isDailyGame = state.isDaily
                val dailyDateStr = state.dailyDate

                repo.incrementPuzzlesSolved(p.difficulty)
                val previousBest = repo.getBestTime(p.difficulty)
                val isNewBest = previousBest == null || state.elapsedMillis < previousBest
                repo.saveBestTime(p.difficulty, state.elapsedMillis)
                repo.recordWin(p.difficulty, state.elapsedMillis, isDailyGame, dailyDateStr)
                // Finished → remove paused slot so home no longer shows Weiterspielen
                repo.clearSavedGame(p.difficulty, isDaily = isDailyGame)

                if (isNewBest && !isDailyGame) {
                    try {
                        val leaderboard = com.luminasudoku.app.data.LeaderboardRepository.getInstance(getApplication())
                        leaderboard.submitBestTime(p.difficulty, state.elapsedMillis)
                    } catch (_: Exception) {
                        // Offline / Firebase not configured — local score still saved
                    }
                }
                // Play Games native leaderboards + achievements (no-op until IDs set)
                try {
                    val lifetime = repo.getProgress().totalSolved()
                    playGames.onPuzzleSolved(
                        activity = activityProvider?.invoke(),
                        difficulty = p.difficulty,
                        elapsedMillis = state.elapsedMillis,
                        isDaily = isDailyGame,
                        hintsUsed = state.hintsUsed,
                        mistakes = state.mistakes,
                        lifetimeSolved = lifetime.toLong()
                    )
                } catch (_: Exception) {
                    // Play Games optional
                }
                _screen.value = Screen.WIN
            }
        }
    }

    fun goToNextLevel() {
        val p = _uiState.value.puzzle ?: return
        startGame(p.difficulty)   // Just generate another fresh puzzle of the same difficulty
    }

    // ==================== PERSISTENCE ====================

    private fun saveCurrentGameState() {
        val state = _uiState.value
        val p = state.puzzle ?: return
        if (state.isWin || state.isGenerating) return
        viewModelScope.launch {
            val notesMap = state.notes.mapKeys { "${it.key.first}_${it.key.second}" }
            val saved = SavedGame(
                difficulty = p.difficulty.name,
                level = p.puzzleNumber,
                board = state.currentBoard,
                puzzle = p.puzzle,
                solution = p.solution,
                notes = notesMap.mapValues { it.value.toList() },
                elapsedMillis = state.elapsedMillis,
                hintsUsed = state.hintsUsed,
                mistakes = state.mistakes,
                isDaily = state.isDaily,
                dailyDate = state.dailyDate
            )
            repo.saveGame(saved)
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            Difficulty.entries.forEach { d ->
                repo.clearSavedGame(d, isDaily = false)
                repo.clearSavedGame(d, isDaily = true)
            }
        }
    }

    // ==================== RICH STATISTICS ====================

    fun getStatistics(): AppStatistics {
        val p = _progress.value

        val difficulties = Difficulty.entries
        val perDiff = mutableMapOf<Difficulty, DiffStats>()

        difficulties.forEach { diff ->
            val completed = p.puzzlesSolved(diff)
            val best = p.bestTimes[diff.name]
            val avg = if (completed > 0 && p.totalPlayTimeMillis > 0) {
                p.totalPlayTimeMillis / completed.coerceAtLeast(1)
            } else null

            perDiff[diff] = DiffStats(
                completed = completed,
                bestTimeMillis = best,
                averageTimeMillis = avg
            )
        }

        val totalSolved = p.gamesCompleted.values.sum()
        val totalMinutes = p.totalPlayTimeMillis / 60000

        return AppStatistics(
            totalSolved = totalSolved,
            totalPlayMinutes = totalMinutes,
            currentStreak = p.dailyStreak,
            bestStreak = p.dailyStreak, // can be improved later
            perDifficulty = perDiff
        )
    }

    fun openStatistics() {
        _screen.value = Screen.STATS
    }

    fun closeStatistics() {
        _screen.value = Screen.HOME
    }

    fun openLeaderboard() {
        _screen.value = Screen.LEADERBOARD
    }

    fun closeLeaderboard() {
        _screen.value = Screen.HOME
    }

    // ==================== SHARE ====================

    fun getShareText(): String {
        val state = _uiState.value
        val p = state.puzzle ?: return "Ich habe gerade ein Sudoku-Puzzle bei Lumina Sudoku gelöst!"

        val time = formatTimeForShare(state.elapsedMillis)
        val diff = p.difficulty.displayName
        val levelText = if (state.isDaily) "der täglichen Challenge" else "einem ${diff} Puzzle"

        return buildString {
            appendLine("🔥 Ich habe $levelText in Lumina Sudoku gelöst!")
            appendLine("⏱️ Zeit: $time")
            if (state.hintsUsed == 0) appendLine("⭐ Ohne Tipps!")
            appendLine()
            append("Lumina Sudoku — Moderne Sudoku-Puzzles mit unendlich vielen Levels")
        }
    }

    private fun formatTimeForShare(millis: Long): String {
        val totalSec = millis / 1000
        val m = totalSec / 60
        val s = totalSec % 60
        return "%02d:%02d".format(m, s)
    }
}
