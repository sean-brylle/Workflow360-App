package com.workflow360.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.workflow360.app.domain.model.ApprovalDecision
import com.workflow360.app.domain.model.NotificationType
import com.workflow360.app.domain.model.Priority
import com.workflow360.app.domain.model.Role
import com.workflow360.app.domain.model.SyncState
import com.workflow360.app.domain.model.TaskStatus

/*
 * Room tables. Relationships are expressed by id columns (assigneeId, taskId, ...) plus indices,
 * and joined with @Relation in TaskWithRelations. Foreign-key constraints are intentionally NOT
 * declared: during synchronisation a comment can arrive before its task, and a hard constraint
 * would make that insert fail. Enum columns are stored as text by Room.
 */

@Entity(tableName = "employees")
data class EmployeeEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val email: String,
    val role: Role,
    val department: String,
    val jobTitle: String,
    val passwordHash: String
)

@Entity(
    tableName = "tasks",
    indices = [Index("assigneeId"), Index("status"), Index("syncState")]
)
data class TaskEntity(
    @PrimaryKey val id: String,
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
    val updatedAt: Long,
    val syncState: SyncState
)

@Entity(tableName = "task_comments", indices = [Index("taskId"), Index("syncState")])
data class TaskCommentEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val authorId: String,
    val text: String,
    val createdAt: Long,
    val syncState: SyncState
)

@Entity(tableName = "approval_records", indices = [Index("taskId"), Index("syncState")])
data class ApprovalRecordEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val actorId: String,
    val decision: ApprovalDecision,
    val feedback: String,
    val createdAt: Long,
    val syncState: SyncState
)

@Entity(tableName = "announcements", indices = [Index("syncState")])
data class AnnouncementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val authorId: String,
    val isImportant: Boolean,
    val createdAt: Long,
    val syncState: SyncState
)

@Entity(tableName = "notifications", indices = [Index("recipientId"), Index("syncState")])
data class NotificationEntity(
    @PrimaryKey val id: String,
    val recipientId: String,
    val type: NotificationType,
    val message: String,
    val relatedTaskId: String?,
    val isRead: Boolean,
    val createdAt: Long,
    val syncState: SyncState
)
