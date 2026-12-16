package com.workflow360.app.domain

import com.workflow360.app.TestData
import com.workflow360.app.TestData.NOW
import com.workflow360.app.domain.model.ApprovalDecision
import com.workflow360.app.domain.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TaskWorkflowTest {

    @Test fun firstProgressStartsATodoTask() {
        val updated = TaskWorkflow.withProgress(TestData.task(status = TaskStatus.TODO), 30, NOW + 5)
        assertEquals(TaskStatus.IN_PROGRESS, updated.status)
        assertEquals(30, updated.progress)
        assertEquals(NOW + 5, updated.updatedAt)
    }

    @Test fun progressIsClampedToZeroAndHundred() {
        val base = TestData.task(status = TaskStatus.IN_PROGRESS)
        assertEquals(100, TaskWorkflow.withProgress(base, 250, NOW).progress)
        assertEquals(0, TaskWorkflow.withProgress(base, -10, NOW).progress)
    }

    @Test fun zeroProgressDoesNotStartATask() {
        assertEquals(TaskStatus.TODO, TaskWorkflow.withProgress(TestData.task(), 0, NOW).status)
    }

    @Test fun submittingWaitsForApprovalAtFullProgress() {
        val submitted = TaskWorkflow.submitted(TestData.task(status = TaskStatus.IN_PROGRESS, progress = 70), NOW)
        assertEquals(TaskStatus.PENDING_APPROVAL, submitted.status)
        assertEquals(100, submitted.progress)
    }

    @Test fun approvalCompletesTheTask() {
        val pending = TestData.task(status = TaskStatus.PENDING_APPROVAL, progress = 100)
        val done = TaskWorkflow.reviewed(pending, ApprovalDecision.APPROVED, NOW)
        assertEquals(TaskStatus.COMPLETED, done.status)
        assertEquals(NOW, done.completedAt)
    }

    @Test fun rejectionReturnsTheTaskToTheEmployee() {
        val pending = TestData.task(status = TaskStatus.PENDING_APPROVAL, progress = 100, completedAt = null)
        val returned = TaskWorkflow.reviewed(pending, ApprovalDecision.REJECTED, NOW)
        assertEquals(TaskStatus.IN_PROGRESS, returned.status)
        assertEquals(90, returned.progress)
        assertNull(returned.completedAt)
    }

    @Test fun submittedIsNotAReviewDecision() {
        val result = runCatching {
            TaskWorkflow.reviewed(TestData.task(status = TaskStatus.PENDING_APPROVAL), ApprovalDecision.SUBMITTED, NOW)
        }
        assertNotNull(result.exceptionOrNull())
    }
}
