package com.luminasudoku.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luminasudoku.app.ui.theme.Primary
import com.luminasudoku.app.ui.theme.SurfaceContainerHigh

@Composable
fun GameToolbar(
    isNotesMode: Boolean,
    canUndo: Boolean,
    onToggleNotes: () -> Unit,
    onUndo: () -> Unit,
    onErase: () -> Unit,
    onHint: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ToolbarButton(
            icon = Icons.Default.Edit,
            label = if (isNotesMode) "Notizen AN" else "Notizen",
            isActive = isNotesMode,
            onClick = onToggleNotes
        )
        ToolbarButton(
            icon = Icons.Filled.Refresh,
            label = "Undo",
            enabled = canUndo,
            onClick = onUndo
        )
        ToolbarButton(
            icon = Icons.Filled.Clear,
            label = "Löschen",
            onClick = onErase
        )
        ToolbarButton(
            icon = Icons.Filled.Star,
            label = "Tipp",
            tint = Primary,
            onClick = onHint
        )
    }
}

@Composable
private fun ToolbarButton(
    icon: ImageVector,
    label: String,
    isActive: Boolean = false,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    val bg = when {
        isActive -> Primary.copy(alpha = 0.2f)
        else -> SurfaceContainerHigh.copy(alpha = 0.85f)
    }
    val iconTint = when {
        isActive -> Primary
        enabled -> tint
        else -> tint.copy(alpha = 0.35f)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(78.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
            color = if (isActive) Primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
