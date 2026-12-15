package com.workflow360.app.di

import com.workflow360.app.data.repository.AnnouncementRepository
import com.workflow360.app.data.repository.AuthRepository
import com.workflow360.app.data.repository.EmployeeRepository
import com.workflow360.app.data.repository.NotificationRepository
import com.workflow360.app.data.repository.SettingsRepository
import com.workflow360.app.data.repository.SyncRepository
import com.workflow360.app.data.repository.TaskRepository

/**
 * Manual dependency injection: one object that owns every repository.
 * DefaultAppContainer builds the real Room + Retrofit repositories; tests use fakes.
 * ViewModels only ever see these interfaces.
 */
interface AppContainer {
    val authRepository: AuthRepository
    val employeeRepository: EmployeeRepository
    val taskRepository: TaskRepository
    val announcementRepository: AnnouncementRepository
    val notificationRepository: NotificationRepository
    val syncRepository: SyncRepository
    val settingsRepository: SettingsRepository
}
