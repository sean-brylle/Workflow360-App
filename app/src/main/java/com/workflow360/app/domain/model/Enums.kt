package com.workflow360.app.domain.model

enum class Role(val label: String) {
    EMPLOYEE("Employee"),
    MANAGER("Manager")
}

enum class Priority(val weight: Int, val label: String) {
    LOW(1, "Low"),
    MEDIUM(2, "Medium"),
    HIGH(3, "High"),
    CRITICAL(4, "Critical")
}

/** OVERDUE is not a status: it is derived (due date passed and not COMPLETED). */
enum class TaskStatus(val label: String) {
    TODO("To do"),
    IN_PROGRESS("In progress"),
    PENDING_APPROVAL("Pending approval"),
    COMPLETED("Completed")
}

enum class ApprovalDecision { SUBMITTED, APPROVED, REJECTED }

enum class NotificationType {
    TASK_ASSIGNED, DEADLINE_APPROACHING, TASK_OVERDUE,
    TASK_SUBMITTED, TASK_APPROVED, TASK_REJECTED, ANNOUNCEMENT
}

/** Offline-first bookkeeping: what must still be sent to the server for a row. */
enum class SyncState { SYNCED, PENDING_CREATE, PENDING_UPDATE, PENDING_DELETE }

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class Urgency { OVERDUE, DUE_SOON, UPCOMING, ON_TRACK }
