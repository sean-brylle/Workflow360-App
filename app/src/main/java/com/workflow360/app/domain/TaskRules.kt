package com.workflow360.app.domain

import com.workflow360.app.core.AppConstants
import com.workflow360.app.core.DateUtils
import com.workflow360.app.domain.model.ApprovalDecision
import com.workflow360.app.domain.model.Employee
import com.workflow360.app.domain.model.Role
import com.workflow360.app.domain.model.Task
import com.workflow360.app.domain.model.TaskDraft
import com.workflow360.app.domain.model.TaskDraftErrors
import com.workflow360.app.domain.model.TaskStatus

/**
 * Business rules for tasks: who may do what, which status changes are legal, and form validation.
 * Pure Kotlin (no Android classes) so it is covered by fast JUnit tests.
 * NOTE: these checks run inside the app. With JSON Server there is no server-side enforcement,
 * so this is a demonstration of role-based access, not production security.
 */
object TaskRules {

    // ---------- Validation ----------

    /**
     * Checks the create/edit form. [allowPastDueDate] is true when editing a task and the
     * due date was not changed (so an already-overdue task can still be edited).
     */
    fun validateDraft(draft: TaskDraft, nowMs: Long, allowPastDueDate: Boolean = false): TaskDraftErrors {
        val title = draft.title.trim()
        val titleError = when {
            title.length < AppConstants.MIN_TITLE_LENGTH ->
                "Title must be at least ${AppConstants.MIN_TITLE_LENGTH} characters."
            title.length > AppConstants.MAX_TITLE_LENGTH ->
                "Title must be at most ${AppConstants.MAX_TITLE_LENGTH} characters."
            else -> null
        }
        val descriptionError =
            if (draft.description.trim().length > AppConstants.MAX_DESCRIPTION_LENGTH)
                "Description must be at most ${AppConstants.MAX_DESCRIPTION_LENGTH} characters."
            else null
        val assigneeError = if (draft.assigneeId.isBlank()) "Select an employee." else null
        val dueError =
            if (!allowPastDueDate && DateUtils.endOfDay(draft.dueDate) < DateUtils.startOfDay(nowMs))
                "Due date cannot be in the past."
            else null
        return TaskDraftErrors(titleError, descriptionError, assigneeError, dueError)
    }

    // ---------- Status machine ----------

    /**
     * Legal moves: TODO <-> IN_PROGRESS, IN_PROGRESS -> PENDING_APPROVAL,
     * PENDING_APPROVAL -> COMPLETED (approved) or -> IN_PROGRESS (rejected).
     */
    fun canTransition(from: TaskStatus, to: TaskStatus): Boolean = when (from) {
        TaskStatus.TODO -> to == TaskStatus.IN_PROGRESS
        TaskStatus.IN_PROGRESS -> to == TaskStatus.TODO || to == TaskStatus.PENDING_APPROVAL
        TaskStatus.PENDING_APPROVAL -> to == TaskStatus.COMPLETED || to == TaskStatus.IN_PROGRESS
        TaskStatus.COMPLETED -> false
    }

    // ---------- Derived state ----------

    fun isOverdue(task: Task, nowMs: Long): Boolean =
        task.status != TaskStatus.COMPLETED && nowMs > task.dueDate

    /** Open task whose deadline is within [hours] (and not yet overdue). */
    fun isDueSoon(
        task: Task,
        nowMs: Long,
        hours: Long = AppConstants.DEADLINE_WARNING_HOURS
    ): Boolean =
        task.status != TaskStatus.COMPLETED &&
                !isOverdue(task, nowMs) &&
                task.dueDate - nowMs <= hours * DateUtils.HOUR_MS

    // ---------- Permissions ----------

    fun canCreate(actor: Employee): Boolean = actor.role == Role.MANAGER
    fun canEdit(actor: Employee, @Suppress("UNUSED_PARAMETER") task: Task): Boolean = actor.role == Role.MANAGER
    fun canDelete(actor: Employee, @Suppress("UNUSED_PARAMETER") task: Task): Boolean = actor.role == Role.MANAGER

    /** Employees work on their own open tasks only. */
    fun canUpdateProgress(actor: Employee, task: Task): Boolean =
        actor.role == Role.EMPLOYEE && task.assigneeId == actor.id &&
                (task.status == TaskStatus.TODO || task.status == TaskStatus.IN_PROGRESS)

    fun canSubmit(actor: Employee, task: Task): Boolean =
        actor.role == Role.EMPLOYEE && task.assigneeId == actor.id &&
                task.status == TaskStatus.IN_PROGRESS

    fun canReview(actor: Employee, task: Task): Boolean =
        actor.role == Role.MANAGER && task.status == TaskStatus.PENDING_APPROVAL

    fun canComment(actor: Employee, task: Task): Boolean =
        actor.role == Role.MANAGER || task.assigneeId == actor.id
}

/**
 * Pure state changes applied to a task. The repository calls these and then adds
 * bookkeeping (sync state). Each function returns a new Task; nothing is mutated.
 */
object TaskWorkflow {

    /** Sets progress (clamped to 0..100). The first progress on a TODO task starts it. */
    fun withProgress(task: Task, progress: Int, nowMs: Long): Task {
        val clamped = progress.coerceIn(0, 100)
        val status = if (task.status == TaskStatus.TODO && clamped > 0) TaskStatus.IN_PROGRESS else task.status
        return task.copy(progress = clamped, status = status, updatedAt = nowMs)
    }

    fun withStatus(task: Task, newStatus: TaskStatus, nowMs: Long): Task =
        task.copy(status = newStatus, updatedAt = nowMs)

    /** Employee hands the work in: waits for a manager, progress is 100%. */
    fun submitted(task: Task, nowMs: Long): Task =
        task.copy(status = TaskStatus.PENDING_APPROVAL, progress = 100, updatedAt = nowMs)

    /**
     * Manager decision. APPROVED completes the task; REJECTED sends it back to the employee
     * (IN_PROGRESS, progress 90 so the work visibly needs another pass).
     */
    fun reviewed(task: Task, decision: ApprovalDecision, nowMs: Long): Task = when (decision) {
        ApprovalDecision.APPROVED ->
            task.copy(status = TaskStatus.COMPLETED, progress = 100, completedAt = nowMs, updatedAt = nowMs)
        ApprovalDecision.REJECTED ->
            task.copy(status = TaskStatus.IN_PROGRESS, progress = 90, completedAt = null, updatedAt = nowMs)
        ApprovalDecision.SUBMITTED ->
            throw IllegalArgumentException("SUBMITTED is not a review decision.")
    }
}
