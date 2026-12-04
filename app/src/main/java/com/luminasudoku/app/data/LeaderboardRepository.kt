package com.luminasudoku.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.luminasudoku.app.Difficulty
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import java.util.UUID

private val Context.leaderboardStore by preferencesDataStore(name = "lumina_leaderboard")

data class LeaderboardEntry(
    val uid: String,
    val displayName: String,
    val bestTimeMs: Long,
    val rank: Int = 0
)

/**
 * Cross-install highscores via Firestore.
 * Uses Firebase Anonymous Auth when available; otherwise a stable device player id.
 */
class LeaderboardRepository private constructor(
    private val context: Context
) {
    private val gameRepo = GameRepository(context.applicationContext)
    private val playerIdKey = stringPreferencesKey("player_id")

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

    val isAvailable: Boolean get() = firebaseReady

    private fun auth(): FirebaseAuth? =
        if (firebaseReady) FirebaseAuth.getInstance() else null

    private fun db(): FirebaseFirestore? =
        if (firebaseReady) FirebaseFirestore.getInstance() else null

    private suspend fun devicePlayerId(): String {
        val prefs = context.leaderboardStore.data.first()
        prefs[playerIdKey]?.let { return it }
        val id = UUID.randomUUID().toString().replace("-", "")
        context.leaderboardStore.edit { it[playerIdKey] = id }
        return id
    }

    /**
     * Returns auth uid if signed in (Google/Play Games/Anonymous), otherwise device id.
     */
    suspend fun ensurePlayerId(): String? {
        if (!firebaseReady) return null
        val authRepo = AuthRepository.getInstance(context)
        authRepo.ensureSignedIn()?.let { return it }
        val auth = auth()
        auth?.currentUser?.uid?.let { return it }
        return devicePlayerId()
    }

    /**
     * Prefer a user-chosen local name (displayNameSet), then Firebase profile, then local default.
     * Never overwrite a custom name with the Google/Play Games profile name.
     */
    suspend fun resolveDisplayName(): String {
        val progress = gameRepo.getProgress()
        if (progress.displayNameSet && progress.displayName.isNotBlank()) {
            return progress.displayName
        }
        val authName = AuthRepository.getInstance(context).currentState().displayName
        if (!authName.isNullOrBlank()) {
            // Seed local name only if user never picked one
            if (progress.displayName.isBlank()) {
                gameRepo.setDisplayName(authName, markSet = false)
            }
            return progress.displayName.ifBlank { authName }
        }
        return gameRepo.getOrCreateDisplayName()
    }

    /**
     * Save a new display name locally and update every existing highscore document
     * for this player (auth uid + legacy device id). Does not create new score rows.
     */
    suspend fun updateDisplayName(name: String): String {
        val trimmed = name.trim().take(24).ifBlank { "Spieler" }
        gameRepo.setDisplayName(trimmed, markSet = true)

        val firestore = db() ?: return trimmed
        val authUid = ensurePlayerId()
        val deviceUid = try {
            devicePlayerId()
        } catch (_: Exception) {
            null
        }

        // Merge any leftover device-id scores into the signed-in account first
        if (authUid != null && deviceUid != null && authUid != deviceUid) {
            migrateScores(fromUid = deviceUid, toUid = authUid)
        }

        val ids = linkedSetOf<String>()
        authUid?.let { ids.add(it) }
        deviceUid?.let { ids.add(it) }

        for (playerId in ids) {
            for (difficulty in Difficulty.entries) {
                try {
                    val doc = firestore
                        .collection("leaderboard")
                        .document(difficulty.name)
                        .collection("scores")
                        .document(playerId)
                    val snap = doc.get().await()
                    if (!snap.exists()) continue
                    doc.set(
                        mapOf(
                            "displayName" to trimmed,
                            "updatedAt" to System.currentTimeMillis()
                        ),
                        SetOptions.merge()
                    ).await()
                } catch (_: Exception) {
                    // best-effort per difficulty
                }
            }
        }
        return trimmed
    }

    suspend fun submitBestTime(difficulty: Difficulty, timeMs: Long): Boolean {
        if (timeMs <= 0) return false
        val playerId = ensurePlayerId() ?: return false
        val firestore = db() ?: return false
        val name = resolveDisplayName()

        // Clean up legacy device-id scores under the same account
        try {
            val deviceUid = devicePlayerId()
            if (deviceUid != playerId) {
                migrateScores(fromUid = deviceUid, toUid = playerId)
            }
        } catch (_: Exception) {
        }

        return try {
            val doc = firestore
                .collection("leaderboard")
                .document(difficulty.name)
                .collection("scores")
                .document(playerId)

            val existing = doc.get().await()
            val previous = existing.getLong("bestTimeMs")
            if (previous != null && previous <= timeMs) {
                // Same score or worse — only refresh the name on THIS document
                doc.set(mapOf("displayName" to name), SetOptions.merge()).await()
                return false
            }

            doc.set(
                mapOf(
                    "displayName" to name,
                    "bestTimeMs" to timeMs,
                    "updatedAt" to System.currentTimeMillis(),
                    "difficulty" to difficulty.name
                ),
                SetOptions.merge()
            ).await()
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun fetchTop(difficulty: Difficulty, limit: Int = 25): List<LeaderboardEntry> {
        val firestore = db() ?: return emptyList()
        return try {
            val myId = ensurePlayerId()
            val deviceUid = try {
                devicePlayerId()
            } catch (_: Exception) {
                null
            }
            // Hide dual leftovers: device id scores belong to the same person
            val myAliases = setOfNotNull(myId, deviceUid)

            val snap = firestore
                .collection("leaderboard")
                .document(difficulty.name)
                .collection("scores")
                .orderBy("bestTimeMs", Query.Direction.ASCENDING)
                .limit((limit * 3).toLong().coerceAtLeast(limit.toLong()))
                .get()
                .await()

            val entries = snap.documents.map { doc ->
                LeaderboardEntry(
                    uid = doc.id,
                    displayName = doc.getString("displayName") ?: "Spieler",
                    bestTimeMs = doc.getLong("bestTimeMs") ?: Long.MAX_VALUE,
                    rank = 0
                )
            }

            // One row per uid; if multiple of "my" aliases appear, keep the best time under myId
            val byUid = LinkedHashMap<String, LeaderboardEntry>()
            for (e in entries) {
                val isMine = e.uid in myAliases
                val key = if (isMine && myId != null) myId else e.uid
                val existing = byUid[key]
                when {
                    existing == null -> byUid[key] = e.copy(uid = key)
                    e.bestTimeMs < existing.bestTimeMs -> {
                        byUid[key] = e.copy(
                            uid = key,
                            // Prefer custom/current name on my primary uid
                            displayName = if (key == myId) {
                                try {
                                    resolveDisplayName()
                                } catch (_: Exception) {
                                    e.displayName
                                }
                            } else e.displayName
                        )
                    }
                    key == myId -> {
                        // Keep better time but refresh my display name
                        byUid[key] = existing.copy(
                            displayName = try {
                                resolveDisplayName()
                            } catch (_: Exception) {
                                existing.displayName
                            }
                        )
                    }
                }
            }

            byUid.values
                .sortedBy { it.bestTimeMs }
                .take(limit)
                .mapIndexed { index, e -> e.copy(rank = index + 1) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Move / merge highscore documents from [fromUid] into [toUid] for all difficulties.
     * Keeps the better (lower) time. Deletes the old docs so the player appears once.
     */
    suspend fun migrateScores(fromUid: String, toUid: String) {
        if (fromUid.isBlank() || toUid.isBlank() || fromUid == toUid) return
        val firestore = db() ?: return
        for (difficulty in Difficulty.entries) {
            try {
                val fromRef = firestore
                    .collection("leaderboard")
                    .document(difficulty.name)
                    .collection("scores")
                    .document(fromUid)
                val toRef = firestore
                    .collection("leaderboard")
                    .document(difficulty.name)
                    .collection("scores")
                    .document(toUid)

                val fromSnap = fromRef.get().await()
                if (!fromSnap.exists()) continue

                val fromTime = fromSnap.getLong("bestTimeMs") ?: continue
                val fromName = fromSnap.getString("displayName")
                val toSnap = toRef.get().await()
                val toTime = toSnap.getLong("bestTimeMs")

                val best = when {
                    toTime == null -> fromTime
                    else -> minOf(fromTime, toTime)
                }
                val name = toSnap.getString("displayName")
                    ?: fromName
                    ?: "Spieler"

                toRef.set(
                    mapOf(
                        "displayName" to name,
                        "bestTimeMs" to best,
                        "updatedAt" to System.currentTimeMillis(),
                        "difficulty" to difficulty.name
                    ),
                    SetOptions.merge()
                ).await()
                fromRef.delete().await()
            } catch (_: Exception) {
                // best-effort per difficulty
            }
        }
    }

    suspend fun myUid(): String? = ensurePlayerId()

    companion object {
        @Volatile
        private var instance: LeaderboardRepository? = null

        fun getInstance(context: Context): LeaderboardRepository {
            return instance ?: synchronized(this) {
                instance ?: LeaderboardRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
