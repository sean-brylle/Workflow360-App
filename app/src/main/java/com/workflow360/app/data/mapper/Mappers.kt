package com.workflow360.app.data.mapper

import com.workflow360.app.data.local.entity.AnnouncementEntity
import com.workflow360.app.data.local.entity.ApprovalRecordEntity
import com.workflow360.app.data.local.entity.EmployeeEntity
import com.workflow360.app.data.local.entity.NotificationEntity
import com.workflow360.app.data.local.entity.TaskCommentEntity
import com.workflow360.app.data.local.entity.TaskEntity
import com.workflow360.app.data.remote.dto.AnnouncementDto
import com.workflow360.app.data.remote.dto.ApprovalDto
import com.workflow360.app.data.remote.dto.CommentDto
import com.workflow360.app.data.remote.dto.EmployeeDto
import com.workflow360.app.data.remote.dto.NotificationDto
import com.workflow360.app.data.remote.dto.TaskDto
import com.workflow360.app.domain.model.Announcement
import com.workflow360.app.domain.model.AppNotification
import com.workflow360.app.domain.model.ApprovalRecord
import com.workflow360.app.domain.model.Employee
import com.workflow360.app.domain.model.SyncState
import com.workflow360.app.domain.model.Task
import com.workflow360.app.domain.model.TaskComment

/* Converters between the three representations: Room entity <-> domain model <-> API DTO. */

// ---------- Entity -> Domain ----------

fun EmployeeEntity.toDomain() = Employee(id, fullName, email, role, department, jobTitle)

fun TaskEntity.toDomain() = Task(
    id, title, description, priority, status, assigneeId, createdById,
    dueDate, progress, completedAt, createdAt, updatedAt, syncState
)

fun TaskCommentEntity.toDomain() = TaskComment(id, taskId, authorId, text, createdAt, syncState)
fun ApprovalRecordEntity.toDomain() = ApprovalRecord(id, taskId, actorId, decision, feedback, createdAt, syncState)
fun AnnouncementEntity.toDomain() = Announcement(id, title, body, authorId, isImportant, createdAt, syncState)
fun NotificationEntity.toDomain() =
    AppNotification(id, recipientId, type, message, relatedTaskId, isRead, createdAt, syncState)

// ---------- Domain -> Entity ----------

fun Task.toEntity() = TaskEntity(
    id, title, description, priority, status, assigneeId, createdById,
    dueDate, progress, completedAt, createdAt, updatedAt, syncState
)

fun TaskComment.toEntity() = TaskCommentEntity(id, taskId, authorId, text, createdAt, syncState)
fun ApprovalRecord.toEntity() = ApprovalRecordEntity(id, taskId, actorId, decision, feedback, createdAt, syncState)
fun Announcement.toEntity() = AnnouncementEntity(id, title, body, authorId, isImportant, createdAt, syncState)
fun AppNotification.toEntity() =
    NotificationEntity(id, recipientId, type, message, relatedTaskId, isRead, createdAt, syncState)

// ---------- Entity -> DTO (what we send to the server) ----------

fun TaskEntity.toDto() = TaskDto(
    id, title, description, priority, status, assigneeId, createdById,
    dueDate, progress, completedAt, createdAt, updatedAt
)

fun TaskCommentEntity.toDto() = CommentDto(id, taskId, authorId, text, createdAt)
fun ApprovalRecordEntity.toDto() = ApprovalDto(id, taskId, actorId, decision, feedback, createdAt)
fun AnnouncementEntity.toDto() = AnnouncementDto(id, title, body, authorId, isImportant, createdAt)
fun NotificationEntity.toDto() = NotificationDto(id, recipientId, type, message, relatedTaskId, isRead, createdAt)

// ---------- DTO -> Entity (what we receive; server data is by definition SYNCED) ----------

fun EmployeeDto.toEntity() = EmployeeEntity(id, fullName, email, role, department, jobTitle, passwordHash)

fun TaskDto.toEntity() = TaskEntity(
    id, title, description, priority, status, assigneeId, createdById,
    dueDate, progress, completedAt, createdAt, updatedAt, SyncState.SYNCED
)

fun CommentDto.toEntity() = TaskCommentEntity(id, taskId, authorId, text, createdAt, SyncState.SYNCED)
fun ApprovalDto.toEntity() = ApprovalRecordEntity(id, taskId, actorId, decision, feedback, createdAt, SyncState.SYNCED)
fun AnnouncementDto.toEntity() = AnnouncementEntity(id, title, body, authorId, isImportant, createdAt, SyncState.SYNCED)
fun NotificationDto.toEntity() =
    NotificationEntity(id, recipientId, type, message, relatedTaskId, isRead, createdAt, SyncState.SYNCED)
