package com.workflow360.app.ui.components

import com.workflow360.app.core.DateUtils
import com.workflow360.app.domain.TaskRules
import com.workflow360.app.domain.model.Task
import com.workflow360.app.domain.model.TaskStatus

/** A task plus the display text the lists need, computed once in the ViewModel (not while drawing). */
data class TaskSummary(
    val task: Task,
    val assigneeName: String?,
    val isOverdue: Boolean,
    val dueText: String
)

fun Task.toSummary(employeeNames: Map<String, String>, nowMs: Long): TaskSummary = TaskSummary(
    task = this,
    assigneeName = employeeNames[assigneeId],
    isOverdue = TaskRules.isOverdue(this, nowMs),
    dueText = if (status == TaskStatus.COMPLETED) {
        completedAt?.let { "Completed ${DateUtils.formatDate(it)}" } ?: "Completed"
    } else {
        DateUtils.formatRelativeDue(dueDate, nowMs)
    }
)
