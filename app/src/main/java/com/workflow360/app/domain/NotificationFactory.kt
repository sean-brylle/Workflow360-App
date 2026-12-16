package com.workflow360.app.domain

import com.workflow360.app.core.DateUtils
import com.workflow360.app.domain.model.Announcement
import com.workflow360.app.domain.model.ApprovalDecision
import com.workflow360.app.domain.model.AppNotification
import com.workflow360.app.domain.model.NotificationType
import com.workflow360.app.domain.model.SyncState
import com.workflow360.app.domain.model.Task

/** Builds the in-app notification for each workflow event. New ones are queued for sync. */
object NotificationFactory {

    private fun build(
        id: String, recipientId: String, type: NotificationType,
        message: String, taskId: String?, nowMs: Long
    ) = AppNotification(
        id = id, recipientId = recipientId, type = type, message = message,
        relatedTaskId = taskId, isRead = false, createdAt = nowMs, syncState = SyncState.PENDING_CREATE
    )

    fun taskAssigned(task: Task, assigneeId: String, nowMs: Long, id: String) = build(
        id, assigneeId, NotificationType.TASK_ASSIGNED,
        "You were assigned \"${task.title}\" (${task.priority.label} priority, due ${DateUtils.formatDate(task.dueDate)}).",
        task.id, nowMs
    )

    fun taskSubmitted(task: Task, managerId: String, employeeName: String, nowMs: Long, id: String) = build(
        id, managerId, NotificationType.TASK_SUBMITTED,
        "$employeeName submitted \"${task.title}\" for approval.", task.id, nowMs
    )

    fun taskReviewed(
        task: Task, decision: ApprovalDecision, feedback: String, nowMs: Long, id: String
    ): AppNotification {
        val approved = decision == ApprovalDecision.APPROVED
        val message = if (approved) {
            "\"${task.title}\" was approved."
        } else {
            "\"${task.title}\" was rejected: ${feedback.trim()}"
        }
        return build(
            id, task.assigneeId,
            if (approved) NotificationType.TASK_APPROVED else NotificationType.TASK_REJECTED,
            message, task.id, nowMs
        )
    }

    /** Deadline reminder; becomes an "overdue" notice once the due date has passed. */
    fun deadline(task: Task, nowMs: Long, id: String): AppNotification {
        val overdue = TaskRules.isOverdue(task, nowMs)
        val type = if (overdue) NotificationType.TASK_OVERDUE else NotificationType.DEADLINE_APPROACHING
        val message = "\"${task.title}\": ${DateUtils.formatRelativeDue(task.dueDate, nowMs)}."
        return build(id, task.assigneeId, type, message, task.id, nowMs)
    }

    fun announcement(announcement: Announcement, recipientId: String, nowMs: Long, id: String) = build(
        id, recipientId, NotificationType.ANNOUNCEMENT,
        (if (announcement.isImportant) "Important: " else "") + announcement.title, null, nowMs
    )
}
