package com.workflow360.app.data.repository

import com.workflow360.app.core.DataResult
import com.workflow360.app.domain.model.ApprovalDecision
import com.workflow360.app.domain.model.ApprovalRecord
import com.workflow360.app.domain.model.Employee
import com.workflow360.app.domain.model.Task
import com.workflow360.app.domain.model.TaskComment
import com.workflow360.app.domain.model.TaskDetails
import com.workflow360.app.domain.model.TaskDraft
import com.workflow360.app.domain.model.TaskStatus
import kotlinx.coroutines.flow.Flow

/**
 * Single source of truth for tasks. Reads come from Room; writes go to Room first
 * (marked pending) and are pushed to the server later by the sync worker.
 * Every write receives the acting employee so permissions are enforced here,
 * not only in the UI.
 */
interface TaskRepository {
    fun observeAllTasks(): Flow<List<Task>>
    fun observeTasksForEmployee(employeeId: String): Flow<List<Task>>
    fun observePendingApprovals(): Flow<List<Task>>
    fun observeTaskDetails(taskId: String): Flow<TaskDetails?>

    /** Every approval decision across all tasks, newest first (the approval history). */
    fun observeAllApprovals(): Flow<List<ApprovalRecord>>

    suspend fun createTask(draft: TaskDraft, actor: Employee): DataResult<Task>
    suspend fun updateTask(taskId: String, draft: TaskDraft, actor: Employee): DataResult<Task>
    suspend fun deleteTask(taskId: String, actor: Employee): DataResult<Unit>

    /** Employee action: sets progress 0..100. A first progress > 0 moves TODO to IN_PROGRESS. */
    suspend fun updateProgress(taskId: String, progress: Int, actor: Employee): DataResult<Task>

    /** Only TODO <-> IN_PROGRESS are allowed here; approval states use the two methods below. */
    suspend fun changeStatus(taskId: String, newStatus: TaskStatus, actor: Employee): DataResult<Task>

    suspend fun addComment(taskId: String, text: String, actor: Employee): DataResult<TaskComment>

    /** Employee action: IN_PROGRESS -> PENDING_APPROVAL (progress becomes 100). */
    suspend fun submitForApproval(taskId: String, actor: Employee): DataResult<Task>

    /** Manager action: APPROVED -> COMPLETED, REJECTED -> IN_PROGRESS. Feedback is required when rejecting. */
    suspend fun reviewTask(
        taskId: String,
        decision: ApprovalDecision,
        feedback: String,
        actor: Employee
    ): DataResult<Task>
}
