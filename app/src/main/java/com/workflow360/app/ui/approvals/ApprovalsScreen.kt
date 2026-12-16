package com.workflow360.app.ui.approvals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workflow360.app.core.DateUtils
import com.workflow360.app.domain.model.ApprovalDecision
import com.workflow360.app.ui.components.CollectMessages
import com.workflow360.app.ui.components.EmptyView
import com.workflow360.app.ui.components.FeedbackDialog
import com.workflow360.app.ui.components.PriorityChip
import com.workflow360.app.ui.components.ScreenWithSnackbar
import com.workflow360.app.ui.components.UiStateContent
import com.workflow360.app.ui.theme.overdueColor
import com.workflow360.app.ui.theme.successColor

@Composable
fun ApprovalsScreen(viewModel: ApprovalsViewModel, onOpenTask: (String) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    CollectMessages(viewModel.messages, snackbar)
    var tab by remember { mutableIntStateOf(0) }
    var rejectingTaskId by remember { mutableStateOf<String?>(null) }

    ScreenWithSnackbar(snackbar) {
        UiStateContent(state) { data ->
            Column {
                TabRow(selectedTabIndex = tab) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Pending (${data.pending.size})") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("History (${data.history.size})") })
                }
                if (tab == 0) {
                    if (data.pending.isEmpty()) {
                        EmptyView(Icons.Filled.DoneAll, "Nothing to review", "Submitted tasks will show up here for approval.")
                    } else {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(data.pending, key = { it.task.id }) { summary ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(Modifier.padding(14.dp)) {
                                        Text(summary.task.title, style = MaterialTheme.typography.titleMedium)
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "Submitted by ${summary.assigneeName ?: "Unknown"} · ${summary.dueText}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (summary.isOverdue) overdueColor() else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        PriorityChip(summary.task.priority)
                                        Spacer(Modifier.height(12.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { viewModel.approve(summary.task.id) }) {
                                                Icon(Icons.Filled.Check, contentDescription = null)
                                                Spacer(Modifier.padding(horizontal = 4.dp))
                                                Text("Approve")
                                            }
                                            OutlinedButton(onClick = { rejectingTaskId = summary.task.id }) {
                                                Icon(Icons.Filled.Close, contentDescription = null)
                                                Spacer(Modifier.padding(horizontal = 4.dp))
                                                Text("Reject")
                                            }
                                            OutlinedButton(onClick = { onOpenTask(summary.task.id) }) { Text("Details") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (data.history.isEmpty()) {
                        EmptyView(Icons.Filled.History, "No decisions yet", "Approved and rejected tasks are listed here.")
                    } else {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(data.history, key = { it.record.id }) { item ->
                                val approved = item.record.decision == ApprovalDecision.APPROVED
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(Modifier.padding(14.dp)) {
                                        Text(item.taskTitle, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            (if (approved) "Approved" else "Rejected") + " by ${item.actorName}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (approved) successColor() else overdueColor()
                                        )
                                        Text(
                                            DateUtils.formatDateTime(item.record.createdAt),
                                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (item.record.feedback.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(item.record.feedback, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    rejectingTaskId?.let { id ->
        FeedbackDialog(
            title = "Reject task", hint = "What needs to change?", confirmText = "Reject",
            onConfirm = { feedback -> rejectingTaskId = null; viewModel.reject(id, feedback) },
            onDismiss = { rejectingTaskId = null }
        )
    }
}
