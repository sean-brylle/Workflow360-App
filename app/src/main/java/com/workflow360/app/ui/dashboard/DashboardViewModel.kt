package com.workflow360.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.workflow360.app.core.SystemTimeProvider
import com.workflow360.app.core.TimeProvider
import com.workflow360.app.core.UiState
import com.workflow360.app.data.repository.AnnouncementRepository
import com.workflow360.app.data.repository.AuthRepository
import com.workflow360.app.data.repository.EmployeeRepository
import com.workflow360.app.data.repository.SyncRepository
import com.workflow360.app.data.repository.TaskRepository
import com.workflow360.app.domain.AnalyticsCalculator
import com.workflow360.app.domain.TaskPriorityAssistant
import com.workflow360.app.domain.model.Announcement
import com.workflow360.app.domain.model.DashboardCounts
import com.workflow360.app.domain.model.Employee
import com.workflow360.app.domain.model.PriorityRecommendation
import com.workflow360.app.domain.model.Role
import com.workflow360.app.domain.model.SyncStatus
import com.workflow360.app.domain.model.Task
import com.workflow360.app.domain.model.TaskStatus
import com.workflow360.app.ui.components.TaskSummary
import com.workflow360.app.ui.components.toSummary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardData(
    val user: Employee,
    val counts: DashboardCounts,
    val completionRate: Float,
    val totalTasks: Int,
    val recommendations: List<PriorityRecommendation>,
    val upcoming: List<TaskSummary>,
    val recent: List<TaskSummary>,
    val importantAnnouncement: Announcement?
)

/**
 * Builds the dashboard for the signed-in user. Employees see their own tasks, managers see the whole team.
 * The Task Priority Assistant supplies the "what to do next" recommendations.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    auth: AuthRepository,
    tasks: TaskRepository,
    employees: EmployeeRepository,
    announcements: AnnouncementRepository,
    private val sync: SyncRepository,
    private val timeProvider: TimeProvider = SystemTimeProvider
) : ViewModel() {

    private val assistant = TaskPriorityAssistant(timeProvider)

    val state: StateFlow<UiState<DashboardData>> = auth.currentUser
        .flatMapLatest<Employee?, UiState<DashboardData>> { user ->
            if (user == null) {
                flowOf(UiState.Loading)
            } else {
                val source = if (user.role == Role.MANAGER) tasks.observeAllTasks() else tasks.observeTasksForEmployee(user.id)
                combine(source, employees.observeEmployees(), announcements.observeAnnouncements()) { taskList, staff, news ->
                    build(user, taskList, staff, news)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    val syncStatus: StateFlow<SyncStatus> = sync.status
    val isOnline: StateFlow<Boolean> = sync.isOnline

    fun syncNow() {
        viewModelScope.launch { sync.syncNow() }
    }

    private fun build(
        user: Employee,
        tasks: List<Task>,
        staff: List<Employee>,
        news: List<Announcement>
    ): UiState<DashboardData> {
        val now = timeProvider.now()
        val names = staff.associate { it.id to it.fullName }
        val counts = AnalyticsCalculator.dashboardCounts(tasks, now)
        val rate = if (tasks.isEmpty()) 0f else counts.completed.toFloat() / tasks.size
        return UiState.Success(
            DashboardData(
                user = user,
                counts = counts,
                completionRate = rate,
                totalTasks = tasks.size,
                recommendations = assistant.recommend(tasks, limit = 3),
                upcoming = tasks.filter { it.status != TaskStatus.COMPLETED }
                    .sortedBy { it.dueDate }.take(4).map { it.toSummary(names, now) },
                recent = tasks.sortedByDescending { it.updatedAt }.take(4).map { it.toSummary(names, now) },
                importantAnnouncement = news.firstOrNull { it.isImportant }
            )
        )
    }
}
