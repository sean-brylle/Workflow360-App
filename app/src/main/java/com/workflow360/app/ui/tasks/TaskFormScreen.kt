package com.workflow360.app.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.workflow360.app.core.AppConstants
import com.workflow360.app.core.DateUtils
import com.workflow360.app.domain.model.Priority
import com.workflow360.app.ui.components.AppTextField
import com.workflow360.app.ui.components.CollectMessages
import com.workflow360.app.ui.components.ErrorView
import com.workflow360.app.ui.components.LoadingView
import com.workflow360.app.ui.components.ScreenWithSnackbar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskFormScreen(viewModel: TaskFormViewModel, onDone: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    CollectMessages(viewModel.messages, snackbar)
    LaunchedEffect(Unit) { viewModel.saved.collect { onDone() } }

    var showDatePicker by remember { mutableStateOf(false) }
    var assigneeMenu by remember { mutableStateOf(false) }

    ScreenWithSnackbar(snackbar) {
        when {
            state.isLoading -> LoadingView()
            state.loadError != null -> ErrorView(state.loadError!!, onRetry = null)
            else -> Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppTextField(
                    value = state.title, onValueChange = viewModel::onTitleChange, label = "Title",
                    error = state.errors.title
                )
                AppTextField(
                    value = state.description, onValueChange = viewModel::onDescriptionChange,
                    label = "Description (optional, max ${AppConstants.MAX_DESCRIPTION_LENGTH} characters)",
                    error = state.errors.description, singleLine = false, minLines = 3
                )

                Text("Priority", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Priority.entries.forEach { option ->
                        FilterChip(
                            selected = state.priority == option,
                            onClick = { viewModel.onPriorityChange(option) },
                            label = { Text(option.label) }
                        )
                    }
                }

                Text("Assign to", style = MaterialTheme.typography.titleSmall)
                Box {
                    OutlinedButton(onClick = { assigneeMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(state.employees.firstOrNull { it.id == state.assigneeId }?.fullName ?: "Select an employee")
                    }
                    DropdownMenu(expanded = assigneeMenu, onDismissRequest = { assigneeMenu = false }) {
                        state.employees.forEach { employee ->
                            DropdownMenuItem(
                                text = { Text("${employee.fullName} · ${employee.department}") },
                                onClick = { viewModel.onAssigneeChange(employee.id); assigneeMenu = false }
                            )
                        }
                    }
                }
                state.errors.assignee?.let { FieldError(it) }

                Text("Due date", style = MaterialTheme.typography.titleSmall)
                OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.DateRange, contentDescription = null)
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    Text(state.dueDate?.let { DateUtils.formatDate(it) } ?: "Choose a date")
                }
                state.errors.dueDate?.let { FieldError(it) }

                Spacer(Modifier.height(8.dp))
                Button(onClick = viewModel::save, enabled = !state.isSaving, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    if (state.isSaving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Text(if (state.isEdit) "Save changes" else "Create task")
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = state.dueDate?.let { DateUtils.toPickerMillis(it) })
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { viewModel.onDueDateSelected(it) }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = pickerState) }
    }
}

@Composable
private fun FieldError(message: String) {
    Row {
        Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
        Spacer(Modifier.padding(horizontal = 3.dp))
        Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
}
