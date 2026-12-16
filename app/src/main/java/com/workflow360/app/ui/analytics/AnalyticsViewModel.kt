package com.workflow360.app.ui.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.workflow360.app.core.SystemTimeProvider
import com.workflow360.app.core.TimeProvider
import com.workflow360.app.core.UiState
import com.workflow360.app.data.repository.AuthRepository
import com.workflow360.app.data.repository.EmployeeRepository
import com.workflow360.app.data.repository.TaskRepository
import com.workflow360.app.domain.AnalyticsCalculator
import com.workflow360.app.domain.model.AnalyticsSummary
import com.workflow360.app.domain.model.Employee
import com.workflow360.app.domain.model.Role
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

data class AnalyticsData(val isManager: Boolean, val scopeLabel: String, val summary: AnalyticsSummary)

/** Managers see team analytics; employees see only their own productivity. */
@OptIn(ExperimentalCoroutinesApi::class)
class AnalyticsViewModel(
    auth: AuthRepository,
    tasks: TaskRepository,
    employees: EmployeeRepository,
    private val timeProvider: TimeProvider = SystemTimeProvider
) : ViewModel() {

    val state: StateFlow<UiState<AnalyticsData>> = auth.currentUser
        .flatMapLatest<Employee?, UiState<AnalyticsData>> { user ->
            if (user == null) {
                flowOf(UiState.Loading)
            } else {
                val isManager = user.role == Role.MANAGER
                val source = if (isManager) tasks.observeAllTasks() else tasks.observeTasksForEmployee(user.id)
                combine(source, employees.observeEmployees()) { taskList, staff ->
                    if (taskList.isEmpty()) {
                        UiState.Empty
                    } else {
                        val people = if (isManager) staff else staff.filter { it.id == user.id }
                        UiState.Success(
                            AnalyticsData(
                                isManager = isManager,
                                scopeLabel = if (isManager) "Whole team" else "Your tasks",
                                summary = AnalyticsCalculator.summarize(taskList, people, timeProvider.now())
                            )
                        )
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)
}
