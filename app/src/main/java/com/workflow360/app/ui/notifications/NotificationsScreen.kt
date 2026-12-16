package com.workflow360.app.ui.notifications

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workflow360.app.core.DateUtils
import com.workflow360.app.domain.model.NotificationType
import com.workflow360.app.ui.components.UiStateContent
import com.workflow360.app.ui.theme.overdueColor
import com.workflow360.app.ui.theme.successColor
import com.workflow360.app.ui.theme.warningColor

@Composable
fun NotificationsScreen(viewModel: NotificationsViewModel, onOpenTask: (String) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    UiStateContent(
        state,
        emptyIcon = Icons.Filled.Notifications,
        emptyTitle = "You are all caught up",
        emptyMessage = "Assignments, deadlines and approval decisions will show up here."
    ) { list ->
        Column {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${list.count { !it.isRead }} unread", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = viewModel::markAllRead, enabled = list.any { !it.isRead }) {
                    Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Mark all as read")
                }
            }
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(list, key = { it.id }) { item ->
                    val (icon, tint) = iconFor(item.type)
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable {
                            viewModel.markRead(item.id)
                            item.relatedTaskId?.let(onOpenTask)
                        },
                        colors = CardDefaults.cardColors(
                            containerColor = if (item.isRead) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                            Icon(icon, contentDescription = null, tint = tint)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    item.message, style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (item.isRead) FontWeight.Normal else FontWeight.SemiBold
                                )
                                Text(
                                    DateUtils.formatDateTime(item.createdAt), style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun iconFor(type: NotificationType): Pair<ImageVector, Color> = when (type) {
    NotificationType.TASK_ASSIGNED -> Icons.Filled.Assignment to MaterialTheme.colorScheme.primary
    NotificationType.DEADLINE_APPROACHING -> Icons.Filled.Schedule to warningColor()
    NotificationType.TASK_OVERDUE -> Icons.Filled.Warning to overdueColor()
    NotificationType.TASK_SUBMITTED -> Icons.Filled.Send to MaterialTheme.colorScheme.primary
    NotificationType.TASK_APPROVED -> Icons.Filled.CheckCircle to successColor()
    NotificationType.TASK_REJECTED -> Icons.Filled.Cancel to overdueColor()
    NotificationType.ANNOUNCEMENT -> Icons.Filled.Campaign to MaterialTheme.colorScheme.secondary
}
