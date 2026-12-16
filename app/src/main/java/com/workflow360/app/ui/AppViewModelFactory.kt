package com.workflow360.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.workflow360.app.di.AppContainer
import com.workflow360.app.ui.analytics.AnalyticsViewModel
import com.workflow360.app.ui.announcements.AnnouncementsViewModel
import com.workflow360.app.ui.approvals.ApprovalsViewModel
import com.workflow360.app.ui.dashboard.DashboardViewModel
import com.workflow360.app.ui.login.LoginViewModel
import com.workflow360.app.ui.notifications.NotificationsViewModel
import com.workflow360.app.ui.profile.ProfileViewModel
import com.workflow360.app.ui.tasks.TaskDetailViewModel
import com.workflow360.app.ui.tasks.TaskFormViewModel
import com.workflow360.app.ui.tasks.TaskListViewModel

/**
 * Creates ViewModels from the AppContainer (manual dependency injection).
 * [taskId] is only needed for the task detail and task form screens.
 */
class AppViewModelFactory(
    private val container: AppContainer,
    private val taskId: String? = null
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val c = container
        val viewModel: ViewModel = when {
            modelClass.isAssignableFrom(MainViewModel::class.java) ->
                MainViewModel(c.authRepository, c.notificationRepository, c.taskRepository)
            modelClass.isAssignableFrom(LoginViewModel::class.java) -> LoginViewModel(c.authRepository)
            modelClass.isAssignableFrom(DashboardViewModel::class.java) ->
                DashboardViewModel(c.authRepository, c.taskRepository, c.employeeRepository, c.announcementRepository, c.syncRepository)
            modelClass.isAssignableFrom(TaskListViewModel::class.java) ->
                TaskListViewModel(c.authRepository, c.taskRepository, c.employeeRepository)
            modelClass.isAssignableFrom(TaskDetailViewModel::class.java) ->
                TaskDetailViewModel(requireNotNull(taskId) { "taskId is required" }, c.authRepository, c.taskRepository, c.employeeRepository)
            modelClass.isAssignableFrom(TaskFormViewModel::class.java) ->
                TaskFormViewModel(taskId, c.authRepository, c.taskRepository, c.employeeRepository)
            modelClass.isAssignableFrom(ApprovalsViewModel::class.java) ->
                ApprovalsViewModel(c.authRepository, c.taskRepository, c.employeeRepository)
            modelClass.isAssignableFrom(AnnouncementsViewModel::class.java) ->
                AnnouncementsViewModel(c.authRepository, c.announcementRepository, c.employeeRepository)
            modelClass.isAssignableFrom(AnalyticsViewModel::class.java) ->
                AnalyticsViewModel(c.authRepository, c.taskRepository, c.employeeRepository)
            modelClass.isAssignableFrom(NotificationsViewModel::class.java) ->
                NotificationsViewModel(c.authRepository, c.notificationRepository)
            modelClass.isAssignableFrom(ProfileViewModel::class.java) ->
                ProfileViewModel(c.authRepository, c.settingsRepository, c.syncRepository)
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
        return viewModel as T
    }
}
