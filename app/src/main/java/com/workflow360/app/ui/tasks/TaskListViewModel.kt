package com.workflow360.app.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.workflow360.app.core.SystemTimeProvider
import com.workflow360.app.core.TimeProvider
import com.workflow360.app.core.UiState
import com.workflow360.app.data.repository.AuthRepository
import com.workflow360.app.data.repository.EmployeeRepository
import com.workflow360.app.data.repository.TaskRepository
import com.workflow360.app.domain.TaskRules
import com.workflow360.app.domain.model.Employee
import com.workflow360.app.domain.model.Priority
import com.workflow360.app.domain.model.Role
import com.workflow360.app.domain.model.TaskStatus
import com.workflow360.app.ui.components.TaskSummary
import com.workflow360.app.ui.components.toSummary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

enum class TaskFilter(val label: String) {
    ALL("All"), TODO("To do"), IN_PROGRESS("In progress"),
    PENDING("Pending approval"), COMPLETED("Completed"), OVERDUE("Overdue")
}

data class TaskListUi(
    val items: List<TaskSummary>,
    val isManager: Boolean,
    val totalCount: Int
)

/** Task list with free-text search plus status and priority filters. Managers see all tasks, employees their own. */
@OptIn(ExperimentalCoroutinesApi::class)
class TaskListViewModel(
    auth: AuthRepository,
    tasks: TaskRepository,
    employees: EmployeeRepository,
    private val timeProvider: TimeProvider = SystemTimeProvider
) : ViewModel() {

    private val _query = MutableStateFlow("")
    private val _filter = MutableStateFlow(TaskFilter.ALL)
    private val _priority = MutableStateFlow<Priority?>(null)

    val query: StateFlow<String> = _query.asStateFlow()
    val filter: StateFlow<TaskFilter> = _filter.asStateFlow()
    val priority: StateFlow<Priority?> = _priority.asStateFlow()

    fun onQueryChange(value: String) { _query.value = value }
    fun onFilterChange(value: TaskFilter) { _filter.value = value }
    fun onPriorityChange(value: Priority?) { _priority.value = value }

    /** Drives the "New task" button, which must stay visible for managers even when the list is empty. */
    val isManager: StateFlow<Boolean> = auth.currentUser
        .map { it?.role == Role.MANAGER }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val state: StateFlow<UiState<TaskListUi>> = auth.currentUser
        .flatMapLatest<Employee?, UiState<TaskListUi>> { user ->
            if (user == null) {
                flowOf(UiState.Loading)
            } else {
                val source = if (user.role == Role.MANAGER) tasks.observeAllTasks() else tasks.observeTasksForEmployee(user.id)
                combine(source, employees.observeEmployees(), _query, _filter, _priority) { all, staff, q, f, p ->
                    if (all.isEmpty()) {
                        UiState.Empty
                    } else {
                        val now = timeProvider.now()
                        val names = staff.associate { it.id to it.fullName }
                        val needle = q.trim().lowercase()
                        val visible = all
                            .filter { task ->
                                when (f) {
                                    TaskFilter.ALL -> true
                                    TaskFilter.TODO -> task.status == TaskStatus.TODO
                                    TaskFilter.IN_PROGRESS -> task.status == TaskStatus.IN_PROGRESS
                                    TaskFilter.PENDING -> task.status == TaskStatus.PENDING_APPROVAL
                                    TaskFilter.COMPLETED -> task.status == TaskStatus.COMPLETED
                                    TaskFilter.OVERDUE -> TaskRules.isOverdue(task, now)
                                }
                            }
                            .filter { p == null || it.priority == p }
                            .filter {
                                needle.isEmpty() || it.title.lowercase().contains(needle) ||
                                    it.description.lowercase().contains(needle) ||
                                    (names[it.assigneeId]?.lowercase()?.contains(needle) == true)
                            }
                            // Open work first (soonest deadline on top), finished work last.
                            .sortedWith(compareBy<com.workflow360.app.domain.model.Task> { it.status == TaskStatus.COMPLETED }.thenBy { it.dueDate })
                            .map { it.toSummary(names, now) }
                        UiState.Success(TaskListUi(visible, user.role == Role.MANAGER, all.size))
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)
}
