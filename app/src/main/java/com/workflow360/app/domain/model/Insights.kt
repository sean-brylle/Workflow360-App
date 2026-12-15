package com.workflow360.app.domain.model

/** One recommendation produced by the Task Priority Assistant. */
data class PriorityRecommendation(
    val task: Task,
    val score: Int,
    val urgency: Urgency,
    val reason: String
)

/** The dashboard counters (plus tasks waiting for a manager). */
data class DashboardCounts(
    val todo: Int,
    val inProgress: Int,
    val awaitingApproval: Int,
    val completed: Int,
    val overdue: Int
)

data class EmployeePerformance(
    val employee: Employee,
    val assigned: Int,
    val completed: Int,
    val overdue: Int
) {
    val completionRate: Float
        get() = if (assigned == 0) 0f else completed.toFloat() / assigned
}

data class DailyCount(val label: String, val count: Int)

data class AnalyticsSummary(
    val totalTasks: Int,
    val counts: DashboardCounts,
    val completionRate: Float,              // 0f..1f
    val perEmployee: List<EmployeePerformance>,
    val completedLast7Days: List<DailyCount>
)

sealed interface SyncStatus {
    data object Idle : SyncStatus
    data object Syncing : SyncStatus
    data class Success(val at: Long) : SyncStatus
    data class Failed(val message: String) : SyncStatus
}
