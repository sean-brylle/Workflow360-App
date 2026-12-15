package com.workflow360.app.domain.model

/** Note: the password hash is deliberately NOT part of this model. */
data class Employee(
    val id: String,
    val fullName: String,
    val email: String,
    val role: Role,
    val department: String,
    val jobTitle: String
)

data class Task(
    val id: String,
    val title: String,
    val description: String,
    val priority: Priority,
    val status: TaskStatus,
    val assigneeId: String,
    val createdById: String,
    val dueDate: Long,          // epoch ms, end of the due day
    val progress: Int,          // 0..100
    val completedAt: Long?,     // epoch ms, null until approved
    val createdAt: Long,
    val updatedAt: Long,
    val syncState: SyncState
)

data class TaskComment(
    val id: String,
    val taskId: String,
    val authorId: String,
    val text: String,
    val createdAt: Long,
    val syncState: SyncState
)

/** One line of a task's approval history. For SUBMITTED, actorId is the employee who submitted. */
data class ApprovalRecord(
    val id: String,
    val taskId: String,
    val actorId: String,
    val decision: ApprovalDecision,
    val feedback: String,
    val createdAt: Long,
    val syncState: SyncState
)

data class Announcement(
    val id: String,
    val title: String,
    val body: String,
    val authorId: String,
    val isImportant: Boolean,
    val createdAt: Long,
    val syncState: SyncState
)

data class AppNotification(
    val id: String,
    val recipientId: String,
    val type: NotificationType,
    val message: String,
    val relatedTaskId: String?,
    val isRead: Boolean,
    val createdAt: Long,
    val syncState: SyncState
)

/** Everything the task-detail screen shows, delivered as one object. */
data class TaskDetails(
    val task: Task,
    val assignee: Employee?,
    val creator: Employee?,
    val comments: List<TaskComment>,
    val approvals: List<ApprovalRecord>
)

/** What the create/edit form produces. */
data class TaskDraft(
    val title: String,
    val description: String,
    val priority: Priority,
    val assigneeId: String,
    val dueDate: Long
)

/** Field-level validation messages (null = field is fine). */
data class TaskDraftErrors(
    val title: String? = null,
    val description: String? = null,
    val assignee: String? = null,
    val dueDate: String? = null
) {
    val isValid: Boolean
        get() = title == null && description == null && assignee == null && dueDate == null

    /** First message in field order, handy for a single snackbar. */
    val firstMessage: String?
        get() = title ?: description ?: assignee ?: dueDate
}
