package com.workflow360.app.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workflow360.app.domain.model.Priority
import com.workflow360.app.ui.components.EmptyView
import com.workflow360.app.ui.components.TaskCard
import com.workflow360.app.ui.components.UiStateContent

@Composable
fun TaskListScreen(
    viewModel: TaskListViewModel,
    onOpenTask: (String) -> Unit,
    onCreateTask: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val priority by viewModel.priority.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize()) {
        UiStateContent(
            state,
            emptyIcon = Icons.Filled.Checklist,
            emptyTitle = "No tasks yet",
            emptyMessage = "Tasks will appear here once they are created and assigned."
        ) { ui ->
            Column(Modifier.fillMaxSize()) {
                OutlinedTextField(
                    value = query, onValueChange = viewModel::onQueryChange,
                    placeholder = { Text("Search tasks") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onQueryChange("") }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TaskFilter.entries.toList()) { option ->
                        FilterChip(
                            selected = filter == option,
                            onClick = { viewModel.onFilterChange(option) },
                            label = { Text(option.label) }
                        )
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(selected = priority == null, onClick = { viewModel.onPriorityChange(null) }, label = { Text("Any priority") })
                    }
                    items(Priority.entries.toList()) { option ->
                        FilterChip(
                            selected = priority == option,
                            onClick = { viewModel.onPriorityChange(if (priority == option) null else option) },
                            label = { Text(option.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (ui.items.isEmpty()) {
                    EmptyView(Icons.Filled.Search, "No matching tasks", "Try a different search or clear the filters.")
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(ui.items, key = { it.task.id }) { summary ->
                            TaskCard(summary, onClick = { onOpenTask(summary.task.id) }, showAssignee = ui.isManager)
                        }
                    }
                }
            }
        }

        // Only managers can create tasks; employees never see the button.
        val isManager by viewModel.isManager.collectAsStateWithLifecycle()
        if (isManager) {
            ExtendedFloatingActionButton(
                onClick = onCreateTask,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("New task") },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
            )
        }
    }
}
