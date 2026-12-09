package com.example.agriapp.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.agriapp.core.util.UserSession

@Composable
fun SyncStatusBar(
    syncState: UserSession.SyncStatus,
    modifier: Modifier = Modifier
) {
    val label: String?
    val containerColor: Color
    val contentColor: Color

    when (syncState) {
        UserSession.SyncStatus.SYNCING -> {
            label = "Syncing"
            containerColor = MaterialTheme.colorScheme.primaryContainer
            contentColor = MaterialTheme.colorScheme.primary
        }
        UserSession.SyncStatus.SUCCESS -> {
            label = "Synced"
            containerColor = MaterialTheme.colorScheme.primaryContainer
            contentColor = MaterialTheme.colorScheme.primary
        }
        UserSession.SyncStatus.OFFLINE -> {
            label = "Offline"
            containerColor = MaterialTheme.colorScheme.errorContainer
            contentColor = MaterialTheme.colorScheme.error
        }
        UserSession.SyncStatus.ERROR -> {
            label = "Sync retry"
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
        }
        UserSession.SyncStatus.IDLE -> {
            label = null
            containerColor = Color.Transparent
            contentColor = Color.Transparent
        }
    }

    AnimatedVisibility(visible = label != null, enter = fadeIn()) {
        if (label != null) {
            Surface(
                modifier = modifier,
                shape = RoundedCornerShape(50),
                color = containerColor
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (syncState) {
                        UserSession.SyncStatus.SYNCING -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.8.dp,
                                color = contentColor
                            )
                        }
                        UserSession.SyncStatus.SUCCESS -> {
                            Icon(
                                imageVector = Icons.Default.CloudDone,
                                contentDescription = "All data synced",
                                tint = contentColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        UserSession.SyncStatus.OFFLINE -> {
                            Icon(
                                imageVector = Icons.Default.CloudOff,
                                contentDescription = "Offline mode",
                                tint = contentColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        else -> Unit
                    }
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = contentColor
                    )
                }
            }
        }
    }
}
