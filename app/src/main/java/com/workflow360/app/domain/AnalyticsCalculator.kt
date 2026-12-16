package com.workflow360.app.domain

import com.workflow360.app.core.DateUtils
import com.workflow360.app.domain.model.AnalyticsSummary
import com.workflow360.app.domain.model.DailyCount
import com.workflow360.app.domain.model.DashboardCounts
import com.workflow360.app.domain.model.Employee
import com.workflow360.app.domain.model.EmployeePerformance
import com.workflow360.app.domain.model.Role
import com.workflow360.app.domain.model.Task
import com.workflow360.app.domain.model.TaskStatus

/** Turns a list of tasks into the numbers shown on the dashboard and analytics screens. */
object AnalyticsCalculator {

    fun dashboardCounts(tasks: List<Task>, nowMs: Long): DashboardCounts = DashboardCounts(
        todo = tasks.count { it.status == TaskStatus.TODO },
        inProgress = tasks.count { it.status == TaskStatus.IN_PROGRESS },
        awaitingApproval = tasks.count { it.status == TaskStatus.PENDING_APPROVAL },
        completed = tasks.count { it.status == TaskStatus.COMPLETED },
        overdue = tasks.count { TaskRules.isOverdue(it, nowMs) }
    )

    fun summarize(tasks: List<Task>, employees: List<Employee>, nowMs: Long): AnalyticsSummary {
        val counts = dashboardCounts(tasks, nowMs)
        val rate = if (tasks.isEmpty()) 0f else counts.completed.toFloat() / tasks.size

        val perEmployee = employees
            .filter { it.role == Role.EMPLOYEE }
            .map { emp ->
                val mine = tasks.filter { it.assigneeId == emp.id }
                EmployeePerformance(
                    employee = emp,
                    assigned = mine.size,
                    completed = mine.count { it.status == TaskStatus.COMPLETED },
                    overdue = mine.count { TaskRules.isOverdue(it, nowMs) }
                )
            }
            .sortedByDescending { it.completed }

        // One bar per day for the last 7 days (oldest first, today last).
        val last7 = (6 downTo 0).map { daysAgo ->
            val day = nowMs - daysAgo * DateUtils.DAY_MS
            val start = DateUtils.startOfDay(day)
            val end = DateUtils.endOfDay(day)
            DailyCount(
                label = DateUtils.dayLabel(day),
                count = tasks.count { t -> t.completedAt != null && t.completedAt in start..end }
            )
        }
        return AnalyticsSummary(tasks.size, counts, rate, perEmployee, last7)
    }
}
