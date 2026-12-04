package com.luminasudoku.app.data

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.games.PlayGames
import com.google.android.gms.games.PlayGamesSdk
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PlayGamesAuthProvider
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.resume

enum class AuthProviderKind {
    ANONYMOUS,
    GOOGLE,
    PLAY_GAMES,
    DEVICE,
    NONE
}

data class AuthState(
    val uid: String?,
    val displayName: String?,
    val email: String?,
    val provider: AuthProviderKind,
    val isSignedIn: Boolean
)

/**
 * Firebase Authentication: Anonymous, Google, Play Games.
 * Providers must be enabled in Firebase Console (see play/AUTH_PROVIDERS_ANLEITUNG.md).
 */
class AuthRepository private constructor(
    private val context: Context
) {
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

    fun currentUser(): FirebaseUser? = auth()?.currentUser

    fun currentState(): AuthState {
        val user = currentUser()
        if (user == null) {
            return AuthState(null, null, null, AuthProviderKind.NONE, false)
        }
        val provider = when {
            user.isAnonymous -> AuthProviderKind.ANONYMOUS
            user.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID } -> AuthProviderKind.GOOGLE
            user.providerData.any { it.providerId == PlayGamesAuthProvider.PROVIDER_ID } -> AuthProviderKind.PLAY_GAMES
            else -> AuthProviderKind.ANONYMOUS
        }
        return AuthState(
            uid = user.uid,
            displayName = user.displayName,
            email = user.email,
            provider = provider,
            isSignedIn = true
        )
    }

    /**
     * Web client ID for Google / Play Games server auth.
     */
    fun webClientId(): String {
        try {
            val explicit = context.getString(com.luminasudoku.app.R.string.oauth_web_client_id).trim()
            if (isValidWebClientId(explicit)) return explicit
        } catch (_: Exception) {
        }
        try {
            val resId = context.resources.getIdentifier(
                "default_web_client_id",
                "string",
                context.packageName
            )
            if (resId != 0) {
                val v = context.getString(resId).trim()
                if (isValidWebClientId(v)) return v
            }
        } catch (_: Exception) {
        }
        return FALLBACK_WEB_CLIENT_ID
    }

    private fun isValidWebClientId(v: String): Boolean =
        v.isNotEmpty() &&
            v.contains("apps.googleusercontent.com") &&
            !v.contains("default_web_client") &&
            !v.equals("REPLACE_ME", ignoreCase = true)

    fun isGoogleSignInConfigured(): Boolean = isValidWebClientId(webClientId())

    suspend fun ensureSignedIn(): String? {
        if (!firebaseReady) return null
        val auth = auth() ?: return null
        auth.currentUser?.uid?.let { return it }
        return try {
            auth.signInAnonymously().await().user?.uid
        } catch (_: Exception) {
            null
        }
    }

    suspend fun signInWithGoogle(activity: Activity): Result<FirebaseUser> {
        val auth = auth() ?: return Result.failure(IllegalStateException("Firebase nicht initialisiert"))
        val serverClientId = webClientId()
        if (!isValidWebClientId(serverClientId)) {
            return Result.failure(
                IllegalStateException("Google Login: keine Web-Client-ID (App ${appVersion()}).")
            )
        }

        val errors = mutableListOf<String>()
        var userCancelledAll = true

        // 1) Legacy Google Sign-In first (reliable account picker on most devices)
        try {
            val idToken = getGoogleIdTokenLegacy(activity, serverClientId)
            val user = linkOrSignIn(auth, GoogleAuthProvider.getCredential(idToken, null))
            connectPlayGamesInBackground(activity)
            return Result.success(user)
        } catch (e: ApiException) {
            // 12501 = user cancelled
            if (e.statusCode != 12501) userCancelledAll = false
            errors += "Legacy: ${e.statusCode} ${e.message}"
            Log.w(TAG, "Legacy GoogleSignIn failed", e)
        } catch (e: Exception) {
            if (e.message?.contains("abgebrochen", ignoreCase = true) != true &&
                e.message?.contains("canceled", ignoreCase = true) != true
            ) {
                userCancelledAll = false
            }
            errors += "Legacy: ${e.message}"
            Log.w(TAG, "Legacy GoogleSignIn failed", e)
        }

        // 2) Credential Manager — Sign in with Google
        try {
            val idToken = getGoogleIdTokenViaSignInWithGoogle(activity, serverClientId)
            val user = linkOrSignIn(auth, GoogleAuthProvider.getCredential(idToken, null))
            connectPlayGamesInBackground(activity)
            return Result.success(user)
        } catch (e: GetCredentialCancellationException) {
            errors += "SiwG: cancelled"
            Log.w(TAG, "GetSignInWithGoogle cancelled")
        } catch (e: Exception) {
            userCancelledAll = false
            errors += "SiwG: ${e.message}"
            Log.w(TAG, "GetSignInWithGoogle failed: ${e.message}")
        }

        // 3) Credential Manager — Google ID
        try {
            val idToken = getGoogleIdTokenViaGoogleId(activity, serverClientId)
            val user = linkOrSignIn(auth, GoogleAuthProvider.getCredential(idToken, null))
            connectPlayGamesInBackground(activity)
            return Result.success(user)
        } catch (e: GetCredentialCancellationException) {
            errors += "GId: cancelled"
        } catch (e: Exception) {
            userCancelledAll = false
            errors += "GId: ${e.message}"
            Log.w(TAG, "GetGoogleIdOption failed: ${e.message}")
        }

        if (userCancelledAll) {
            return Result.failure(Exception("Google-Anmeldung abgebrochen."))
        }
        return Result.failure(
            Exception(
                "Google-Login fehlgeschlagen (${errors.joinToString(" | ")}). " +
                    "In Firebase den Play-App-Signatur-SHA-1 eintragen: " +
                    "1F:90:13:01:AD:54:4B:EA:6F:78:AF:AB:71:A4:F0:E9:C3:E3:9F:F5 " +
                    "(App ${appVersion()})"
            )
        )
    }

    /**
     * After Google login: connect Play Games natively for achievements/leaderboards.
     * Best-effort — does not block Google sign-in success.
     */
    private fun connectPlayGamesInBackground(activity: Activity) {
        try {
            PlayGamesSdk.initialize(activity)
            PlayGames.getGamesSignInClient(activity).signIn()
                .addOnCompleteListener { task ->
                    val ok = task.isSuccessful && task.result?.isAuthenticated == true
                    Log.i(TAG, "Play Games after Google: authenticated=$ok")
                }
        } catch (e: Exception) {
            Log.w(TAG, "Play Games background connect failed: ${e.message}")
        }
    }

    private suspend fun getGoogleIdTokenViaSignInWithGoogle(
        activity: Activity,
        serverClientId: String
    ): String {
        val option = GetSignInWithGoogleOption.Builder(serverClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()
        val result = CredentialManager.create(activity).getCredential(activity, request)
        return extractIdToken(result.credential)
            ?: throw IllegalStateException("Kein Google-ID-Token (SignInWithGoogle)")
    }

    private suspend fun getGoogleIdTokenViaGoogleId(
        activity: Activity,
        serverClientId: String
    ): String {
        val option = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(serverClientId)
            .setAutoSelectEnabled(false)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()
        try {
            val result = CredentialManager.create(activity).getCredential(activity, request)
            return extractIdToken(result.credential)
                ?: throw IllegalStateException("Kein Google-ID-Token (GoogleId)")
        } catch (e: NoCredentialException) {
            throw e
        } catch (e: GetCredentialException) {
            throw e
        }
    }

    /**
     * Legacy silent + interactive path using play-services-auth.
     * Interactive uses GoogleSignInClient.getSignInIntent via Activity Result is ideal;
     * we try silent first, then the pending intent path is not available without launcher —
     * so we use GoogleSignIn.getLastSignedInAccount / silentSignIn, then
     * AuthorizationClient is not ideal. Better: use GoogleSignInClient.signInIntent with
     * suspendCancellableCoroutine and activity.startActivityForResult is deprecated.
     *
     * Use GoogleSignIn.getClient + silentSignIn; if fails, surface clear error asking for
     * Credential Manager path. For interactive legacy we use Tasks from intent with
     * Activity.RESULT — implemented via Activity.startActivityForResult in a helper
     * only if we can. Simpler approach: use GoogleSignInClient.signInIntent with
     * kotlinx and ActivityResultRegistry from ComponentActivity.
     *
     * Since we only have Activity, use silentSignIn and if failed throw helpful message.
     * Actually the GetSignInWithGoogleOption should work — legacy as last resort with silent.
     */
    private suspend fun getGoogleIdTokenLegacy(
        activity: Activity,
        serverClientId: String
    ): String {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(serverClientId)
            .requestEmail()
            .requestProfile()
            .build()
        val client = GoogleSignIn.getClient(activity, gso)

        // Try silent
        try {
            val account = client.silentSignIn().await()
            val token = account.idToken
            if (!token.isNullOrBlank()) return token
        } catch (_: Exception) {
            // fall through to interactive intent
        }

        // Interactive: start sign-in intent and wait for result
        return suspendCancellableCoroutine { cont ->
            val intent = client.signInIntent
            // Use a one-shot activity result via Activity. startActivityForResult is
            // deprecated but works for our minSdk. We wrap with a tiny helper activity
            // pattern: GoogleSignIn.getSignedInAccountFromIntent in onActivityResult.
            // Without Activity Result API access from repository, use
            // activity.startActivityForResult is not available from plain Activity without override.
            // ComponentActivity has activityResultRegistry.
            val component = activity as? androidx.activity.ComponentActivity
            if (component == null) {
                cont.resumeWith(
                    Result.failure(
                        IllegalStateException(
                            "Kein Google-Konto gefunden / Credential Manager ohne Ergebnis. " +
                                "Bitte Google-Konto am Gerät anmelden und erneut versuchen."
                        )
                    )
                )
                return@suspendCancellableCoroutine
            }
            val key = "google_sign_in_${System.currentTimeMillis()}"
            val launcher = component.activityResultRegistry.register(
                key,
                androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
            ) { result ->
                try {
                    val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                    val account = task.getResult(ApiException::class.java)
                    val token = account?.idToken
                    if (!token.isNullOrBlank()) {
                        cont.resume(token)
                    } else {
                        cont.resumeWith(
                            Result.failure(IllegalStateException("Google: kein ID-Token (Legacy)"))
                        )
                    }
                } catch (e: Exception) {
                    cont.resumeWith(Result.failure(e))
                }
            }
            cont.invokeOnCancellation {
                try {
                    launcher.unregister()
                } catch (_: Exception) {
                }
            }
            launcher.launch(intent)
        }
    }

    private fun extractIdToken(credential: androidx.credentials.Credential): String? {
        return when {
            credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL -> {
                GoogleIdTokenCredential.createFrom(credential.data).idToken
            }
            else -> null
        }
    }

    suspend fun signInWithPlayGames(activity: Activity): Result<FirebaseUser> {
        val auth = auth() ?: return Result.failure(IllegalStateException("Firebase nicht initialisiert"))
        return try {
            try {
                PlayGamesSdk.initialize(activity)
            } catch (_: Exception) {
            }

            val gamesSignIn = PlayGames.getGamesSignInClient(activity)

            // Prefer already-authenticated session
            var authenticated = try {
                gamesSignIn.isAuthenticated.await().isAuthenticated
            } catch (_: Exception) {
                false
            }

            if (!authenticated) {
                val signInResult = gamesSignIn.signIn().await()
                authenticated = signInResult.isAuthenticated
            }

            if (!authenticated) {
                return Result.failure(
                    IllegalStateException(
                        "Play Games: nicht angemeldet. " +
                            "1) Play Games Services in der Console VERÖFFENTLICHEN " +
                            "2) Dich als Tester eintragen " +
                            "3) Google-Konto am Gerät = Tester-E-Mail " +
                            "4) App aus Play-Test-Track (nicht Side-Load). " +
                            "(App ${appVersion()})"
                    )
                )
            }

            // Play Games native sign-in OK. Exchange server auth code → Firebase.
            // invalid_grant almost always = Firebase Play Games provider missing/wrong
            // Web Client ID + Client Secret.
            val clientIds = listOf(
                webClientId(),
                FALLBACK_WEB_CLIENT_ID,
                ALT_WEB_CLIENT_ID
            ).filter { isValidWebClientId(it) }.distinct()

            var lastError: Exception? = null
            for (serverClientId in clientIds) {
                try {
                    val serverAuthCode =
                        gamesSignIn.requestServerSideAccess(serverClientId, /* forceRefreshToken */ false)
                            .await()
                    if (serverAuthCode.isNullOrBlank()) {
                        lastError = IllegalStateException("kein Server-Auth-Code für $serverClientId")
                        continue
                    }
                    val credential = PlayGamesAuthProvider.getCredential(serverAuthCode)
                    val user = linkOrSignIn(auth, credential)
                    return Result.success(user)
                } catch (e: Exception) {
                    lastError = e
                    Log.w(TAG, "Play Games Firebase exchange failed for $serverClientId: ${e.message}")
                }
            }

            // Native Play Games is already authenticated (achievements/leaderboards work).
            // Firebase Play Games token often fails with invalid_grant if Client Secret is wrong.
            // If Google is already signed in → keep that Firebase user (same as before).
            val existing = auth.currentUser
            if (existing != null && !existing.isAnonymous) {
                Log.i(TAG, "Play Games native OK; Firebase PG link failed — using existing account")
                return Result.success(existing)
            }

            // Play Games first (no Google yet): use Google Sign-In for Firebase identity.
            // Play Games accounts are Google accounts; this matches the working "Google then PG" path.
            Log.i(TAG, "Play Games native OK; falling back to Google for Firebase session")
            val googleFallback = signInWithGoogle(activity)
            if (googleFallback.isSuccess) {
                return googleFallback
            }

            val googleErr = googleFallback.exceptionOrNull()?.message.orEmpty()
            Result.failure(
                Exception(
                    "Play Games ist am Gerät aktiv, aber die Firebase-Anmeldung braucht noch Google. " +
                        "Bitte einmal „Google“ tippen (danach funktioniert auch Play Games). " +
                        "Optional: In Firebase unter Play Games den Clientschlüssel prüfen. " +
                        "($googleErr) (App ${appVersion()})"
                )
            )
        } catch (e: Exception) {
            Result.failure(
                Exception(
                    "Play Games fehlgeschlagen: ${e.message}. (App ${appVersion()})",
                    e
                )
            )
        }
    }

    fun signOut() {
        auth()?.signOut()
        try {
            // Clear Credential Manager session (best effort)
            // GoogleSignIn.signOut requires activity; skip if none
        } catch (_: Exception) {
        }
    }

    /**
     * Prefer linking the new provider to the current Firebase user so Google + Play Games
     * share one UID (one highscore row). Falls back to sign-in and migrates scores if needed.
     */
    private suspend fun linkOrSignIn(
        auth: FirebaseAuth,
        credential: com.google.firebase.auth.AuthCredential
    ): FirebaseUser {
        val previousUid = auth.currentUser?.uid
        val current = auth.currentUser

        if (current != null) {
            try {
                val linked = current.linkWithCredential(credential).await().user
                if (linked != null) {
                    Log.i(TAG, "Linked provider to existing uid=${linked.uid}")
                    return linked
                }
            } catch (e: FirebaseAuthUserCollisionException) {
                // Credential already belongs to another account → sign into that one
                Log.w(TAG, "Credential already in use on another account, switching + merge scores")
            } catch (e: Exception) {
                val msg = e.message.orEmpty()
                when {
                    msg.contains("already linked", ignoreCase = true) ||
                        msg.contains("provider-already-linked", ignoreCase = true) -> {
                        Log.i(TAG, "Provider already linked to uid=${current.uid}")
                        return current
                    }
                    msg.contains("credential-already-in-use", ignoreCase = true) ||
                        msg.contains("already associated", ignoreCase = true) -> {
                        Log.w(TAG, "Credential in use elsewhere, will sign in and merge")
                    }
                    else -> {
                        Log.w(TAG, "linkWithCredential failed: ${e.message}")
                    }
                }
            }
        }

        val signedIn = auth.signInWithCredential(credential).await().user
            ?: throw IllegalStateException("Firebase Sign-In lieferte keinen User")

        // Merge leaderboard docs if we switched accounts (e.g. Google → Play Games UID)
        if (previousUid != null && previousUid != signedIn.uid) {
            try {
                LeaderboardRepository.getInstance(context)
                    .migrateScores(fromUid = previousUid, toUid = signedIn.uid)
            } catch (e: Exception) {
                Log.w(TAG, "Score migration failed: ${e.message}")
            }
        }
        return signedIn
    }

    private fun appVersion(): String {
        return try {
            val p = context.packageManager.getPackageInfo(context.packageName, 0)
            @Suppress("DEPRECATION")
            val code = p.versionCode
            "${p.versionName} ($code)"
        } catch (_: Exception) {
            "?"
        }
    }

    companion object {
        private const val TAG = "AuthRepository"
        private const val FALLBACK_WEB_CLIENT_ID =
            "938352188782-me7au26qtu1joi69q28c29g8ieb10khh.apps.googleusercontent.com"
        private const val ALT_WEB_CLIENT_ID =
            "938352188782-j7tjs8b2nkt244j7nh7rhgbnsdf1qn57.apps.googleusercontent.com"

        @Volatile
        private var instance: AuthRepository? = null

        fun getInstance(context: Context): AuthRepository {
            return instance ?: synchronized(this) {
                instance ?: AuthRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
