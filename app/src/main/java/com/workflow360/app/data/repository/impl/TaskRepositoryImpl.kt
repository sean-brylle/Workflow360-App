package com.workflow360.app.data.repository.impl

import com.workflow360.app.core.DataResult
import com.workflow360.app.core.AppConstants
import com.workflow360.app.core.TimeProvider
import com.workflow360.app.core.guarded
import com.workflow360.app.data.SyncScheduler
import com.workflow360.app.data.local.TransactionRunner
import com.workflow360.app.data.local.dao.ApprovalDao
import com.workflow360.app.data.local.dao.EmployeeDao
import com.workflow360.app.data.local.dao.NotificationDao
import com.workflow360.app.data.local.dao.TaskCommentDao
import com.workflow360.app.data.local.dao.TaskDao
import com.workflow360.app.data.mapper.toDomain
import com.workflow360.app.data.mapper.toEntity
import com.workflow360.app.data.repository.TaskRepository
import com.workflow360.app.domain.NotificationFactory
import com.workflow360.app.domain.TaskRules
import com.workflow360.app.domain.TaskWorkflow
import com.workflow360.app.domain.model.ApprovalDecision
import com.workflow360.app.domain.model.ApprovalRecord
import com.workflow360.app.domain.model.Employee
import com.workflow360.app.domain.model.SyncState
import com.workflow360.app.domain.model.Task
import com.workflow360.app.domain.model.TaskComment
import com.workflow360.app.domain.model.TaskDetails
import com.workflow360.app.domain.model.TaskDraft
import com.workflow360.app.domain.model.TaskStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * Task data + workflow. Every write: (1) checks the actor's permission with TaskRules,
 * (2) applies the pure state change from TaskWorkflow, (3) saves to Room marked as pending,
 * (4) creates the related notification, (5) asks for a background sync.
 */
