package com.luminasudoku.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.luminasudoku.app.ui.theme.Primary
import com.luminasudoku.app.ui.theme.Secondary
import com.luminasudoku.app.ui.theme.SurfaceContainerHigh

private data class OnboardingPage(
    val emoji: String,
    val title: String,
    val body: String
)

private val pages = listOf(
    OnboardingPage(
        emoji = "🧩",
        title = "Willkommen bei Lumina Sudoku",
        body = "Spiele 4×4 bis 25×25. Wähle eine Schwierigkeit und starte – unendlich viele Puzzles."
    ),
    OnboardingPage(
        emoji = "📅",
        title = "Tägliche Challenges",
        body = "Oben auf der Startseite findest du die Daily-Challenges. Alle Spieler erhalten am selben Tag dieselben Rätsel."
    ),
    OnboardingPage(
        emoji = "✏️",
        title = "Notizen & Tipps",
        body = "Im Spiel: Zelle antippen, „Notizen AN“ für Kandidaten, „Tipp“ für Hilfe, „Undo“ zum Zurücknehmen."
    ),
    OnboardingPage(
        emoji = "⏸️",
        title = "Pause & Highscores",
        body = "Verlässt du ein Spiel, wird es pausiert. Weiterspielen oder neu starten auf der Kachel. Highscores online nach Google-Login."
    )
)

@Composable
fun OnboardingDialog(
    onFinished: () -> Unit
) {
    var page by remember { mutableIntStateOf(0) }
    val current = pages[page]
    val isLast = page == pages.lastIndex

    Dialog(
        onDismissRequest = { /* force walkthrough finish via buttons */ },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = SurfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(horizontal = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(current.emoji, fontSize = 48.sp)
                Spacer(Modifier.height(16.dp))
                Text(
                    text = current.title,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = current.body,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )
                Spacer(Modifier.height(22.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    pages.indices.forEach { i ->
                        Box(
                            modifier = Modifier
                                .size(if (i == page) 10.dp else 8.dp)
                                .background(
                                    if (i == page) Primary else Color.White.copy(alpha = 0.25f),
                                    CircleShape
                                )
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!isLast) {
                        TextButton(
                            onClick = onFinished,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Überspringen", color = Color.White.copy(alpha = 0.7f))
                        }
                        Button(
                            onClick = { page++ },
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = Primary)
                        ) {
                            Text("Weiter")
                        }
                    } else {
                        Button(
                            onClick = onFinished,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = Secondary)
                        ) {
                            Text("Los geht’s", fontWeight = FontWeight.SemiBold, color = Color.Black)
                        }
                    }
                }
            }
        }
    }
}
