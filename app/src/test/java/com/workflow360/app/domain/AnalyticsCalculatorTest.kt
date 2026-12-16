package com.workflow360.app.domain

import com.workflow360.app.TestData
import com.workflow360.app.TestData.DAY
import com.workflow360.app.TestData.NOW
import com.workflow360.app.TestData.employee
import com.workflow360.app.TestData.manager
import com.workflow360.app.TestData.otherEmployee
import com.workflow360.app.domain.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class AnalyticsCalculatorTest {

    @Before fun setUp() = TestData.useUtc()

    private val tasks = listOf(
        TestData.task("1", status = TaskStatus.TODO),
        TestData.task("2", status = TaskStatus.IN_PROGRESS, dueDate = NOW - DAY),
        TestData.task("3", status = TaskStatus.PENDING_APPROVAL),
        TestData.task("4", status = TaskStatus.COMPLETED, completedAt = NOW - DAY, assigneeId = otherEmployee.id),
        TestData.task("5", status = TaskStatus.COMPLETED, completedAt = NOW, assigneeId = otherEmployee.id)
    )

    @Test fun dashboardCountsEachStatusAndDerivedOverdue() {
        val counts = AnalyticsCalculator.dashboardCounts(tasks, NOW)
        assertEquals(1, counts.todo)
        assertEquals(1, counts.inProgress)
        assertEquals(1, counts.awaitingApproval)
        assertEquals(2, counts.completed)
        assertEquals(1, counts.overdue)
    }

    @Test fun summaryCompletionRate() {
        val summary = AnalyticsCalculator.summarize(tasks, listOf(manager, employee, otherEmployee), NOW)
        assertEquals(5, summary.totalTasks)
        assertEquals(0.4f, summary.completionRate, 0.0001f)
    }

    @Test fun emptyListGivesZeroRate() {
        assertEquals(0f, AnalyticsCalculator.summarize(emptyList(), emptyList(), NOW).completionRate, 0f)
    }

    @Test fun perEmployeeIgnoresManagersAndSortsByCompleted() {
        val summary = AnalyticsCalculator.summarize(tasks, listOf(manager, employee, otherEmployee), NOW)
        assertEquals(listOf(otherEmployee.id, employee.id), summary.perEmployee.map { it.employee.id })
        val daniel = summary.perEmployee.first { it.employee.id == employee.id }
        assertEquals(3, daniel.assigned)
        assertEquals(0, daniel.completed)
        assertEquals(1, daniel.overdue)
    }

    @Test fun lastSevenDaysBucketsCompletions() {
        val days = AnalyticsCalculator.summarize(tasks, listOf(employee, otherEmployee), NOW).completedLast7Days
        assertEquals(7, days.size)
        assertEquals(1, days.last().count)          // today
        assertEquals(1, days[5].count)              // yesterday
        assertEquals(0, days.first().count)
    }
}
