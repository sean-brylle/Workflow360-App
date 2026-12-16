package com.workflow360.app.ui.announcements

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workflow360.app.core.DateUtils
import com.workflow360.app.ui.components.AppTextField
import com.workflow360.app.ui.components.CollectMessages
import com.workflow360.app.ui.components.ConfirmDialog
import com.workflow360.app.ui.components.ScreenWithSnackbar
import com.workflow360.app.ui.components.UiStateContent
import com.workflow360.app.ui.theme.warningColor

@Composable
fun AnnouncementsScreen(viewModel: AnnouncementsViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    CollectMessages(viewModel.messages, snackbar)
    var showCompose by remember { mutableStateOf(false) }
    var deletingId by remember { mutableStateOf<String?>(null) }

    ScreenWithSnackbar(snackbar) {
        UiStateContent(
            state,
            emptyIcon = Icons.Filled.Campaign,
            emptyTitle = "No announcements",
            emptyMessage = "Company news will appear here."
        ) { data ->
            Box(Modifier.fillMaxSize()) {
                if (data.items.isEmpty()) {
                    com.workflow360.app.ui.components.EmptyView(
                        Icons.Filled.Campaign, "No announcements yet",
                        if (data.isManager) "Tap New announcement to tell the team something." else "Company news will appear here."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(data.items, key = { it.announcement.id }) { item ->
                            val a = item.announcement
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (a.isImportant) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (a.isImportant) {
                                            Icon(Icons.Filled.Star, contentDescription = "Important", tint = warningColor(), modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                        }
                                        Text(a.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                        if (data.isManager) {
                                            IconButton(onClick = { deletingId = a.id }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Delete announcement")
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(a.body, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "${item.authorName} · ${DateUtils.formatDateTime(a.createdAt)}",
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                if (data.isManager) {
                    ExtendedFloatingActionButton(
                        onClick = { showCompose = true },
                        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        text = { Text("New announcement") },
                        modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
                    )
                }
            }
        }
    }

    if (showCompose) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var important by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showCompose = false },
            title = { Text("New announcement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTextField(value = title, onValueChange = { title = it }, label = "Title")
                    AppTextField(value = body, onValueChange = { body = it }, label = "Message", singleLine = false, minLines = 3)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = important, onCheckedChange = { important = it })
                        Text("Mark as important (pinned to the top)")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.publish(title, body, important) { showCompose = false } }) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showCompose = false }) { Text("Cancel") } }
        )
    }
    deletingId?.let { id ->
        ConfirmDialog(
            title = "Delete announcement?", message = "Employees will no longer see it.", confirmText = "Delete",
            onConfirm = { deletingId = null; viewModel.delete(id) },
            onDismiss = { deletingId = null }
        )
    }
}
