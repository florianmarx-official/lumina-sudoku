package com.luminasudoku.app.data

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.games.PlayGames
import com.google.android.gms.games.playergameevent.PlayerGameEvent
import com.luminasudoku.app.Difficulty
import com.luminasudoku.app.R

/**
 * Submits scores / unlocks achievements via Google Play Games Services.
 * Safe no-op when IDs are still REPLACE_ME or the player is not signed in to PGS.
 */
class PlayGamesRepository private constructor(
    private val appContext: Context
) {
    private fun id(resId: Int): String? {
        return try {
            val value = appContext.getString(resId).trim()
            if (value.isEmpty() || value == "REPLACE_ME" || value.startsWith("YOUR_")) null
            else value
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Call after a successful puzzle solve. Best-effort; never throws to UI.
     */
    fun onPuzzleSolved(
        activity: Activity?,
        difficulty: Difficulty,
        elapsedMillis: Long,
        isDaily: Boolean,
        hintsUsed: Int,
        mistakes: Int,
        lifetimeSolved: Long
    ) {
        if (activity == null || activity.isFinishing) return
        try {
            val signIn = PlayGames.getGamesSignInClient(activity)
            signIn.isAuthenticated.addOnCompleteListener { authTask ->
                val authenticated = authTask.isSuccessful && authTask.result?.isAuthenticated == true
                if (!authenticated) {
                    // Silent try to sign in (v2 may auto-sign in for Play Games users)
                    signIn.signIn().addOnCompleteListener { signTask ->
                        if (signTask.isSuccessful && signTask.result?.isAuthenticated == true) {
                            submitAll(activity, difficulty, elapsedMillis, isDaily, hintsUsed, mistakes, lifetimeSolved)
                        } else {
                            Log.d(TAG, "Play Games not authenticated — skip achievements/leaderboards")
                        }
                    }
                    return@addOnCompleteListener
                }
                submitAll(activity, difficulty, elapsedMillis, isDaily, hintsUsed, mistakes, lifetimeSolved)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Play Games onPuzzleSolved failed", e)
        }
    }

    private fun submitAll(
        activity: Activity,
        difficulty: Difficulty,
        elapsedMillis: Long,
        isDaily: Boolean,
        hintsUsed: Int,
        mistakes: Int,
        lifetimeSolved: Long
    ) {
        recordGameStats(activity, difficulty, elapsedMillis, isDaily, hintsUsed, mistakes, lifetimeSolved)
        try {
            val achievements = PlayGames.getAchievementsClient(activity)
            val leaderboards = PlayGames.getLeaderboardsClient(activity)
            val events = PlayGames.getEventsClient(activity)

            // Leaderboards: score = milliseconds (SMALLER_IS_BETTER + TIME_DURATION)
            val lbRes = when {
                isDaily -> R.string.lb_daily
                difficulty == Difficulty.EASY -> R.string.lb_easy
                difficulty == Difficulty.MEDIUM -> R.string.lb_medium
                // HARD + tougher 9×9 modes share the hard leaderboard
                difficulty == Difficulty.HARD ||
                    difficulty == Difficulty.EXPERT ||
                    difficulty == Difficulty.EXTREME ||
                    difficulty == Difficulty.IMPOSSIBLE -> R.string.lb_hard
                else -> null
            }
            lbRes?.let { res ->
                id(res)?.let { boardId ->
                    leaderboards.submitScore(boardId, elapsedMillis)
                }
            }

            // Standard achievements
            id(R.string.ach_first_win)?.let { achievements.unlock(it) }
            when (difficulty) {
                Difficulty.EASY -> id(R.string.ach_easy)?.let { achievements.unlock(it) }
                Difficulty.MEDIUM -> id(R.string.ach_medium)?.let { achievements.unlock(it) }
                Difficulty.HARD,
                Difficulty.EXPERT,
                Difficulty.EXTREME,
                Difficulty.IMPOSSIBLE -> id(R.string.ach_hard)?.let { achievements.unlock(it) }
            }
            if (isDaily) id(R.string.ach_daily)?.let { achievements.unlock(it) }
            if (elapsedMillis < 120_000L) id(R.string.ach_fast)?.let { achievements.unlock(it) }
            if (hintsUsed == 0) id(R.string.ach_no_hint)?.let { achievements.unlock(it) }
            if (mistakes == 0) id(R.string.ach_perfect)?.let { achievements.unlock(it) }

            // Incremental
            id(R.string.ach_10)?.let { achievements.increment(it, 1) }
            id(R.string.ach_50)?.let { achievements.increment(it, 1) }

            // Events (optional)
            id(R.string.evt_puzzles_solved)?.let { events.increment(it, 1) }
            if (isDaily) id(R.string.evt_daily_completed)?.let { events.increment(it, 1) }
        } catch (e: Exception) {
            Log.w(TAG, "Play Games submitAll failed", e)
        }
    }

    /**
     * Level Up Game Stats. Schema matches play/game-stats/PlayerGameEvent.csv.
     * Competitive stats use only INT64 properties.
     */
    private fun recordGameStats(
        activity: Activity,
        difficulty: Difficulty,
        elapsedMillis: Long,
        isDaily: Boolean,
        hintsUsed: Int,
        mistakes: Int,
        lifetimeSolved: Long
    ) {
        try {
            val rank = when (difficulty) {
                Difficulty.EASY -> 1L
                Difficulty.MEDIUM -> 2L
                Difficulty.HARD -> 3L
                Difficulty.EXPERT -> 4L
                Difficulty.EXTREME -> 5L
                Difficulty.IMPOSSIBLE -> 6L
            }
            val finished = PlayerGameEvent.Builder("puzzleFinished")
                .addProperty("durationSeconds", (elapsedMillis / 1000L).coerceAtLeast(0L))
                .addProperty("difficultyRank", rank)
                .addProperty("hintsUsed", hintsUsed.toLong().coerceAtLeast(0L))
                .addProperty("mistakes", mistakes.toLong().coerceAtLeast(0L))
                .addProperty("gridSize", difficulty.boardSize.toLong())
                .addProperty("isDaily", isDaily)
                .build()
            // progressUpdate/currentProgress gehört im gemeinsamen Play-Games-Projekt
            // zu den PingPong-Gesamtpunkten. Sudoku schreibt das Ereignis nicht.
            val stats = PlayGames.getGameStatsClient(activity)
            stats.recordEvents(listOf(finished))
            stats.requestEventsUpload()
            Log.i(TAG, "gameStats solved rank=$rank daily=$isDaily lifetime=$lifetimeSolved")
        } catch (e: Exception) {
            Log.w(TAG, "recordGameStats failed", e)
        }
    }

    companion object {
        private const val TAG = "PlayGamesRepository"

        @Volatile
        private var instance: PlayGamesRepository? = null

        fun getInstance(context: Context): PlayGamesRepository {
            return instance ?: synchronized(this) {
                instance ?: PlayGamesRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
