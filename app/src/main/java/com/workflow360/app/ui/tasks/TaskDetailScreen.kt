package com.workflow360.app.ui.tasks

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workflow360.app.core.DateUtils
import com.workflow360.app.domain.model.ApprovalDecision
import com.workflow360.app.domain.model.TaskStatus
import com.workflow360.app.ui.components.AppTextField
import com.workflow360.app.ui.components.CollectMessages
import com.workflow360.app.ui.components.ConfirmDialog
import com.workflow360.app.ui.components.FeedbackDialog
import com.workflow360.app.ui.components.PriorityChip
import com.workflow360.app.ui.components.ScreenWithSnackbar
import com.workflow360.app.ui.components.SectionTitle
import com.workflow360.app.ui.components.StatusChip
import com.workflow360.app.ui.components.UiStateContent
import com.workflow360.app.ui.theme.overdueColor
import com.workflow360.app.ui.theme.statusColor
import com.workflow360.app.ui.theme.successColor

@Composable
fun TaskDetailScreen(
    viewModel: TaskDetailViewModel,
    onBack: () -> Unit,
    onEdit: (String) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    CollectMessages(viewModel.messages, snackbar)
    LaunchedEffect(Unit) { viewModel.deleted.collect { onBack() } }

    var showDelete by remember { mutableStateOf(false) }
    var showReject by remember { mutableStateOf(false) }
    var commentText by remember { mutableStateOf("") }

    ScreenWithSnackbar(snackbar) {
        UiStateContent(
            state,
            emptyIcon = Icons.Filled.Search,
            emptyTitle = "Task not found",
            emptyMessage = "It may have been deleted."
        ) { ui ->
            val task = ui.details.task
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                item {
                    Text(task.title, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusChip(task.status, overdue = ui.isOverdue)
                        PriorityChip(task.priority)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${ui.dueText} · ${DateUtils.formatDate(task.dueDate)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (ui.isOverdue) overdueColor() else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Manager tools
                if (ui.canEdit || ui.canDelete) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (ui.canEdit) {
                                OutlinedButton(onClick = { onEdit(task.id) }) {
                                    Icon(Icons.Filled.Edit, contentDescription = null)
                                    Spacer(Modifier.padding(horizontal = 4.dp))
                                    Text("Edit")
                                }
                            }
                            if (ui.canDelete) {
                                TextButton(onClick = { showDelete = true }) {
                                    Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                    Spacer(Modifier.padding(horizontal = 4.dp))
                                    Text("Delete", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                // Details
                item {
                    InfoCard {
                        InfoRow("Assigned to", ui.details.assignee?.fullName ?: "Unknown")
                        InfoRow("Created by", ui.details.creator?.fullName ?: "Unknown")
                        InfoRow("Created", DateUtils.formatDate(task.createdAt))
                        if (task.description.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(task.description, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                // Progress and employee actions
                item {
                    InfoCard {
                        Text("Progress", style = MaterialTheme.typography.titleSmall)
                        if (ui.canUpdateProgress) {
                            var slider by remember(task.progress) { mutableFloatStateOf(task.progress.toFloat()) }
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Slider(
                                    value = slider, onValueChange = { slider = it },
                                    onValueChangeFinished = { viewModel.updateProgress(slider.toInt()) },
                                    valueRange = 0f..100f, steps = 19, modifier = Modifier.weight(1f)
                                )
                                Text("${slider.toInt()}%", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 8.dp))
                            }
                        } else {
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { task.progress / 100f },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                color = statusColor(task.status), trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Text("${task.progress}%", style = MaterialTheme.typography.bodySmall)
                        }
                        if (ui.canUpdateProgress || ui.canSubmit) {
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (task.status == TaskStatus.TODO) {
                                    OutlinedButton(onClick = viewModel::startTask) { Text("Start task") }
                                }
                                if (task.status == TaskStatus.IN_PROGRESS) {
                                    TextButton(onClick = viewModel::moveBackToTodo) { Text("Move back to To do") }
                                }
                                if (ui.canSubmit) {
                                    Button(onClick = viewModel::submit) { Text("Submit for approval") }
                                }
                            }
                        }
                    }
                }

                // Manager review
                if (ui.canReview) {
                    item {
                        InfoCard {
                            Text("Review this submission", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = viewModel::approve) {
                                    Icon(Icons.Filled.Check, contentDescription = null)
                                    Spacer(Modifier.padding(horizontal = 4.dp))
                                    Text("Approve")
                                }
                                OutlinedButton(onClick = { showReject = true }) {
                                    Icon(Icons.Filled.Close, contentDescription = null)
                                    Spacer(Modifier.padding(horizontal = 4.dp))
                                    Text("Reject")
                                }
                            }
                        }
                    }
                }

                // Approval history
                if (ui.details.approvals.isNotEmpty()) {
                    item { SectionTitle("Approval history") }
                    items(ui.details.approvals, key = { it.id }) { record ->
                        val color = when (record.decision) {
                            ApprovalDecision.APPROVED -> successColor()
                            ApprovalDecision.REJECTED -> overdueColor()
                            ApprovalDecision.SUBMITTED -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        InfoCard {
                            Text(
                                "${record.decision.name.lowercase().replaceFirstChar { it.uppercase() }} · ${ui.names[record.actorId] ?: "Unknown"}",
                                style = MaterialTheme.typography.titleSmall, color = color
                            )
                            Text(DateUtils.formatDateTime(record.createdAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (record.feedback.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(record.feedback, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                // Comments
                item { SectionTitle("Comments (${ui.details.comments.size})") }
                items(ui.details.comments, key = { it.id }) { comment ->
                    InfoCard {
                        Text(ui.names[comment.authorId] ?: "Unknown", style = MaterialTheme.typography.titleSmall)
                        Text(comment.text, style = MaterialTheme.typography.bodyMedium)
                        Text(DateUtils.formatDateTime(comment.createdAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (ui.canComment) {
                    item {
                        AppTextField(value = commentText, onValueChange = { commentText = it }, label = "Add a comment", singleLine = false, minLines = 2)
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { viewModel.addComment(commentText); commentText = "" },
                            enabled = commentText.isNotBlank()
                        ) { Text("Post comment") }
                    }
                }
            }
        }
    }

    if (showDelete) {
        ConfirmDialog(
            title = "Delete this task?", message = "This removes the task for everyone and cannot be undone.",
            confirmText = "Delete",
            onConfirm = { showDelete = false; viewModel.delete() },
            onDismiss = { showDelete = false }
        )
    }
    if (showReject) {
        FeedbackDialog(
            title = "Reject task", hint = "What needs to change?", confirmText = "Reject",
            onConfirm = { showReject = false; viewModel.reject(it) },
            onDismiss = { showReject = false }
        )
    }
}

@Composable
private fun InfoCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(14.dp)) { content() }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.4f))
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.6f))
    }
}
