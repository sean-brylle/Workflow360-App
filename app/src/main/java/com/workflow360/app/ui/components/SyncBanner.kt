package com.workflow360.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.workflow360.app.core.DateUtils
import com.workflow360.app.domain.model.SyncStatus
import com.workflow360.app.ui.theme.overdueColor
import com.workflow360.app.ui.theme.successColor
import com.workflow360.app.ui.theme.warningColor

/** Shows whether the phone is online and when data was last synchronised, with a "Sync now" button. */
@Composable
fun SyncBanner(
    status: SyncStatus,
    isOnline: Boolean,
    onSyncNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val syncing = status is SyncStatus.Syncing
    val (icon, tint, text) = when {
        !isOnline -> Triple(Icons.Filled.CloudOff, warningColor(), "Offline. Changes are saved on this device.")
        status is SyncStatus.Syncing -> Triple(Icons.Filled.Sync, MaterialTheme.colorScheme.primary, "Syncing…")
        status is SyncStatus.Success -> Triple(Icons.Filled.CheckCircle, successColor(), "Synced ${DateUtils.formatDateTime(status.at)}")
        status is SyncStatus.Failed -> Triple(Icons.Filled.Warning, overdueColor(), status.message)
        else -> Triple(Icons.Filled.Sync, MaterialTheme.colorScheme.onSurfaceVariant, "Ready to sync")
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(Modifier.padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(text, style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onSyncNow, enabled = isOnline && !syncing) { Text("Sync now") }
        }
    }
}
