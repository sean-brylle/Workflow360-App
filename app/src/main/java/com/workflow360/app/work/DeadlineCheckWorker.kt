package com.workflow360.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.workflow360.app.WorkFlowApp
import com.workflow360.app.core.AppConstants
import com.workflow360.app.core.DateUtils
import com.workflow360.app.domain.NotificationFactory
import com.workflow360.app.domain.TaskRules
import com.workflow360.app.domain.model.NotificationType
import com.workflow360.app.domain.model.TaskStatus
import com.workflow360.app.notification.NotificationHelper
import kotlinx.coroutines.flow.first
import java.util.UUID

/**
 * Scheduled deadline check. Looks at the signed-in employee's open tasks and raises a reminder for
 * each task that is overdue or due within 48 hours (at most one per task per day).
 * When started by "Snooze 1 h" it receives a task id and only re-checks that task.
 * Runs offline: it needs only the local database. WorkManager may delay it a little to save battery,
 * so reminders are "about on time", not exact alarms.
 */
class DeadlineCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as WorkFlowApp).container
        val user = container.authRepository.currentUser.first() ?: return Result.success()
        val onlyTaskId = inputData.getString(AppConstants.EXTRA_TASK_ID)
        val now = System.currentTimeMillis()

        val candidates = container.taskRepository.observeTasksForEmployee(user.id).first()
            .filter { it.status == TaskStatus.TODO || it.status == TaskStatus.IN_PROGRESS }
            .filter { TaskRules.isOverdue(it, now) || TaskRules.isDueSoon(it, now) }
            .filter { onlyTaskId == null || it.id == onlyTaskId }

        val existing = container.notificationRepository.observeForUser(user.id).first()
        val showSystemNotifications = container.settingsRepository.notificationsEnabled.first()
        val helper = NotificationHelper(applicationContext)

        for (task in candidates) {
            val type = if (TaskRules.isOverdue(task, now)) NotificationType.TASK_OVERDUE else NotificationType.DEADLINE_APPROACHING
            val alreadyToday = onlyTaskId == null && existing.any {
                it.relatedTaskId == task.id && it.type == type && now - it.createdAt < DateUtils.DAY_MS
            }
            if (alreadyToday) continue

            val notification = NotificationFactory.deadline(task, now, UUID.randomUUID().toString())
            container.notificationRepository.add(notification)
            if (showSystemNotifications) helper.show(notification)
        }
        return Result.success()
    }
}
