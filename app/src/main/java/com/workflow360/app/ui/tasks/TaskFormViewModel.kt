package com.workflow360.app.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.workflow360.app.core.DataResult
import com.workflow360.app.core.DateUtils
import com.workflow360.app.core.SystemTimeProvider
import com.workflow360.app.core.TimeProvider
import com.workflow360.app.data.repository.AuthRepository
import com.workflow360.app.data.repository.EmployeeRepository
import com.workflow360.app.data.repository.TaskRepository
import com.workflow360.app.domain.TaskRules
import com.workflow360.app.domain.model.Employee
import com.workflow360.app.domain.model.Priority
import com.workflow360.app.domain.model.Role
import com.workflow360.app.domain.model.TaskDraft
import com.workflow360.app.domain.model.TaskDraftErrors
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TaskFormState(
    val title: String = "",
    val description: String = "",
    val priority: Priority = Priority.MEDIUM,
    val assigneeId: String = "",
    val dueDate: Long? = null,
    val errors: TaskDraftErrors = TaskDraftErrors(),
    val employees: List<Employee> = emptyList(),
    val isEdit: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val loadError: String? = null
)

/** Create (taskId = null) or edit a task. Validation lives in TaskRules; the form only shows its messages. */
class TaskFormViewModel(
    private val taskId: String?,
    private val auth: AuthRepository,
    private val tasks: TaskRepository,
    employees: EmployeeRepository,
    private val timeProvider: TimeProvider = SystemTimeProvider
) : ViewModel() {

    private val _state = MutableStateFlow(TaskFormState(isEdit = taskId != null, isLoading = taskId != null))
    val state: StateFlow<TaskFormState> = _state.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _saved = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val saved: SharedFlow<Unit> = _saved.asSharedFlow()

    private var originalDueDate: Long? = null

    init {
        viewModelScope.launch {
            employees.observeEmployees().collect { list ->
                _state.update { it.copy(employees = list.filter { e -> e.role == Role.EMPLOYEE }) }
            }
        }
        if (taskId != null) {
            viewModelScope.launch {
                val details = tasks.observeTaskDetails(taskId).first()
                if (details == null) {
                    _state.update { it.copy(isLoading = false, loadError = "This task no longer exists.") }
                } else {
                    val t = details.task
                    originalDueDate = t.dueDate
                    _state.update {
                        it.copy(
                            title = t.title, description = t.description, priority = t.priority,
                            assigneeId = t.assigneeId, dueDate = t.dueDate, isLoading = false
                        )
                    }
                }
            }
        }
    }

    fun onTitleChange(v: String) = _state.update { it.copy(title = v, errors = it.errors.copy(title = null)) }
    fun onDescriptionChange(v: String) = _state.update { it.copy(description = v, errors = it.errors.copy(description = null)) }
    fun onPriorityChange(v: Priority) = _state.update { it.copy(priority = v) }
    fun onAssigneeChange(id: String) = _state.update { it.copy(assigneeId = id, errors = it.errors.copy(assignee = null)) }

    /** [pickerUtcMillis] is the raw value from Material's DatePicker. */
    fun onDueDateSelected(pickerUtcMillis: Long) = _state.update {
        it.copy(dueDate = DateUtils.endOfDayFromPickerMillis(pickerUtcMillis), errors = it.errors.copy(dueDate = null))
    }

    fun save() {
        val s = _state.value
        if (s.isSaving) return
        val due = s.dueDate
        if (due == null) {
            _state.update { it.copy(errors = TaskRules.validateDraft(draftOf(s, timeProvider.now()), timeProvider.now()).copy(dueDate = "Choose a due date.")) }
            return
        }
        val draft = draftOf(s, due)
        val errors = TaskRules.validateDraft(draft, timeProvider.now(), allowPastDueDate = taskId != null && due == originalDueDate)
        if (!errors.isValid) {
            _state.update { it.copy(errors = errors) }
            return
        }
        _state.update { it.copy(isSaving = true, errors = TaskDraftErrors()) }
        viewModelScope.launch {
            val actor = auth.currentUser.first()
            if (actor == null) {
                _state.update { it.copy(isSaving = false) }
                return@launch
            }
            val result = if (taskId == null) tasks.createTask(draft, actor) else tasks.updateTask(taskId, draft, actor)
            _state.update { it.copy(isSaving = false) }
            when (result) {
                is DataResult.Success -> _saved.emit(Unit)
                is DataResult.Error -> _messages.emit(result.message)
            }
        }
    }

    private fun draftOf(s: TaskFormState, dueDate: Long) =
        TaskDraft(s.title, s.description, s.priority, s.assigneeId, dueDate)
}
