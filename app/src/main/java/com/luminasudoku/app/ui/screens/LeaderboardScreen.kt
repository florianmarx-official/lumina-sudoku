package com.luminasudoku.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luminasudoku.app.Difficulty
import com.luminasudoku.app.R
import com.luminasudoku.app.data.AuthProviderKind
import com.luminasudoku.app.data.AuthRepository
import com.luminasudoku.app.data.GameRepository
import com.luminasudoku.app.data.LeaderboardEntry
import com.luminasudoku.app.data.LeaderboardRepository
import com.luminasudoku.app.data.ProgressCloudSync
import com.luminasudoku.app.ui.components.GoogleSignInButton
import com.luminasudoku.app.ui.components.LuminaCard
import com.luminasudoku.app.ui.components.LuminaScreen
import com.luminasudoku.app.ui.components.LuminaTopBar
import com.luminasudoku.app.ui.theme.*
import kotlinx.coroutines.launch

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardScreen(
    context: Context,
    onBack: () -> Unit
) {
    val activity = context.findActivity()
    val leaderboardRepo = remember { LeaderboardRepository.getInstance(context) }
    val gameRepo = remember { GameRepository(context) }
    val authRepo = remember { AuthRepository.getInstance(context) }
    val scope = rememberCoroutineScope()

    var selected by remember { mutableStateOf(Difficulty.EASY) }
    var entries by remember { mutableStateOf<List<LeaderboardEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var available by remember { mutableStateOf(true) }
    var myUid by remember { mutableStateOf<String?>(null) }
    var displayName by remember { mutableStateOf("") }
    var authLabel by remember { mutableStateOf("Nicht angemeldet") }
    var showNameDialog by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf("") }
    var localBest by remember { mutableStateOf<Long?>(null) }
    var authBusy by remember { mutableStateOf(false) }
    var authMessage by remember { mutableStateOf<String?>(null) }
    var signedIn by remember { mutableStateOf(authRepo.currentState().isSignedIn) }

    fun refreshAuthUi() {
        val state = authRepo.currentState()
        signedIn = state.isSignedIn && state.provider != AuthProviderKind.ANONYMOUS
        authLabel = when {
            !state.isSignedIn || state.provider == AuthProviderKind.ANONYMOUS -> "Nicht angemeldet"
            state.provider == AuthProviderKind.GOOGLE ->
                state.email ?: state.displayName ?: "Google"
            state.provider == AuthProviderKind.PLAY_GAMES ->
                "Play Games: ${state.displayName ?: "OK"}"
            else -> state.displayName ?: "Angemeldet"
        }
    }

    fun reload(diff: Difficulty) {
        scope.launch {
            loading = true
            available = leaderboardRepo.isAvailable
            displayName = leaderboardRepo.resolveDisplayName()
            localBest = gameRepo.getBestTime(diff)
            myUid = leaderboardRepo.myUid()
            refreshAuthUi()
            entries = if (available) leaderboardRepo.fetchTop(diff) else emptyList()
            loading = false
        }
    }

    LaunchedEffect(selected) { reload(selected) }

    fun runAuth(block: suspend () -> Result<*>) {
        val act = activity
        if (act == null) {
            authMessage = "Keine Activity für Login verfügbar"
            return
        }
        scope.launch {
            authBusy = true
            authMessage = null
            val result = block()
            authBusy = false
            result.onSuccess {
                try {
                    ProgressCloudSync.getInstance(context).pullAndMerge()
                } catch (_: Exception) {
                }
                authMessage = "Mit Google angemeldet · Cloud synchronisiert"
                localBest?.let { leaderboardRepo.submitBestTime(selected, it) }
                reload(selected)
            }.onFailure { e ->
                authMessage = e.message ?: "Anmeldung fehlgeschlagen"
            }
        }
    }

    val appVer = remember {
        try {
            val p = context.packageManager.getPackageInfo(context.packageName, 0)
            @Suppress("DEPRECATION")
            "App ${p.versionName} (${p.versionCode})"
        } catch (_: Exception) {
            "App ?"
        }
    }

    LuminaScreen {
        LuminaTopBar(
            title = "Highscores",
            onBack = onBack,
            trailing = {
                Surface(
                    onClick = {
                        nameInput = displayName
                        showNameDialog = true
                    },
                    shape = RoundedCornerShape(50),
                    color = SurfaceContainerHigh
                ) {
                    Text(
                        "Name",
                        color = Primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        )

        // Auth card
        LuminaCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_highscore),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            authLabel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Secondary
                        )
                        Text(
                            if (displayName.isNotBlank()) displayName else "Spielername wählen",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                if (!signedIn) {
                    GoogleSignInButton(
                        enabled = !authBusy,
                        onClick = {
                            runAuth { authRepo.signInWithGoogle(activity!!) }
                        }
                    )
                } else {
                    OutlinedButton(
                        onClick = {
                            authRepo.signOut()
                            authMessage = "Abgemeldet"
                            reload(selected)
                        },
                        enabled = !authBusy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Abmelden")
                    }
                }

                Text(
                    appVer,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.padding(top = 8.dp)
                )

                authMessage?.let { msg ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = msg,
                        fontSize = 12.sp,
                        color = if (
                            msg.contains("angemeldet", ignoreCase = true) ||
                            msg.contains("synchronisiert", ignoreCase = true)
                        ) Success else Warning
                    )
                }

                if (authBusy) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        color = Primary
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Difficulty filters (scrollable — 6 modes)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Difficulty.entries.forEach { diff ->
                FilterChip(
                    selected = selected == diff,
                    onClick = { selected = diff },
                    label = {
                        Text(
                            "${diff.displayName} · ${diff.gridLabel}",
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Primary,
                        selectedLabelColor = Color.White,
                        containerColor = SurfaceVariant,
                        labelColor = Color.White.copy(alpha = 0.85f)
                    )
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        localBest?.let { best ->
            LuminaCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Deine Bestzeit", color = Color.White, modifier = Modifier.weight(1f))
                    Text(
                        formatMs(best),
                        color = Secondary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        when {
            loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Primary)
                }
            }
            !available -> OfflineCard()
            entries.isEmpty() -> EmptyBoardCard()
            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(entries, key = { it.uid }) { entry ->
                        RankRow(entry = entry, isMe = entry.uid == myUid)
                    }
                    item { Spacer(Modifier.height(8.dp)) }
                }
            }
        }
    }

    if (showNameDialog) {
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = SurfaceContainerHigh,
            title = { Text("Spielername", color = Color.White) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it.take(24) },
                    singleLine = true,
                    label = { Text("Name") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        // Updates local name + all existing highscore docs for this player
                        // (no new score rows, no Google-name overwrite)
                        displayName = leaderboardRepo.updateDisplayName(nameInput)
                        myUid = leaderboardRepo.myUid()
                        entries = if (available) leaderboardRepo.fetchTop(selected) else emptyList()
                        showNameDialog = false
                    }
                }) { Text("Speichern") }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) { Text("Abbrechen") }
            }
        )
    }
}

@Composable
private fun RankRow(entry: LeaderboardEntry, isMe: Boolean) {
    val rankColor = when (entry.rank) {
        1 -> Warning
        2 -> Color(0xFFCBD5E1)
        3 -> Color(0xFFCD7F32)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    LuminaCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .background(if (isMe) Primary.copy(alpha = 0.18f) else Color.Transparent)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(rankColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "#${entry.rank}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = rankColor
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = entry.displayName + if (isMe) " (du)" else "",
                color = Color.White,
                fontWeight = if (isMe) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = formatMs(entry.bestTimeMs),
                color = Secondary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun OfflineCard() {
    LuminaCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_empty_leaderboard),
                contentDescription = null,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "Online-Highscores nicht verfügbar",
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Netzwerk prüfen. Lokale Bestzeiten bleiben erhalten.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun EmptyBoardCard() {
    LuminaCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_empty_leaderboard),
                contentDescription = null,
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(18.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "Noch keine Einträge",
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Melde dich mit Google an und löse ein Puzzle mit Bestzeit.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = ms / 1000
    return "%02d:%02d".format(totalSec / 60, totalSec % 60)
}
