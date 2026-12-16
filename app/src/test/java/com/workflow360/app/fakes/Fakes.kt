package com.workflow360.app.fakes

import com.workflow360.app.core.DataResult
import com.workflow360.app.data.repository.AuthRepository
import com.workflow360.app.data.repository.EmployeeRepository
import com.workflow360.app.data.repository.TaskRepository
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory stand-ins for the real repositories, so ViewModels are tested without Room or Retrofit. */

class FakeAuthRepository(
    initialUser: Employee? = null,
    private val accounts: Map<String, Pair<String, Employee>> = emptyMap()
) : AuthRepository {
    private val user = MutableStateFlow(initialUser)
    var loginAttempts = 0
        private set

    override val currentUser: Flow<Employee?> = user

    override suspend fun login(email: String, password: String): DataResult<Employee> {
        loginAttempts++
        val match = accounts[email.trim()]
        return if (match != null && match.first == password) {
            user.value = match.second
            DataResult.Success(match.second)
        } else {
            DataResult.Error("Invalid email or password.")
        }
    }

    override suspend fun logout() {
        user.value = null
    }
}

class FakeEmployeeRepository(employees: List<Employee>) : EmployeeRepository {
    private val all = MutableStateFlow(employees)
    override fun observeEmployees(): Flow<List<Employee>> = all
    override fun observeEmployee(id: String): Flow<Employee?> = all.map { list -> list.firstOrNull { it.id == id } }
}

class FakeTaskRepository(initial: List<Task> = emptyList(), private val nowMs: Long = 0L) : TaskRepository {
    val tasks = MutableStateFlow(initial)
    val createdDrafts = mutableListOf<TaskDraft>()
    val updatedDrafts = mutableListOf<Pair<String, TaskDraft>>()

    override fun observeAllTasks(): Flow<List<Task>> = tasks
    override fun observeTasksForEmployee(employeeId: String): Flow<List<Task>> =
        tasks.map { list -> list.filter { it.assigneeId == employeeId } }
    override fun observePendingApprovals(): Flow<List<Task>> =
        tasks.map { list -> list.filter { it.status == TaskStatus.PENDING_APPROVAL } }
    override fun observeAllApprovals(): Flow<List<ApprovalRecord>> = MutableStateFlow(emptyList())
    override fun observeTaskDetails(taskId: String): Flow<TaskDetails?> = tasks.map { list ->
        list.firstOrNull { it.id == taskId }?.let { TaskDetails(it, null, null, emptyList(), emptyList()) }
    }

    override suspend fun createTask(draft: TaskDraft, actor: Employee): DataResult<Task> {
        if (!TaskRules.canCreate(actor)) return DataResult.Error("Only managers can create tasks.")
        createdDrafts += draft
        val task = Task(
            "new-${createdDrafts.size}", draft.title, draft.description, draft.priority, TaskStatus.TODO,
            draft.assigneeId, actor.id, draft.dueDate, 0, null, nowMs, nowMs, SyncState.PENDING_CREATE
        )
        tasks.value = tasks.value + task
        return DataResult.Success(task)
    }

    override suspend fun updateTask(taskId: String, draft: TaskDraft, actor: Employee): DataResult<Task> {
        updatedDrafts += taskId to draft
        val existing = tasks.value.firstOrNull { it.id == taskId } ?: return DataResult.Error("Task not found.")
        val updated = existing.copy(title = draft.title, priority = draft.priority, assigneeId = draft.assigneeId, dueDate = draft.dueDate)
        tasks.value = tasks.value.map { if (it.id == taskId) updated else it }
        return DataResult.Success(updated)
    }

    override suspend fun deleteTask(taskId: String, actor: Employee): DataResult<Unit> {
        tasks.value = tasks.value.filterNot { it.id == taskId }
        return DataResult.Success(Unit)
    }

    override suspend fun updateProgress(taskId: String, progress: Int, actor: Employee): DataResult<Task> =
        change(taskId) { TaskWorkflow.withProgress(it, progress, nowMs) }

    override suspend fun changeStatus(taskId: String, newStatus: TaskStatus, actor: Employee): DataResult<Task> =
        change(taskId) { TaskWorkflow.withStatus(it, newStatus, nowMs) }

    override suspend fun addComment(taskId: String, text: String, actor: Employee): DataResult<TaskComment> =
        DataResult.Success(TaskComment("c1", taskId, actor.id, text, nowMs, SyncState.PENDING_CREATE))

    override suspend fun submitForApproval(taskId: String, actor: Employee): DataResult<Task> =
        change(taskId) { TaskWorkflow.submitted(it, nowMs) }

    override suspend fun reviewTask(taskId: String, decision: ApprovalDecision, feedback: String, actor: Employee): DataResult<Task> =
        change(taskId) { TaskWorkflow.reviewed(it, decision, nowMs) }

    private fun change(taskId: String, transform: (Task) -> Task): DataResult<Task> {
        val existing = tasks.value.firstOrNull { it.id == taskId } ?: return DataResult.Error("Task not found.")
        val updated = transform(existing)
        tasks.value = tasks.value.map { if (it.id == taskId) updated else it }
        return DataResult.Success(updated)
    }
}
