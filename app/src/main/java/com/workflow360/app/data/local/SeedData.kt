package com.workflow360.app.data.local

import com.workflow360.app.core.DateUtils
import com.workflow360.app.core.Hashing
import com.workflow360.app.data.local.entity.AnnouncementEntity
import com.workflow360.app.data.local.entity.ApprovalRecordEntity
import com.workflow360.app.data.local.entity.EmployeeEntity
import com.workflow360.app.data.local.entity.NotificationEntity
import com.workflow360.app.data.local.entity.TaskCommentEntity
import com.workflow360.app.data.local.entity.TaskEntity
import com.workflow360.app.domain.model.ApprovalDecision
import com.workflow360.app.domain.model.NotificationType
import com.workflow360.app.domain.model.Priority
import com.workflow360.app.domain.model.Role
import com.workflow360.app.domain.model.SyncState
import com.workflow360.app.domain.model.TaskStatus
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.ZoneId

/**
 * Demo data used the first time the app runs, so it works even before the server is reachable.
 * It mirrors Backend/seed.js (same ids, names and relative dates). Dates are relative to "now"
 * so there is always an overdue task and a task due soon.
 */
class DatabaseSeeder(private val db: AppDatabase) {
    private val mutex = Mutex()

    /** Inserts the demo data once. Safe to call many times and from several coroutines. */
    suspend fun ensureSeeded(nowMs: Long = System.currentTimeMillis()) = mutex.withLock {
        if (db.employeeDao().count() > 0) return@withLock
        val data = SeedData.build(nowMs)
        db.employeeDao().upsertAll(data.employees)
        db.taskDao().upsertAll(data.tasks)
        db.taskCommentDao().upsertAll(data.comments)
        db.approvalDao().upsertAll(data.approvals)
        db.announcementDao().upsertAll(data.announcements)
        db.notificationDao().upsertAll(data.notifications)
    }
}

class SeedBundle(
    val employees: List<EmployeeEntity>,
    val tasks: List<TaskEntity>,
    val comments: List<TaskCommentEntity>,
    val approvals: List<ApprovalRecordEntity>,
    val announcements: List<AnnouncementEntity>,
    val notifications: List<NotificationEntity>
)

object SeedData {