class TaskRepositoryImpl(
    private val tx: TransactionRunner,
    private val taskDao: TaskDao,
    private val commentDao: TaskCommentDao,
    private val approvalDao: ApprovalDao,
    private val notificationDao: NotificationDao,
    private val employeeDao: EmployeeDao,
    private val timeProvider: TimeProvider,
    private val syncScheduler: SyncScheduler,
    private val newId: () -> String = { UUID.randomUUID().toString() }
) : TaskRepository {

    // ---------- Reading ----------

    override fun observeAllTasks(): Flow<List<Task>> =
        taskDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeTasksForEmployee(employeeId: String): Flow<List<Task>> =
        taskDao.observeForAssignee(employeeId).map { list -> list.map { it.toDomain() } }

    override fun observePendingApprovals(): Flow<List<Task>> =
        taskDao.observePendingApproval().map { list -> list.map { it.toDomain() } }

    override fun observeAllApprovals(): Flow<List<ApprovalRecord>> =
        approvalDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeTaskDetails(taskId: String): Flow<TaskDetails?> =
        combine(taskDao.observeWithRelations(taskId), employeeDao.observeAll()) { relations, employees ->
            relations?.let { r ->
                val byId = employees.associateBy { it.id }
                TaskDetails(
                    task = r.task.toDomain(),
                    assignee = byId[r.task.assigneeId]?.toDomain(),
                    creator = byId[r.task.createdById]?.toDomain(),
                    comments = r.comments.map { it.toDomain() }.sortedBy { it.createdAt },
                    approvals = r.approvals.map { it.toDomain() }.sortedByDescending { it.createdAt }
                )
            }
        }

    // ---------- Writing ----------

    override suspend fun createTask(draft: TaskDraft, actor: Employee): DataResult<Task> = guarded {
        if (!TaskRules.canCreate(actor)) return@guarded DataResult.Error("Only managers can create tasks.")
        val now = timeProvider.now()
        val errors = TaskRules.validateDraft(draft, now)
        if (!errors.isValid) return@guarded DataResult.Error(errors.firstMessage ?: "Invalid task.")
        val assignee = employeeDao.getById(draft.assigneeId)
            ?: return@guarded DataResult.Error("The selected employee does not exist.")

        val task = Task(
            id = newId(), title = draft.title.trim(), description = draft.description.trim(),
            priority = draft.priority, status = TaskStatus.TODO, assigneeId = assignee.id,
            createdById = actor.id, dueDate = draft.dueDate, progress = 0, completedAt = null,
            createdAt = now, updatedAt = now, syncState = SyncState.PENDING_CREATE
        )
        tx.inTransaction {
            taskDao.upsert(task.toEntity())
            if (assignee.id != actor.id) {
                notificationDao.upsert(NotificationFactory.taskAssigned(task, assignee.id, now, newId()).toEntity())
            }
        }
        syncScheduler.requestSync()
        DataResult.Success(task)
    }

    override suspend fun updateTask(taskId: String, draft: TaskDraft, actor: Employee): DataResult<Task> = guarded {
        val existing = loadTask(taskId) ?: return@guarded DataResult.Error("Task not found.")
        if (!TaskRules.canEdit(actor, existing)) return@guarded DataResult.Error("Only managers can edit tasks.")
        val now = timeProvider.now()
        // An unchanged due date may already be in the past (overdue task); that must not block editing.
        val errors = TaskRules.validateDraft(draft, now, allowPastDueDate = draft.dueDate == existing.dueDate)
        if (!errors.isValid) return@guarded DataResult.Error(errors.firstMessage ?: "Invalid task.")
        val assignee = employeeDao.getById(draft.assigneeId)
            ?: return@guarded DataResult.Error("The selected employee does not exist.")

        val updated = existing.copy(
            title = draft.title.trim(), description = draft.description.trim(), priority = draft.priority,
            assigneeId = assignee.id, dueDate = draft.dueDate
        ).dirty(now)
        tx.inTransaction {
            taskDao.upsert(updated.toEntity())
            if (assignee.id != existing.assigneeId && assignee.id != actor.id) {
                notificationDao.upsert(NotificationFactory.taskAssigned(updated, assignee.id, now, newId()).toEntity())
            }
        }
        syncScheduler.requestSync()
        DataResult.Success(updated)
    }

    override suspend fun deleteTask(taskId: String, actor: Employee): DataResult<Unit> = guarded {
        val existing = loadTask(taskId) ?: return@guarded DataResult.Error("Task not found.")
        if (!TaskRules.canDelete(actor, existing)) return@guarded DataResult.Error("Only managers can delete tasks.")
        if (existing.syncState == SyncState.PENDING_CREATE) {
            taskDao.deleteById(taskId)          // never reached the server: just forget it
        } else {
            taskDao.upsert(existing.copy(syncState = SyncState.PENDING_DELETE, updatedAt = timeProvider.now()).toEntity())
        }
        syncScheduler.requestSync()
        DataResult.Success(Unit)
    }

    override suspend fun updateProgress(taskId: String, progress: Int, actor: Employee): DataResult<Task> = guarded {
        val existing = loadTask(taskId) ?: return@guarded DataResult.Error("Task not found.")
        if (!TaskRules.canUpdateProgress(actor, existing)) {
            return@guarded DataResult.Error("You can only update progress on your own open tasks.")
        }
        val updated = TaskWorkflow.withProgress(existing, progress, timeProvider.now()).dirty(timeProvider.now())
        taskDao.upsert(updated.toEntity())
        syncScheduler.requestSync()
        DataResult.Success(updated)
    }

    override suspend fun changeStatus(taskId: String, newStatus: TaskStatus, actor: Employee): DataResult<Task> = guarded {
        val existing = loadTask(taskId) ?: return@guarded DataResult.Error("Task not found.")
        if (!TaskRules.canUpdateProgress(actor, existing)) {
            return@guarded DataResult.Error("You can only change the status of your own open tasks.")
        }
        // Approval states are reachable only through submitForApproval / reviewTask.
        val allowedHere = newStatus == TaskStatus.TODO || newStatus == TaskStatus.IN_PROGRESS
        if (!allowedHere || !TaskRules.canTransition(existing.status, newStatus)) {
            return@guarded DataResult.Error("A task cannot move from ${existing.status.label} to ${newStatus.label}.")
        }
        val now = timeProvider.now()
        val updated = TaskWorkflow.withStatus(existing, newStatus, now).dirty(now)
        taskDao.upsert(updated.toEntity())
        syncScheduler.requestSync()
        DataResult.Success(updated)
    }

    override suspend fun addComment(taskId: String, text: String, actor: Employee): DataResult<TaskComment> = guarded {
        val existing = loadTask(taskId) ?: return@guarded DataResult.Error("Task not found.")
        if (!TaskRules.canComment(actor, existing)) return@guarded DataResult.Error("You cannot comment on this task.")
        val clean = text.trim()
        if (clean.isEmpty()) return@guarded DataResult.Error("Write a comment first.")
        if (clean.length > AppConstants.MAX_COMMENT_LENGTH) {
            return@guarded DataResult.Error("Comments can be at most ${AppConstants.MAX_COMMENT_LENGTH} characters.")
        }
        val comment = TaskComment(newId(), taskId, actor.id, clean, timeProvider.now(), SyncState.PENDING_CREATE)
        commentDao.upsert(comment.toEntity())
        syncScheduler.requestSync()
        DataResult.Success(comment)
    }

    override suspend fun submitForApproval(taskId: String, actor: Employee): DataResult<Task> = guarded {
        val existing = loadTask(taskId) ?: return@guarded DataResult.Error("Task not found.")
        if (!TaskRules.canSubmit(actor, existing)) {
            return@guarded DataResult.Error("Only the assignee can submit a task that is in progress.")
        }
        val now = timeProvider.now()
        val updated = TaskWorkflow.submitted(existing, now).dirty(now)
        val record = ApprovalRecord(newId(), taskId, actor.id, ApprovalDecision.SUBMITTED, "", now, SyncState.PENDING_CREATE)
        tx.inTransaction {
            taskDao.upsert(updated.toEntity())
            approvalDao.upsert(record.toEntity())
            notificationDao.upsert(
                NotificationFactory.taskSubmitted(updated, existing.createdById, actor.fullName, now, newId()).toEntity()
            )
        }
        syncScheduler.requestSync()
        DataResult.Success(updated)
    }

    override suspend fun reviewTask(
        taskId: String, decision: ApprovalDecision, feedback: String, actor: Employee
    ): DataResult<Task> = guarded {
        val existing = loadTask(taskId) ?: return@guarded DataResult.Error("Task not found.")
        if (!TaskRules.canReview(actor, existing)) {
            return@guarded DataResult.Error("Only managers can review tasks that are pending approval.")
        }
        if (decision == ApprovalDecision.SUBMITTED) return@guarded DataResult.Error("Choose approve or reject.")
        if (decision == ApprovalDecision.REJECTED && feedback.isBlank()) {
            return@guarded DataResult.Error("Please explain what needs to change before rejecting.")
        }
        val now = timeProvider.now()
        val updated = TaskWorkflow.reviewed(existing, decision, now).dirty(now)
        val record = ApprovalRecord(newId(), taskId, actor.id, decision, feedback.trim(), now, SyncState.PENDING_CREATE)
        tx.inTransaction {
            taskDao.upsert(updated.toEntity())
            approvalDao.upsert(record.toEntity())
            notificationDao.upsert(NotificationFactory.taskReviewed(updated, decision, feedback, now, newId()).toEntity())
        }
        syncScheduler.requestSync()
        DataResult.Success(updated)
    }

    // ---------- Helpers ----------

    private suspend fun loadTask(id: String): Task? =
        taskDao.getById(id)?.toDomain()?.takeIf { it.syncState != SyncState.PENDING_DELETE }

    /** Marks the task as changed locally. A row not yet sent to the server stays "create". */
    private fun Task.dirty(now: Long): Task = copy(
        updatedAt = now,
        syncState = if (syncState == SyncState.PENDING_CREATE) SyncState.PENDING_CREATE else SyncState.PENDING_UPDATE
    )
}
