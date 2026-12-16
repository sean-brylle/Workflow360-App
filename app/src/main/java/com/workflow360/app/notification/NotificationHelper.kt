package com.workflow360.app.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.workflow360.app.MainActivity
import com.workflow360.app.R
import com.workflow360.app.core.AppConstants
import com.workflow360.app.domain.model.AppNotification
import com.workflow360.app.domain.model.NotificationType

/** Creates the notification channels and shows Android system notifications. */
class NotificationHelper(private val context: Context) {

    private val manager = NotificationManagerCompat.from(context)

    /** Channels let users control each kind of notification in system settings (required on Android 8+). */
    fun createChannels() {
        val tasks = NotificationChannel(
            AppConstants.CHANNEL_TASKS,
            context.getString(R.string.channel_tasks_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = context.getString(R.string.channel_tasks_description) }

        val deadlines = NotificationChannel(
            AppConstants.CHANNEL_DEADLINES,
            context.getString(R.string.channel_deadlines_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply { description = context.getString(R.string.channel_deadlines_description) }

        manager.createNotificationChannel(tasks)
        manager.createNotificationChannel(deadlines)
    }

    /** Android 13+ needs the POST_NOTIFICATIONS runtime permission; users can also block the app. */
    fun canPost(): Boolean {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        return granted && manager.areNotificationsEnabled()
    }

    @SuppressLint("MissingPermission") // canPost() performs the permission check
    fun show(notification: AppNotification) {
        if (!canPost()) return

        val isDeadline = notification.type == NotificationType.DEADLINE_APPROACHING ||
                notification.type == NotificationType.TASK_OVERDUE
        val channel = if (isDeadline) AppConstants.CHANNEL_DEADLINES else AppConstants.CHANNEL_TASKS

        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(titleFor(notification.type))
            .setContentText(notification.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notification.message))
            .setContentIntent(openAppIntent(notification))
            .setAutoCancel(true)
            .setPriority(if (isDeadline) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)

        // Action buttons only make sense for the employee who owns the task.
        val actionable = notification.relatedTaskId != null && when (notification.type) {
            NotificationType.TASK_ASSIGNED, NotificationType.DEADLINE_APPROACHING,
            NotificationType.TASK_OVERDUE, NotificationType.TASK_REJECTED -> true
            else -> false
        }
        if (actionable) {
            builder.addAction(
                0, context.getString(R.string.action_mark_in_progress),
                broadcastIntent(AppConstants.ACTION_MARK_IN_PROGRESS, notification, 1)
            )
            if (isDeadline) {
                builder.addAction(
                    0, context.getString(R.string.action_snooze),
                    broadcastIntent(AppConstants.ACTION_SNOOZE_REMINDER, notification, 2)
                )
            }
        }
        manager.notify(notification.id.hashCode(), builder.build())
    }

    private fun titleFor(type: NotificationType): String = when (type) {
        NotificationType.TASK_ASSIGNED -> "New task assigned"
        NotificationType.DEADLINE_APPROACHING -> "Deadline approaching"
        NotificationType.TASK_OVERDUE -> "Task overdue"
        NotificationType.TASK_SUBMITTED -> "Task submitted for approval"
        NotificationType.TASK_APPROVED -> "Task approved"
        NotificationType.TASK_REJECTED -> "Task needs changes"
        NotificationType.ANNOUNCEMENT -> "Company announcement"
    }

    /** Tapping the notification opens the app on the related task. */
    private fun openAppIntent(notification: AppNotification): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            notification.relatedTaskId?.let { putExtra(AppConstants.EXTRA_TASK_ID, it) }
        }
        return PendingIntent.getActivity(
            context, notification.id.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /**
     * Explicit broadcast aimed at our own receiver class (never an implicit/open broadcast) and
     * FLAG_IMMUTABLE so no other app can alter it. [slot] keeps each button's PendingIntent distinct.
     */
    private fun broadcastIntent(action: String, notification: AppNotification, slot: Int): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            putExtra(AppConstants.EXTRA_TASK_ID, notification.relatedTaskId)
            putExtra(AppConstants.EXTRA_NOTIFICATION_ID, notification.id)
        }
        return PendingIntent.getBroadcast(
            context, notification.id.hashCode() * 31 + slot, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
