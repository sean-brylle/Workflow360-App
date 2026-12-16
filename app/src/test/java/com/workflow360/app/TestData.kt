package com.workflow360.app

import com.workflow360.app.core.DateUtils
import com.workflow360.app.domain.model.Employee
import com.workflow360.app.domain.model.Priority
import com.workflow360.app.domain.model.Role
import com.workflow360.app.domain.model.SyncState
import com.workflow360.app.domain.model.Task
import com.workflow360.app.domain.model.TaskStatus
import java.util.TimeZone

/** Shared fixtures for unit tests. */
object TestData {
    /** A fixed "now" (about midday UTC) so date maths in tests never depends on the real clock. */
    const val NOW = 1_800_014_400_000L
    const val DAY = DateUtils.DAY_MS

    val manager = Employee("emp-1", "Maya Chen", "maya@workflow360.demo", Role.MANAGER, "Operations", "Operations Manager")
    val employee = Employee("emp-2", "Daniel Okafor", "daniel@workflow360.demo", Role.EMPLOYEE, "Engineering", "Developer")
    val otherEmployee = Employee("emp-3", "Priya Nair", "priya@workflow360.demo", Role.EMPLOYEE, "Marketing", "Specialist")

    fun useUtc() = TimeZone.setDefault(TimeZone.getTimeZone("UTC"))

    fun task(
        id: String = "t1",
        title: String = "Sample task",
        status: TaskStatus = TaskStatus.TODO,
        priority: Priority = Priority.MEDIUM,
        assigneeId: String = employee.id,
        dueDate: Long = NOW + 3 * DAY,
        progress: Int = 0,
        completedAt: Long? = null,
        updatedAt: Long = NOW
    ) = Task(
        id = id, title = title, description = "", priority = priority, status = status,
        assigneeId = assigneeId, createdById = manager.id, dueDate = dueDate, progress = progress,
        completedAt = completedAt, createdAt = NOW - 10 * DAY, updatedAt = updatedAt, syncState = SyncState.SYNCED
    )
}
