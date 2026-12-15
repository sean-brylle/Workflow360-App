package com.workflow360.app.core

/** App-wide constants. Notification action names and extra keys form the contract
 *  between NotificationHelper (creates the PendingIntents) and NotificationActionReceiver. */
object AppConstants {
    const val PREFS_NAME = "workflow360_prefs"
    const val KEY_SESSION_USER_ID = "session_user_id"
    const val KEY_THEME_MODE = "theme_mode"
    const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
    const val KEY_LAST_SYNC = "last_sync_time"

    const val CHANNEL_TASKS = "workflow360_tasks"
    const val CHANNEL_DEADLINES = "workflow360_deadlines"

    const val ACTION_MARK_IN_PROGRESS = "com.workflow360.app.action.MARK_IN_PROGRESS"
    const val ACTION_SNOOZE_REMINDER = "com.workflow360.app.action.SNOOZE_REMINDER"
    const val EXTRA_TASK_ID = "com.workflow360.app.extra.TASK_ID"
    const val EXTRA_NOTIFICATION_ID = "com.workflow360.app.extra.NOTIFICATION_ID"

    const val WORK_PERIODIC_SYNC = "workflow360_periodic_sync"
    const val WORK_DEADLINE_CHECK = "workflow360_deadline_check"
    const val WORK_PUSH_PENDING = "workflow360_push_pending"

    // WorkManager's minimum repeat interval is 15 minutes.
    const val SYNC_INTERVAL_MINUTES = 15L
    const val DEADLINE_CHECK_INTERVAL_MINUTES = 15L
    const val DEADLINE_WARNING_HOURS = 48L
    const val SNOOZE_MINUTES = 60L

    const val MIN_TITLE_LENGTH = 3
    const val MAX_TITLE_LENGTH = 80
    const val MAX_DESCRIPTION_LENGTH = 500
    const val MAX_COMMENT_LENGTH = 300
}

/** Seeded demo accounts (see Backend/seed.js and SeedData.kt). Shown on the login screen as hints. */
object DemoAccounts {
    const val MANAGER_EMAIL = "maya.chen@workflow360.demo"
    const val MANAGER_PASSWORD = "Manager@123"
    const val EMPLOYEE_EMAIL = "daniel.okafor@workflow360.demo"
    const val EMPLOYEE_PASSWORD = "Employee@123"
}
