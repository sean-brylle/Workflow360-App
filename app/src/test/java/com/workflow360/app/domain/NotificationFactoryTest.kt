package com.workflow360.app.domain

import com.workflow360.app.TestData
import com.workflow360.app.TestData.DAY
import com.workflow360.app.TestData.NOW
import com.workflow360.app.domain.model.ApprovalDecision
import com.workflow360.app.domain.model.NotificationType
import com.workflow360.app.domain.model.SyncState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NotificationFactoryTest {

    @Before fun setUp() = TestData.useUtc()

    private val task = TestData.task(title = "Quarterly report")

    @Test fun assignmentGoesToTheAssignee() {
        val n = NotificationFactory.taskAssigned(task, TestData.employee.id, NOW, "n1")
        assertEquals(NotificationType.TASK_ASSIGNED, n.type)
        assertEquals(TestData.employee.id, n.recipientId)
        assertEquals(task.id, n.relatedTaskId)
        assertFalse(n.isRead)
        assertEquals(SyncState.PENDING_CREATE, n.syncState)
        assertTrue(n.message.contains("Quarterly report"))
    }

    @Test fun submissionGoesToTheManagerAndNamesTheEmployee() {
        val n = NotificationFactory.taskSubmitted(task, TestData.manager.id, "Daniel Okafor", NOW, "n2")
        assertEquals(NotificationType.TASK_SUBMITTED, n.type)
        assertEquals(TestData.manager.id, n.recipientId)
        assertTrue(n.message.contains("Daniel Okafor"))
    }

    @Test fun rejectionCarriesTheFeedback() {
        val n = NotificationFactory.taskReviewed(task, ApprovalDecision.REJECTED, " Add tests ", NOW, "n3")
        assertEquals(NotificationType.TASK_REJECTED, n.type)
        assertEquals(task.assigneeId, n.recipientId)
        assertTrue(n.message.contains("Add tests"))
    }

    @Test fun approvalIsReportedAsApproved() {
        val n = NotificationFactory.taskReviewed(task, ApprovalDecision.APPROVED, "", NOW, "n4")
        assertEquals(NotificationType.TASK_APPROVED, n.type)
    }

    @Test fun deadlineNoticeSwitchesToOverdue() {
        val soon = NotificationFactory.deadline(TestData.task(dueDate = NOW + DAY), NOW, "n5")
        val late = NotificationFactory.deadline(TestData.task(dueDate = NOW - DAY), NOW, "n6")
        assertEquals(NotificationType.DEADLINE_APPROACHING, soon.type)
        assertEquals(NotificationType.TASK_OVERDUE, late.type)
    }
}
