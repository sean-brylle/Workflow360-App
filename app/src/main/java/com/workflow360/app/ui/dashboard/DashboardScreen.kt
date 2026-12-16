package com.workflow360.app.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workflow360.app.core.DateUtils
import com.workflow360.app.domain.model.Role
import com.workflow360.app.domain.model.Urgency
import com.workflow360.app.ui.components.ProgressRing
import com.workflow360.app.ui.components.SectionTitle
import com.workflow360.app.ui.components.StatCard
import com.workflow360.app.ui.components.SyncBanner
import com.workflow360.app.ui.components.TaskCard
import com.workflow360.app.ui.components.UiStateContent
import com.workflow360.app.ui.theme.overdueColor
import com.workflow360.app.ui.theme.statusColor
import com.workflow360.app.ui.theme.successColor
import com.workflow360.app.ui.theme.warningColor
import com.workflow360.app.domain.model.TaskStatus
import java.time.LocalTime

/** One screen, two layouts: the employee sees their own work, the manager sees the team. */
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onOpenTask: (String) -> Unit,
    onOpenApprovals: () -> Unit,
    onOpenAnnouncements: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    UiStateContent(state) { data ->
        val isManager = data.user.role == Role.MANAGER
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(greeting(data.user.fullName), style = MaterialTheme.typography.headlineSmall)
                Text(
                    if (isManager) "Here is how the team is doing." else "Here is what needs your attention.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            item { SyncBanner(syncStatus, isOnline, onSyncNow = viewModel::syncNow) }

            data.importantAnnouncement?.let { announcement ->
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenAnnouncements),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Filled.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(announcement.title, style = MaterialTheme.typography.titleSmall)
                                Text(announcement.body, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                            }
                        }
                    }
                }
            }

            // Counters
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("Pending", data.counts.todo, Icons.Filled.HourglassEmpty, statusColor(TaskStatus.TODO), Modifier.weight(1f))
                    StatCard("Ongoing", data.counts.inProgress, Icons.Filled.PlayArrow, statusColor(TaskStatus.IN_PROGRESS), Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard("Completed", data.counts.completed, Icons.Filled.CheckCircle, successColor(), Modifier.weight(1f))
                    StatCard("Overdue", data.counts.overdue, Icons.Filled.Warning, overdueColor(), Modifier.weight(1f))
                }
            }
            if (isManager) {
                item {
                    StatCard(
                        "Waiting for your approval", data.counts.awaitingApproval, Icons.Filled.Schedule,
                        warningColor(), Modifier.fillMaxWidth(), onClick = onOpenApprovals
                    )
                }
            }

            // Productivity
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        ProgressRing(
                            progress = data.completionRate,
                            centerText = "${(data.completionRate * 100).toInt()}%",
                            subText = "completed"
                        )
                        Spacer(Modifier.width(20.dp))
                        Column {
                            Text(if (isManager) "Team productivity" else "Your productivity", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${data.counts.completed} of ${data.totalTasks} tasks completed",
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Task Priority Assistant
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = warningColor(), modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Priority Assistant", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            if (isManager) "Most urgent tasks across the team" else "What to work on next",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        if (data.recommendations.isEmpty()) {
                            Text("Nothing urgent. You are all caught up.", style = MaterialTheme.typography.bodyMedium)
                        } else {
                            data.recommendations.forEachIndexed { index, rec ->
                                Row(
                                    Modifier.fillMaxWidth().clickable { onOpenTask(rec.task.id) }.padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${index + 1}. ${rec.task.title}", style = MaterialTheme.typography.titleSmall, maxLines = 2)
                                        Text(
                                            rec.reason, style = MaterialTheme.typography.bodySmall,
                                            color = when (rec.urgency) {
                                                Urgency.OVERDUE -> overdueColor()
                                                Urgency.DUE_SOON -> warningColor()
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Upcoming deadlines
            item { SectionTitle("Upcoming deadlines") }
            if (data.upcoming.isEmpty()) {
                item { Text("No open tasks.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(data.upcoming, key = { it.task.id }) { summary ->
                    TaskCard(summary, onClick = { onOpenTask(summary.task.id) }, showAssignee = isManager)
                }
            }

            // Recent activity
            item { SectionTitle("Recent activity") }
            items(data.recent, key = { "recent-" + it.task.id }) { summary ->
                Row(Modifier.fillMaxWidth().clickable { onOpenTask(summary.task.id) }.padding(vertical = 4.dp)) {
                    Column {
                        Text(summary.task.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                        Text(
                            "${summary.task.status.label} · updated ${DateUtils.formatDateTime(summary.task.updatedAt)}",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private fun greeting(fullName: String): String {
    val first = fullName.substringBefore(" ")
    val hour = LocalTime.now().hour
    val part = when {
        hour < 12 -> "Good morning"
        hour < 18 -> "Good afternoon"
        else -> "Good evening"
    }
    return "$part, $first"
}
