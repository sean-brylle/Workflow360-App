package com.workflow360.app.ui.analytics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workflow360.app.domain.model.TaskStatus
import com.workflow360.app.ui.components.BarChart
import com.workflow360.app.ui.components.ChartLegend
import com.workflow360.app.ui.components.ChartSlice
import com.workflow360.app.ui.components.DonutChart
import com.workflow360.app.ui.components.HorizontalMeter
import com.workflow360.app.ui.components.ProgressRing
import com.workflow360.app.ui.components.UiStateContent
import com.workflow360.app.ui.theme.overdueColor
import com.workflow360.app.ui.theme.statusColor
import com.workflow360.app.ui.theme.successColor

@Composable
fun AnalyticsScreen(viewModel: AnalyticsViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    UiStateContent(
        state,
        emptyIcon = Icons.Filled.BarChart,
        emptyTitle = "No data yet",
        emptyMessage = "Charts appear once tasks exist."
    ) { data ->
        val s = data.summary
        val statusSlices = listOf(
            ChartSlice("To do", s.counts.todo, statusColor(TaskStatus.TODO)),
            ChartSlice("In progress", s.counts.inProgress, statusColor(TaskStatus.IN_PROGRESS)),
            ChartSlice("Pending approval", s.counts.awaitingApproval, statusColor(TaskStatus.PENDING_APPROVAL)),
            ChartSlice("Completed", s.counts.completed, statusColor(TaskStatus.COMPLETED))
        )
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(data.scopeLabel, style = MaterialTheme.typography.headlineSmall)
                Text("Performance overview", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            item {
                ChartCard("Completion rate") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProgressRing(
                            progress = s.completionRate, centerText = "${(s.completionRate * 100).toInt()}%",
                            subText = "completed", color = successColor()
                        )
                        Spacer(Modifier.width(20.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${s.counts.completed} of ${s.totalTasks} tasks done", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${s.counts.overdue} overdue", style = MaterialTheme.typography.bodyMedium,
                                color = if (s.counts.overdue > 0) overdueColor() else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "${s.counts.todo + s.counts.inProgress} still open",
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                ChartCard("Tasks by status") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DonutChart(statusSlices, centerText = s.totalTasks.toString(), centerLabel = "tasks")
                        Spacer(Modifier.width(20.dp))
                        ChartLegend(statusSlices, Modifier.weight(1f))
                    }
                }
            }

            item {
                ChartCard("Completed in the last 7 days") {
                    BarChart(s.completedLast7Days)
                }
            }

            if (data.isManager) {
                item {
                    ChartCard("Team performance") {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            s.perEmployee.forEach { p ->
                                Column {
                                    Row {
                                        Text(p.employee.fullName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        Text(
                                            "${p.completed}/${p.assigned} done" + if (p.overdue > 0) " · ${p.overdue} overdue" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (p.overdue > 0) overdueColor() else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    HorizontalMeter(p.completionRate, color = successColor())
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}
