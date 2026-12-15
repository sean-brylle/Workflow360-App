package com.workflow360.app.di

import android.content.Context
import com.workflow360.app.BuildConfig
import com.workflow360.app.core.AppConstants
import com.workflow360.app.core.SystemTimeProvider
import com.workflow360.app.data.local.AppDatabase
import com.workflow360.app.data.local.DatabaseSeeder
import com.workflow360.app.data.local.RoomTransactionRunner
import com.workflow360.app.data.remote.ApiFactory
import com.workflow360.app.data.remote.NetworkMonitor
import com.workflow360.app.data.repository.AnnouncementRepository
import com.workflow360.app.data.repository.AuthRepository
import com.workflow360.app.data.repository.EmployeeRepository
import com.workflow360.app.data.repository.NotificationRepository
import com.workflow360.app.data.repository.SettingsRepository
import com.workflow360.app.data.repository.SyncRepository
import com.workflow360.app.data.repository.TaskRepository
import com.workflow360.app.data.repository.impl.AnnouncementRepositoryImpl
import com.workflow360.app.data.repository.impl.AuthRepositoryImpl
import com.workflow360.app.data.repository.impl.EmployeeRepositoryImpl
import com.workflow360.app.data.repository.impl.NotificationRepositoryImpl
import com.workflow360.app.data.repository.impl.SettingsRepositoryImpl
import com.workflow360.app.data.repository.impl.SyncRepositoryImpl
import com.workflow360.app.data.repository.impl.TaskRepositoryImpl
import com.workflow360.app.data.session.PrefsStore
import com.workflow360.app.data.session.SessionManager
import com.workflow360.app.work.WorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * Builds the real objects once and wires them together (manual dependency injection):
 *   Room database + DAOs  ->  repositories  <-  Retrofit API
 * The repositories are exposed only through their interfaces.
 */
class DefaultAppContainer(context: Context) : AppContainer {

    private val appContext = context.applicationContext
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val database = AppDatabase.build(appContext)
    private val prefsStore = PrefsStore(appContext.getSharedPreferences(AppConstants.PREFS_NAME, Context.MODE_PRIVATE))
    private val sessionManager = SessionManager(prefsStore)
    private val networkMonitor = NetworkMonitor(appContext).also { it.start() }
    private val api = ApiFactory.create(BuildConfig.BASE_URL, enableLogging = BuildConfig.DEBUG)
    private val scheduler = WorkScheduler(appContext)
    private val seeder = DatabaseSeeder(database)
    private val transactions = RoomTransactionRunner(database)

    override val authRepository: AuthRepository =
        AuthRepositoryImpl(database.employeeDao(), sessionManager, seeder, scheduler)

    override val employeeRepository: EmployeeRepository = EmployeeRepositoryImpl(database.employeeDao())

    override val taskRepository: TaskRepository = TaskRepositoryImpl(
        transactions, database.taskDao(), database.taskCommentDao(), database.approvalDao(),
        database.notificationDao(), database.employeeDao(), SystemTimeProvider, scheduler
    )

    override val announcementRepository: AnnouncementRepository = AnnouncementRepositoryImpl(
        transactions, database.announcementDao(), database.employeeDao(), database.notificationDao(),
        SystemTimeProvider, scheduler
    )

    override val notificationRepository: NotificationRepository =
        NotificationRepositoryImpl(database.notificationDao(), scheduler)

    override val syncRepository: SyncRepository = SyncRepositoryImpl(
        api, database.employeeDao(), database.taskDao(), database.taskCommentDao(), database.approvalDao(),
        database.announcementDao(), database.notificationDao(), sessionManager, prefsStore,
        networkMonitor, SystemTimeProvider
    )

    override val settingsRepository: SettingsRepository = SettingsRepositoryImpl(prefsStore)

    init {
        // Demo data must exist before the first screen reads the database.
        applicationScope.launch { seeder.ensureSeeded() }
        // When the connection comes back, push whatever was changed while offline.
        applicationScope.launch {
            networkMonitor.isOnline.drop(1).collect { online -> if (online) scheduler.requestSync() }
        }
    }
}
