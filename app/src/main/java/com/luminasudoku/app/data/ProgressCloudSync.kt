package com.luminasudoku.app.data

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Syncs [Progress] (stats, streak, best times, display name) to Firestore
 * under users/{uid}/data/progress so data survives reinstall after login.
 *
 * Only for non-anonymous accounts (Google / Play Games).
 * Merge strategy: max for counts/playtime/streak, min for best times.
 */
class ProgressCloudSync private constructor(
    private val context: Context
) {
    private val gameRepo = GameRepository(context.applicationContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val firebaseReady: Boolean by lazy {
        try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (_: Exception) {
            false
        }
    }

    private fun auth(): FirebaseAuth? =
        if (firebaseReady) FirebaseAuth.getInstance() else null

    private fun db(): FirebaseFirestore? =
        if (firebaseReady) FirebaseFirestore.getInstance() else null

    /** True if we have a durable account (not guest). */
    fun canSync(): Boolean {
        val user = auth()?.currentUser ?: return false
        return !user.isAnonymous
    }

    private fun progressDoc(uid: String) =
        db()?.collection("users")?.document(uid)
            ?.collection("data")?.document("progress")

    /** Fire-and-forget upload of current/local progress. */
    fun pushAsync(progress: Progress? = null) {
        if (!canSync()) return
        scope.launch {
            try {
                pushNow(progress ?: gameRepo.getProgress())
            } catch (e: Exception) {
                Log.w(TAG, "push failed: ${e.message}")
            }
        }
    }

    suspend fun pushNow(progress: Progress) {
        val uid = auth()?.currentUser?.uid ?: return
        if (auth()?.currentUser?.isAnonymous == true) return
        val doc = progressDoc(uid) ?: return

        val payload = mapOf(
            "puzzlesSolvedEasy" to progress.puzzlesSolvedEasy,
            "puzzlesSolvedMedium" to progress.puzzlesSolvedMedium,
            "puzzlesSolvedHard" to progress.puzzlesSolvedHard,
            "puzzlesSolvedExpert" to progress.puzzlesSolvedExpert,
            "puzzlesSolvedExtreme" to progress.puzzlesSolvedExtreme,
            "puzzlesSolvedImpossible" to progress.puzzlesSolvedImpossible,
            "bestTimes" to progress.bestTimes,
            "gamesCompleted" to progress.gamesCompleted,
            "totalPlayTimeMillis" to progress.totalPlayTimeMillis,
            "dailyStreak" to progress.dailyStreak,
            "lastDailyCompleted" to progress.lastDailyCompleted,
            "dailyCompletedByDifficulty" to progress.dailyCompletedByDifficulty,
            "displayName" to progress.displayName,
            "displayNameSet" to progress.displayNameSet,
            "updatedAt" to System.currentTimeMillis()
        )
        doc.set(payload, SetOptions.merge()).await()
        Log.d(TAG, "pushed progress for $uid")
    }

    /**
     * Download cloud progress, merge with local, save locally, re-upload merged.
     * Call after login and on app start when signed in.
     */
    suspend fun pullAndMerge(): Progress? {
        if (!canSync()) return null
        val uid = auth()?.currentUser?.uid ?: return null
        val doc = progressDoc(uid) ?: return null

        return try {
            val snap = doc.get().await()
            val local = gameRepo.getProgress()
            if (!snap.exists()) {
                pushNow(local)
                return local
            }

            val cloud = progressFromMap(snap.data ?: emptyMap())
            val merged = mergeProgress(local, cloud)
            gameRepo.replaceProgress(merged)
            pushNow(merged)
            Log.d(TAG, "merged cloud+local for $uid")
            merged
        } catch (e: Exception) {
            Log.w(TAG, "pullAndMerge failed: ${e.message}")
            null
        }
    }

    fun pullAndMergeAsync(onDone: ((Progress?) -> Unit)? = null) {
        if (!canSync()) {
            onDone?.invoke(null)
            return
        }
        scope.launch {
            val result = try {
                pullAndMerge()
            } catch (_: Exception) {
                null
            }
            onDone?.invoke(result)
        }
    }

    companion object {
        private const val TAG = "ProgressCloudSync"

        @Volatile
        private var instance: ProgressCloudSync? = null

        fun getInstance(context: Context): ProgressCloudSync {
            return instance ?: synchronized(this) {
                instance ?: ProgressCloudSync(context.applicationContext).also { instance = it }
            }
        }

        internal fun progressFromMap(data: Map<String, Any?>): Progress {
            @Suppress("UNCHECKED_CAST")
            fun intMap(key: String): Map<String, Int> {
                val raw = data[key] as? Map<*, *> ?: return emptyMap()
                return raw.entries.mapNotNull { (k, v) ->
                    val ks = k?.toString() ?: return@mapNotNull null
                    val iv = when (v) {
                        is Number -> v.toInt()
                        else -> return@mapNotNull null
                    }
                    ks to iv
                }.toMap()
            }

            @Suppress("UNCHECKED_CAST")
            fun longMap(key: String): Map<String, Long> {
                val raw = data[key] as? Map<*, *> ?: return emptyMap()
                return raw.entries.mapNotNull { (k, v) ->
                    val ks = k?.toString() ?: return@mapNotNull null
                    val lv = when (v) {
                        is Number -> v.toLong()
                        else -> return@mapNotNull null
                    }
                    ks to lv
                }.toMap()
            }

            fun num(key: String, default: Long = 0L): Long =
                (data[key] as? Number)?.toLong() ?: default

            fun numInt(key: String, default: Int = 0): Int =
                (data[key] as? Number)?.toInt() ?: default

            return Progress(
                puzzlesSolvedEasy = numInt("puzzlesSolvedEasy"),
                puzzlesSolvedMedium = numInt("puzzlesSolvedMedium"),
                puzzlesSolvedHard = numInt("puzzlesSolvedHard"),
                puzzlesSolvedExpert = numInt("puzzlesSolvedExpert"),
                puzzlesSolvedExtreme = numInt("puzzlesSolvedExtreme"),
                puzzlesSolvedImpossible = numInt("puzzlesSolvedImpossible"),
                bestTimes = longMap("bestTimes"),
                gamesCompleted = intMap("gamesCompleted"),
                totalPlayTimeMillis = num("totalPlayTimeMillis"),
                dailyStreak = numInt("dailyStreak"),
                lastDailyCompleted = data["lastDailyCompleted"] as? String ?: "",
                dailyCompletedByDifficulty = run {
                    val raw = data["dailyCompletedByDifficulty"] as? Map<*, *> ?: return@run emptyMap()
                    raw.entries.mapNotNull { (k, v) ->
                        val ks = k?.toString() ?: return@mapNotNull null
                        val vs = v?.toString() ?: return@mapNotNull null
                        ks to vs
                    }.toMap()
                },
                displayName = data["displayName"] as? String ?: "",
                displayNameSet = data["displayNameSet"] as? Boolean ?: false
            )
        }

        /** Prefer higher stats / better (lower) times. */
        fun mergeProgress(a: Progress, b: Progress): Progress {
            fun mergeIntMaps(x: Map<String, Int>, y: Map<String, Int>): Map<String, Int> {
                return (x.keys + y.keys).associateWith { k ->
                    maxOf(x[k] ?: 0, y[k] ?: 0)
                }
            }

            fun mergeBestTimes(x: Map<String, Long>, y: Map<String, Long>): Map<String, Long> {
                return (x.keys + y.keys).associateWith { k ->
                    listOfNotNull(x[k], y[k]).minOrNull()!!
                }
            }

            fun mergeDailyDates(x: Map<String, String>, y: Map<String, String>): Map<String, String> {
                return (x.keys + y.keys).associateWith { k ->
                    val dx = x[k]
                    val dy = y[k]
                    when {
                        dx == null -> dy!!
                        dy == null -> dx
                        else -> try {
                            val aDate = java.time.LocalDate.parse(dx)
                            val bDate = java.time.LocalDate.parse(dy)
                            if (aDate >= bDate) dx else dy
                        } catch (_: Exception) {
                            dx
                        }
                    }
                }
            }

            val (streak, lastDaily) = mergeStreak(
                a.dailyStreak, a.lastDailyCompleted,
                b.dailyStreak, b.lastDailyCompleted
            )

            val name = when {
                a.displayNameSet && a.displayName.isNotBlank() -> a.displayName
                b.displayNameSet && b.displayName.isNotBlank() -> b.displayName
                a.displayName.isNotBlank() -> a.displayName
                else -> b.displayName
            }
            val nameSet = a.displayNameSet || b.displayNameSet

            return Progress(
                puzzlesSolvedEasy = maxOf(a.puzzlesSolvedEasy, b.puzzlesSolvedEasy),
                puzzlesSolvedMedium = maxOf(a.puzzlesSolvedMedium, b.puzzlesSolvedMedium),
                puzzlesSolvedHard = maxOf(a.puzzlesSolvedHard, b.puzzlesSolvedHard),
                puzzlesSolvedExpert = maxOf(a.puzzlesSolvedExpert, b.puzzlesSolvedExpert),
                puzzlesSolvedExtreme = maxOf(a.puzzlesSolvedExtreme, b.puzzlesSolvedExtreme),
                puzzlesSolvedImpossible = maxOf(a.puzzlesSolvedImpossible, b.puzzlesSolvedImpossible),
                bestTimes = mergeBestTimes(a.bestTimes, b.bestTimes),
                gamesCompleted = mergeIntMaps(a.gamesCompleted, b.gamesCompleted),
                totalPlayTimeMillis = maxOf(a.totalPlayTimeMillis, b.totalPlayTimeMillis),
                dailyStreak = streak,
                lastDailyCompleted = lastDaily,
                dailyCompletedByDifficulty = mergeDailyDates(
                    a.dailyCompletedByDifficulty,
                    b.dailyCompletedByDifficulty
                ),
                displayName = name,
                displayNameSet = nameSet
            )
        }

        private fun mergeStreak(
            streakA: Int, lastA: String,
            streakB: Int, lastB: String
        ): Pair<Int, String> {
            if (lastA.isEmpty() && lastB.isEmpty()) return 0 to ""
            if (lastA.isEmpty()) return streakB to lastB
            if (lastB.isEmpty()) return streakA to lastA
            return try {
                val da = java.time.LocalDate.parse(lastA)
                val db = java.time.LocalDate.parse(lastB)
                when {
                    da > db -> streakA to lastA
                    db > da -> streakB to lastB
                    else -> maxOf(streakA, streakB) to lastA
                }
            } catch (_: Exception) {
                if (streakA >= streakB) streakA to lastA else streakB to lastB
            }
        }
    }
}
