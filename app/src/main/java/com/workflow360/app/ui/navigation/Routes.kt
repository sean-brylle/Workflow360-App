package com.workflow360.app.ui.navigation

/** Every navigation destination in the app. */
object Routes {
    const val LOGIN = "login"
    const val DASHBOARD = "dashboard"
    const val TASKS = "tasks"
    const val APPROVALS = "approvals"
    const val ANNOUNCEMENTS = "announcements"
    const val ANALYTICS = "analytics"
    const val NOTIFICATIONS = "notifications"
    const val PROFILE = "profile"

    const val ARG_TASK_ID = "taskId"
    const val TASK_DETAIL = "task/{$ARG_TASK_ID}"
    const val TASK_FORM = "task_form?$ARG_TASK_ID={$ARG_TASK_ID}"   // taskId is optional: absent = create

    fun taskDetail(taskId: String) = "task/$taskId"
    fun taskForm(taskId: String? = null) =
        if (taskId == null) "task_form" else "task_form?$ARG_TASK_ID=$taskId"
}
