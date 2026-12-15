package com.workflow360.app.data.remote.dto

import com.workflow360.app.domain.model.ApprovalDecision
import com.workflow360.app.domain.model.NotificationType
import com.workflow360.app.domain.model.Priority
import com.workflow360.app.domain.model.Role
import com.workflow360.app.domain.model.TaskStatus

/*
 * JSON shapes exchanged with the REST API. Field names match the JSON Server data exactly
 * (see Backend/seed.js). There is no syncState here: that bookkeeping exists only on the phone.
 */

data class EmployeeDto(
    val id: String,
    val fullName: String,
    val email: String,
    val role: Role,
    val department: String,
    val jobTitle: String,
    val passwordHash: String
)

data class TaskDto(
    val id: String,
    val title: String,
    val description: String,
    val priority: Priority,
    val status: TaskStatus,
    val assigneeId: String,
    val createdById: String,
    val dueDate: Long,
    val progress: Int,
    val completedAt: Long?,
    val createdAt: Long,
    val updatedAt: Long
)

data class CommentDto(
    val id: String,
    val taskId: String,
    val authorId: String,
    val text: String,
    val createdAt: Long
)

data class ApprovalDto(
    val id: String,
    val taskId: String,
    val actorId: String,
    val decision: ApprovalDecision,
    val feedback: String,
    val createdAt: Long
)

data class AnnouncementDto(
    val id: String,
    val title: String,
    val body: String,
    val authorId: String,
    val isImportant: Boolean,
    val createdAt: Long
)

data class NotificationDto(
    val id: String,
    val recipientId: String,
    val type: NotificationType,
    val message: String,
    val relatedTaskId: String?,
    val isRead: Boolean,
    val createdAt: Long
)