    fun build(nowMs: Long): SeedBundle {
        val zone = ZoneId.systemDefault()

        // A moment [offsetDays] from today at [hour]:00 local time.
        fun dayAt(offsetDays: Int, hour: Int): Long =
            Instant.ofEpochMilli(nowMs + offsetDays * DateUtils.DAY_MS).atZone(zone)
                .withHour(hour).withMinute(0).withSecond(0).withNano(0).toInstant().toEpochMilli()

        // End of a day (23:59:59): how due dates are stored.
        fun dueEnd(offsetDays: Int): Long = DateUtils.endOfDay(nowMs + offsetDays * DateUtils.DAY_MS)

        val employees = listOf(
            EmployeeEntity("emp-1", "Maya Chen", "maya.chen@workflow360.demo", Role.MANAGER,
                "Operations", "Operations Manager", Hashing.sha256Hex("Manager@123")),
            EmployeeEntity("emp-2", "Daniel Okafor", "daniel.okafor@workflow360.demo", Role.EMPLOYEE,
                "Engineering", "Software Developer", Hashing.sha256Hex("Employee@123")),
            EmployeeEntity("emp-3", "Priya Nair", "priya.nair@workflow360.demo", Role.EMPLOYEE,
                "Marketing", "Marketing Specialist", Hashing.sha256Hex("Employee@123")),
            EmployeeEntity("emp-4", "Lucas Moreau", "lucas.moreau@workflow360.demo", Role.EMPLOYEE,
                "Finance", "Financial Analyst", Hashing.sha256Hex("Employee@123"))
        )

        fun task(
            id: String, title: String, description: String, priority: Priority, status: TaskStatus,
            assignee: String, dueOffset: Int, progress: Int, createdOffset: Int, completedOffset: Int? = null
        ) = TaskEntity(
            id = id, title = title, description = description, priority = priority, status = status,
            assigneeId = assignee, createdById = "emp-1", dueDate = dueEnd(dueOffset), progress = progress,
            completedAt = completedOffset?.let { dayAt(it, 15) },
            createdAt = dayAt(createdOffset, 9),
            updatedAt = completedOffset?.let { dayAt(it, 15) } ?: dayAt(-1, 11),
            syncState = SyncState.SYNCED
        )

        val tasks = listOf(
            task("task-1", "Prepare Q4 budget summary", "Consolidate department budgets into a one-page summary for leadership.", Priority.HIGH, TaskStatus.IN_PROGRESS, "emp-4", 2, 60, -8),
            task("task-2", "Fix login timeout bug", "Users on slow networks are logged out during sign-in. Reproduce, fix and add a retry.", Priority.CRITICAL, TaskStatus.IN_PROGRESS, "emp-2", -1, 40, -10),
            task("task-3", "Design holiday campaign banners", "Create three banner sizes for the year-end campaign.", Priority.MEDIUM, TaskStatus.TODO, "emp-3", 5, 0, -2),
            task("task-4", "Update onboarding checklist", "Refresh the new-hire checklist with the current tools and contacts.", Priority.LOW, TaskStatus.TODO, "emp-4", 10, 0, -1),
            task("task-5", "Client presentation deck", "Finish the slides for Thursday's client review.", Priority.HIGH, TaskStatus.PENDING_APPROVAL, "emp-3", 1, 100, -9),
            task("task-6", "Migrate API docs to new portal", "Move all endpoint documentation to the new developer portal.", Priority.MEDIUM, TaskStatus.COMPLETED, "emp-2", -3, 100, -14, -4),
            task("task-7", "Reconcile vendor invoices", "Match November vendor invoices against purchase orders.", Priority.HIGH, TaskStatus.TODO, "emp-4", -2, 0, -7),
            task("task-8", "Security patch review", "Review and approve the monthly dependency security patches.", Priority.HIGH, TaskStatus.PENDING_APPROVAL, "emp-2", 0, 100, -6),
            task("task-9", "Social media content calendar", "Plan two weeks of posts across all channels.", Priority.LOW, TaskStatus.COMPLETED, "emp-3", -1, 100, -12, -2),
            task("task-10", "Quarterly team survey analysis", "Summarise survey results and highlight three action items.", Priority.MEDIUM, TaskStatus.COMPLETED, "emp-4", -5, 100, -15, -6),
            task("task-11", "Set up staging server", "Provision the staging environment and document access.", Priority.MEDIUM, TaskStatus.COMPLETED, "emp-2", -1, 100, -11, -1)
        )

        val s = SyncState.SYNCED
        val comments = listOf(
            TaskCommentEntity("cmt-1", "task-2", "emp-1", "This is blocking the demo, please prioritise.", dayAt(-3, 10), s),
            TaskCommentEntity("cmt-2", "task-2", "emp-2", "Reproduced it on a throttled connection. Working on a fix.", dayAt(-3, 14), s),
            TaskCommentEntity("cmt-3", "task-1", "emp-4", "Marketing and Engineering figures are in; waiting on Operations.", dayAt(-1, 16), s)
        )

        val approvals = listOf(
            ApprovalRecordEntity("appr-1", "task-2", "emp-2", ApprovalDecision.SUBMITTED, "", dayAt(-3, 16), s),
            ApprovalRecordEntity("appr-2", "task-2", "emp-1", ApprovalDecision.REJECTED,
                "The timeout still reproduces on slow networks. Please add retry handling and re-test.", dayAt(-2, 9), s),
            ApprovalRecordEntity("appr-3", "task-6", "emp-2", ApprovalDecision.SUBMITTED, "", dayAt(-5, 11), s),
            ApprovalRecordEntity("appr-4", "task-6", "emp-1", ApprovalDecision.APPROVED, "Looks great, thanks.", dayAt(-4, 15), s),
            ApprovalRecordEntity("appr-5", "task-5", "emp-3", ApprovalDecision.SUBMITTED, "", dayAt(-1, 16), s),
            ApprovalRecordEntity("appr-6", "task-8", "emp-2", ApprovalDecision.SUBMITTED, "", dayAt(-1, 17), s)
        )

        val announcements = listOf(
            AnnouncementEntity("ann-1", "Year-end deadlines",
                "All expense reports and open approvals must be completed before the holiday break. Please review your task lists this week.",
                "emp-1", true, dayAt(-1, 9), s),
            AnnouncementEntity("ann-2", "New expense policy",
                "Starting next month, expenses above \$500 need manager pre-approval.", "emp-1", false, dayAt(-4, 13), s),
            AnnouncementEntity("ann-3", "Team town hall on Friday",
                "Join us at 2 PM for the quarterly update and Q&A.", "emp-1", false, dayAt(-6, 10), s)
        )

        val notifications = listOf(
            NotificationEntity("notif-1", "emp-1", NotificationType.TASK_SUBMITTED,
                "Priya Nair submitted \"Client presentation deck\" for approval.", "task-5", false, dayAt(-1, 16), s),
            NotificationEntity("notif-2", "emp-1", NotificationType.TASK_SUBMITTED,
                "Daniel Okafor submitted \"Security patch review\" for approval.", "task-8", false, dayAt(-1, 17), s),
            NotificationEntity("notif-3", "emp-2", NotificationType.TASK_REJECTED,
                "\"Fix login timeout bug\" was rejected. Check the feedback and resubmit.", "task-2", false, dayAt(-2, 9), s),
            NotificationEntity("notif-4", "emp-2", NotificationType.TASK_OVERDUE,
                "\"Fix login timeout bug\" is overdue.", "task-2", false, dayAt(0, 8), s),
            NotificationEntity("notif-5", "emp-4", NotificationType.TASK_OVERDUE,
                "\"Reconcile vendor invoices\" is overdue.", "task-7", false, dayAt(0, 8), s),
            NotificationEntity("notif-6", "emp-3", NotificationType.TASK_ASSIGNED,
                "You were assigned \"Design holiday campaign banners\".", "task-3", true, dayAt(-2, 9), s)
        )
        return SeedBundle(employees, tasks, comments, approvals, announcements, notifications)
    }
}
