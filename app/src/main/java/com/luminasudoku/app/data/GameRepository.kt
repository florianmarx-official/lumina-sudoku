package com.luminasudoku.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.luminasudoku.app.Difficulty
import com.luminasudoku.app.SudokuPuzzle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "lumina_sudoku_prefs")

@Serializable
data class SavedGame(
    val difficulty: String,
    val level: Int = 0,
    /** Current filled board (0 = empty). */
    val board: List<List<Int>>,
    /** Initial clue grid (non-zero = given). Required for correct resume. */
    val puzzle: List<List<Int>> = emptyList(),
    /** Full solution. Required for correct resume. */
    val solution: List<List<Int>> = emptyList(),
    val notes: Map<String, List<Int>> = emptyMap(), // "r_c" -> list of pencil marks
    val elapsedMillis: Long = 0L,
    val hintsUsed: Int = 0,
    val mistakes: Int = 0,
    val isDaily: Boolean = false,
    val dailyDate: String = ""
) {
    val isResumable: Boolean
        get() = board.isNotEmpty() &&
            puzzle.isNotEmpty() &&
            solution.isNotEmpty() &&
            puzzle.size == board.size &&
            solution.size == board.size
}

@Serializable
data class Progress(
    // Endless model per difficulty (legacy fields + new hard modes)
    val puzzlesSolvedEasy: Int = 0,
    val puzzlesSolvedMedium: Int = 0,
    val puzzlesSolvedHard: Int = 0,
    val puzzlesSolvedExpert: Int = 0,
    val puzzlesSolvedExtreme: Int = 0,
    val puzzlesSolvedImpossible: Int = 0,

    val bestTimes: Map<String, Long> = emptyMap(), // "EASY" -> millis (best ever)

    // Enhanced statistics
    val gamesCompleted: Map<String, Int> = emptyMap(),
    val totalPlayTimeMillis: Long = 0L,
    val dailyStreak: Int = 0,
    /** Last calendar day (yyyy-MM-dd) on which any daily challenge was completed (for streak). */
    val lastDailyCompleted: String = "",
    /**
     * Per-difficulty last completion date of the daily challenge.
     * Key = Difficulty.name, value = yyyy-MM-dd.
     */
    val dailyCompletedByDifficulty: Map<String, String> = emptyMap(),

    /** Display name for online leaderboard */
    val displayName: String = "",
    /** Whether the user has set a custom display name */
    val displayNameSet: Boolean = false
) {
    fun totalSolved(): Int = Difficulty.entries.sumOf { puzzlesSolved(it) }

    fun puzzlesSolved(difficulty: Difficulty): Int = when (difficulty) {
        Difficulty.EASY -> puzzlesSolvedEasy
        Difficulty.MEDIUM -> puzzlesSolvedMedium
        Difficulty.HARD -> puzzlesSolvedHard
        Difficulty.EXPERT -> puzzlesSolvedExpert
        Difficulty.EXTREME -> puzzlesSolvedExtreme
        Difficulty.IMPOSSIBLE -> puzzlesSolvedImpossible
    }

    fun withPuzzlesSolved(difficulty: Difficulty, count: Int): Progress = when (difficulty) {
        Difficulty.EASY -> copy(puzzlesSolvedEasy = count)
        Difficulty.MEDIUM -> copy(puzzlesSolvedMedium = count)
        Difficulty.HARD -> copy(puzzlesSolvedHard = count)
        Difficulty.EXPERT -> copy(puzzlesSolvedExpert = count)
        Difficulty.EXTREME -> copy(puzzlesSolvedExtreme = count)
        Difficulty.IMPOSSIBLE -> copy(puzzlesSolvedImpossible = count)
    }

    fun isDailyCompletedToday(
        difficulty: Difficulty,
        today: String = java.time.LocalDate.now().toString()
    ): Boolean = dailyCompletedByDifficulty[difficulty.name] == today

    fun dailyCompletedCountToday(today: String = java.time.LocalDate.now().toString()): Int =
        dailyCompletedByDifficulty.values.count { it == today }
}

class GameRepository(private val context: Context) {

    private val json = Json { 
        ignoreUnknownKeys = true 
        prettyPrint = false 
        coerceInputValues = true
    }

    // Safe readers that never crash on old/corrupt data
    private suspend fun getSafeProgress(): Progress {
        return try {
            val prefs = context.dataStore.data.first()
            prefs[progressKey]?.let { json.decodeFromString<Progress>(it) } ?: Progress()
        } catch (_: Exception) {
            // Corrupt or incompatible old data → delete it
            context.dataStore.edit { it.remove(progressKey) }
            Progress()
        }
    }

