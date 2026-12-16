package com.workflow360.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.workflow360.app.WorkFlowApp
import com.workflow360.app.core.AppConstants
import com.workflow360.app.domain.model.TaskStatus
import com.workflow360.app.work.WorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Handles the buttons on a task notification ("Start task", "Snooze 1 h").
 *
 * How it works:
 *  - NotificationHelper puts an explicit PendingIntent for this class on each button.
 *  - The receiver is declared in the manifest with exported="false", so only this app can reach it.
 *  - onReceive must finish within seconds, so goAsync() keeps the broadcast alive while a
 *    coroutine does the database work; pendingResult.finish() is always called afterwards.
 *  - The action is checked against a fixed list and the task change goes through TaskRepository,
 *    which re-checks that the signed-in user is allowed to do it.
 */
class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val taskId = intent.getStringExtra(AppConstants.EXTRA_TASK_ID) ?: return
        val notificationId = intent.getStringExtra(AppConstants.EXTRA_NOTIFICATION_ID)
        if (action != AppConstants.ACTION_MARK_IN_PROGRESS && action != AppConstants.ACTION_SNOOZE_REMINDER) return

        val pendingResult = goAsync()
        val app = context.applicationContext as WorkFlowApp
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (action) {
                    AppConstants.ACTION_MARK_IN_PROGRESS -> {
                        val user = app.container.authRepository.currentUser.first()
                        if (user != null) {
                            app.container.taskRepository.changeStatus(taskId, TaskStatus.IN_PROGRESS, user)
                        }
                    }
                    AppConstants.ACTION_SNOOZE_REMINDER -> WorkScheduler(app).scheduleSnooze(taskId)
                }
                notificationId?.let { NotificationManagerCompat.from(context).cancel(it.hashCode()) }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
