package com.workflow360.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.workflow360.app.WorkFlowApp
import com.workflow360.app.core.DataResult
import com.workflow360.app.notification.NotificationHelper
import kotlinx.coroutines.flow.first

/**
 * Background synchronisation (push local changes, pull server data).
 * After pulling, notifications that are new for the signed-in user are shown as system notifications.
 *
 * Coroutines vs WorkManager: a coroutine lives only while the app process lives; WorkManager
 * guarantees the job runs later, even if the app was closed, as soon as its constraints are met.
 */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as WorkFlowApp).container
        val user = container.authRepository.currentUser.first()

        val knownIds = user?.let {
            container.notificationRepository.observeForUser(it.id).first().map { n -> n.id }.toSet()
        } ?: emptySet()

        return when (container.syncRepository.syncNow()) {
            is DataResult.Success -> {
                if (user != null && container.settingsRepository.notificationsEnabled.first()) {
                    val helper = NotificationHelper(applicationContext)
                    container.notificationRepository.observeForUser(user.id).first()
                        .filter { !it.isRead && it.id !in knownIds }
                        .forEach { helper.show(it) }
                }
                Result.success()
            }
            // Offline or server problem: try again later with WorkManager's back-off, but not forever.
            is DataResult.Error -> if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}