    private suspend fun getSafeSavedGames(): Map<String, SavedGame> {
        return try {
            val prefs = context.dataStore.data.first()
            // New multi-slot format
            prefs[savedGamesKey]?.let {
                return json.decodeFromString<Map<String, SavedGame>>(it)
            }
            // Migrate legacy single current_game if present
            prefs[currentGameKey]?.let { raw ->
                val legacy = json.decodeFromString<SavedGame>(raw)
                val map = mapOf(legacy.difficulty to legacy)
                context.dataStore.edit { e ->
                    e[savedGamesKey] = json.encodeToString(map)
                    e.remove(currentGameKey)
                }
                return map
            }
            emptyMap()
        } catch (_: Exception) {
            emptyMap()
        }
    }

    // Keys
    private val currentGameKey = stringPreferencesKey("current_game") // legacy
    private val savedGamesKey = stringPreferencesKey("saved_games_v2")
    private val progressKey = stringPreferencesKey("progress")
    private val onboardingDoneKey = booleanPreferencesKey("onboarding_done_v1")
    private val ratePromptDoneKey = booleanPreferencesKey("rate_prompt_done_v1")
    private val winsForRateKey = intPreferencesKey("wins_for_rate_prompt")

    // ==================== ONBOARDING ====================

    suspend fun isOnboardingDone(): Boolean {
        return try {
            context.dataStore.data.first()[onboardingDoneKey] == true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun setOnboardingDone(done: Boolean = true) {
        context.dataStore.edit { it[onboardingDoneKey] = done }
    }

    /** ASO: prompt rating after a few wins, only once. */
    suspend fun recordWinForRatePrompt(): Boolean {
        return try {
            val prefs = context.dataStore.data.first()
            if (prefs[ratePromptDoneKey] == true) return false
            val wins = (prefs[winsForRateKey] ?: 0) + 1
            context.dataStore.edit { it[winsForRateKey] = wins }
            wins == 3 || wins == 8 // after 3rd and 8th win if not yet rated path
        } catch (_: Exception) {
            false
        }
    }

    suspend fun markRatePromptDone() {
        context.dataStore.edit { it[ratePromptDoneKey] = true }
    }

    // ==================== PAUSED / IN-PROGRESS GAMES (per difficulty) ====================

    /** Endless (non-daily) slots keyed by Difficulty.name */
    val savedGamesFlow: Flow<Map<String, SavedGame>> = context.dataStore.data.map {
        getSafeSavedGames()
    }

    suspend fun getSavedGames(): Map<String, SavedGame> = getSafeSavedGames()

    suspend fun getSavedGame(difficulty: Difficulty, isDaily: Boolean = false): SavedGame? {
        val map = getSafeSavedGames()
        val key = storageKey(difficulty, isDaily)
        return map[key]?.takeIf { it.isResumable }
    }

    suspend fun hasPausedGame(difficulty: Difficulty): Boolean =
        getSavedGame(difficulty, isDaily = false) != null

    suspend fun saveGame(game: SavedGame) {
        if (!game.isResumable && game.puzzle.isEmpty()) {
            // Still allow save if only board present (legacy) — caller should pass full puzzle
        }
        val key = storageKey(
            difficulty = try {
                Difficulty.valueOf(game.difficulty)
            } catch (_: Exception) {
                return
            },
            isDaily = game.isDaily
        )
        context.dataStore.edit { prefs ->
            val current = try {
                prefs[savedGamesKey]?.let { json.decodeFromString<Map<String, SavedGame>>(it) }
                    ?: emptyMap()
            } catch (_: Exception) {
                emptyMap()
            }
            prefs[savedGamesKey] = json.encodeToString(current + (key to game))
            prefs.remove(currentGameKey)
        }
    }

    /** @deprecated use saveGame — kept for call-site transition */
    suspend fun saveCurrentGame(game: SavedGame) = saveGame(game)

    suspend fun loadCurrentGame(): SavedGame? {
        val map = getSafeSavedGames()
        // Prefer most recently updated by elapsed? Return any — legacy helper
        return map.values.firstOrNull { it.isResumable }
    }

    suspend fun clearSavedGame(difficulty: Difficulty, isDaily: Boolean = false) {
        val key = storageKey(difficulty, isDaily)
        context.dataStore.edit { prefs ->
            val current = try {
                prefs[savedGamesKey]?.let { json.decodeFromString<Map<String, SavedGame>>(it) }
                    ?: emptyMap()
            } catch (_: Exception) {
                emptyMap()
            }
            prefs[savedGamesKey] = json.encodeToString(current - key)
            prefs.remove(currentGameKey)
        }
    }

    suspend fun clearCurrentGame() {
        // Clears nothing specific without difficulty — no-op for multi-slot.
        // Prefer clearSavedGame(difficulty).
        context.dataStore.edit { it.remove(currentGameKey) }
    }

    private fun storageKey(difficulty: Difficulty, isDaily: Boolean): String =
        if (isDaily) "DAILY_${difficulty.name}" else difficulty.name

    // ==================== PROGRESS ====================

    val progressFlow: Flow<Progress> = context.dataStore.data.map {
        getSafeProgress()
    }

    suspend fun getProgress(): Progress = getSafeProgress()

    /** Overwrite local progress (used after cloud merge). */
    suspend fun replaceProgress(progress: Progress) {
        writeProgress(progress, pushCloud = false)
    }

    private suspend fun writeProgress(progress: Progress, pushCloud: Boolean = true) {
        context.dataStore.edit { prefs ->
            prefs[progressKey] = json.encodeToString(progress)
        }
        if (pushCloud) {
            ProgressCloudSync.getInstance(context).pushAsync(progress)
        }
    }

    suspend fun incrementPuzzlesSolved(difficulty: Difficulty) {
        val current = getSafeProgress()
        val updated = current.withPuzzlesSolved(difficulty, current.puzzlesSolved(difficulty) + 1)
        writeProgress(updated)
    }

    suspend fun getOrCreateDisplayName(): String {
        val current = getSafeProgress()
        if (current.displayName.isNotBlank()) return current.displayName
        val generated = "Spieler_${(1000..9999).random()}"
        setDisplayName(generated, markSet = false)
        return generated
    }

    suspend fun setDisplayName(name: String, markSet: Boolean = true) {
        val trimmed = name.trim().take(24).ifBlank { "Spieler" }
        val current = getSafeProgress()
        writeProgress(current.copy(displayName = trimmed, displayNameSet = markSet))
    }

    suspend fun saveBestTime(difficulty: Difficulty, timeMillis: Long) {
        val current = getSafeProgress()
        val key = difficulty.name
        val newBest = if (current.bestTimes[key] == null || timeMillis < current.bestTimes[key]!!) {
            current.bestTimes + (key to timeMillis)
        } else current.bestTimes

        writeProgress(current.copy(bestTimes = newBest))
    }

    suspend fun getBestTime(difficulty: Difficulty): Long? {
        val progress = getProgress()
        return progress.bestTimes[difficulty.name]
    }

    // ==================== ENHANCED STATS ====================

    suspend fun incrementGamesCompleted(difficulty: Difficulty) {
        val current = getSafeProgress()
        val key = difficulty.name
        val newCount = (current.gamesCompleted[key] ?: 0) + 1
        val updated = current.copy(
            gamesCompleted = current.gamesCompleted + (key to newCount)
        )
        writeProgress(updated)
    }

    suspend fun addPlayTime(millis: Long) {
        if (millis <= 0) return
        val current = getSafeProgress()
        writeProgress(current.copy(totalPlayTimeMillis = current.totalPlayTimeMillis + millis))
    }

    suspend fun recordWin(
        difficulty: Difficulty,
        timeMillis: Long,
        isDaily: Boolean = false,
        dailyDate: String = ""
    ) {
        incrementGamesCompleted(difficulty)
        addPlayTime(timeMillis)

        if (isDaily && dailyDate.isNotEmpty()) {
            updateDailyProgress(dailyDate, difficulty, completed = true)
        }
    }

    // Daily challenge helpers — one daily per difficulty per calendar day
    suspend fun updateDailyProgress(
        dateString: String,
        difficulty: Difficulty,
        completed: Boolean
    ) {
        if (!completed) return
        val current = getSafeProgress()
        val today = dateString
        val last = current.lastDailyCompleted
        val alreadyAnyToday = current.dailyCompletedByDifficulty.values.any { it == today }

        // Streak ticks once per calendar day (first daily of the day)
        val newStreak = when {
            alreadyAnyToday || last == today -> current.dailyStreak
            isConsecutiveDay(last, today) -> current.dailyStreak + 1
            else -> 1
        }

        val updated = current.copy(
            lastDailyCompleted = today,
            dailyStreak = maxOf(current.dailyStreak, newStreak),
            dailyCompletedByDifficulty = current.dailyCompletedByDifficulty + (difficulty.name to today)
        )

        writeProgress(updated)
    }

    private fun isConsecutiveDay(last: String, today: String): Boolean {
        if (last.isEmpty()) return false
        return try {
            val lastDate = java.time.LocalDate.parse(last)
            val todayDate = java.time.LocalDate.parse(today)
            lastDate.plusDays(1) == todayDate
        } catch (_: Exception) { false }
    }
}
