package com.workflow360.app.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.workflow360.app.core.DataResult
import com.workflow360.app.core.DateUtils
import com.workflow360.app.core.SystemTimeProvider
import com.workflow360.app.core.TimeProvider
import com.workflow360.app.core.UiState
import com.workflow360.app.data.repository.AuthRepository
import com.workflow360.app.data.repository.EmployeeRepository
import com.workflow360.app.data.repository.TaskRepository
import com.workflow360.app.domain.TaskRules
import com.workflow360.app.domain.model.ApprovalDecision
import com.workflow360.app.domain.model.Employee
import com.workflow360.app.domain.model.TaskDetails
import com.workflow360.app.domain.model.TaskStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Everything the detail screen needs, including which buttons the current user may see. */
data class TaskDetailUi(
    val details: TaskDetails,
    val names: Map<String, String>,
    val isOverdue: Boolean,
    val dueText: String,
    val canEdit: Boolean,
    val canDelete: Boolean,
    val canUpdateProgress: Boolean,
    val canSubmit: Boolean,
    val canReview: Boolean,
    val canComment: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
class TaskDetailViewModel(
    private val taskId: String,
    private val auth: AuthRepository,
    private val tasks: TaskRepository,
    employees: EmployeeRepository,
    private val timeProvider: TimeProvider = SystemTimeProvider
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _deleted = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val deleted: SharedFlow<Unit> = _deleted.asSharedFlow()

    val state: StateFlow<UiState<TaskDetailUi>> = auth.currentUser
        .flatMapLatest<Employee?, UiState<TaskDetailUi>> { user ->
            if (user == null) {
                flowOf(UiState.Loading)
            } else {
                combine(tasks.observeTaskDetails(taskId), employees.observeEmployees()) { details, staff ->
                    if (details == null) {
                        UiState.Empty
                    } else {
                        val now = timeProvider.now()
                        val task = details.task
                        UiState.Success(
                            TaskDetailUi(
                                details = details,
                                names = staff.associate { it.id to it.fullName },
                                isOverdue = TaskRules.isOverdue(task, now),
                                dueText = DateUtils.formatRelativeDue(task.dueDate, now),
                                canEdit = TaskRules.canEdit(user, task),
                                canDelete = TaskRules.canDelete(user, task),
                                canUpdateProgress = TaskRules.canUpdateProgress(user, task),
                                canSubmit = TaskRules.canSubmit(user, task),
                                canReview = TaskRules.canReview(user, task),
                                canComment = TaskRules.canComment(user, task)
                            )
                        )
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun updateProgress(progress: Int) = act { tasks.updateProgress(taskId, progress, it) }
    fun startTask() = act("Task started.") { tasks.changeStatus(taskId, TaskStatus.IN_PROGRESS, it) }
    fun moveBackToTodo() = act("Moved back to To do.") { tasks.changeStatus(taskId, TaskStatus.TODO, it) }
    fun submit() = act("Submitted for approval.") { tasks.submitForApproval(taskId, it) }
    fun addComment(text: String) = act("Comment added.") { tasks.addComment(taskId, text, it) }
    fun approve() = act("Task approved.") { tasks.reviewTask(taskId, ApprovalDecision.APPROVED, "", it) }
    fun reject(feedback: String) = act("Task sent back to the employee.") {
        tasks.reviewTask(taskId, ApprovalDecision.REJECTED, feedback, it)
    }

    fun delete() {
        viewModelScope.launch {
            val actor = auth.currentUser.first() ?: return@launch
            when (val result = tasks.deleteTask(taskId, actor)) {
                is DataResult.Success -> _deleted.emit(Unit)
                is DataResult.Error -> _messages.emit(result.message)
            }
        }
    }

    /** Runs a repository action as the signed-in user and reports the outcome as a snackbar message. */
    private fun act(successMessage: String? = null, block: suspend (Employee) -> DataResult<*>) {
        viewModelScope.launch {
            val actor = auth.currentUser.first() ?: return@launch
            when (val result = block(actor)) {
                is DataResult.Error -> _messages.emit(result.message)
                is DataResult.Success -> successMessage?.let { _messages.emit(it) }
            }
        }
    }
}
