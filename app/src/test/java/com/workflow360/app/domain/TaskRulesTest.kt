package com.workflow360.app.domain

import com.workflow360.app.TestData
import com.workflow360.app.TestData.DAY
import com.workflow360.app.TestData.NOW
import com.workflow360.app.TestData.employee
import com.workflow360.app.TestData.manager
import com.workflow360.app.TestData.otherEmployee
import com.workflow360.app.domain.model.Priority
import com.workflow360.app.domain.model.TaskDraft
import com.workflow360.app.domain.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TaskRulesTest {

    @Before fun setUp() = TestData.useUtc()

    private fun draft(
        title: String = "Prepare report",
        description: String = "",
        assigneeId: String = employee.id,
        dueDate: Long = NOW + 2 * DAY
    ) = TaskDraft(title, description, Priority.HIGH, assigneeId, dueDate)

    // ---------- Task creation and validation ----------

    @Test fun validDraftHasNoErrors() {
        assertTrue(TaskRules.validateDraft(draft(), NOW).isValid)
    }

    @Test fun shortTitleIsRejected() {
        val errors = TaskRules.validateDraft(draft(title = "ab"), NOW)
        assertNotNull(errors.title)
        assertFalse(errors.isValid)
    }

    @Test fun titleIsTrimmedBeforeMeasuring() {
        assertNotNull(TaskRules.validateDraft(draft(title = "  a  "), NOW).title)
    }

    @Test fun tooLongTitleAndDescriptionAreRejected() {
        val errors = TaskRules.validateDraft(draft(title = "x".repeat(81), description = "y".repeat(501)), NOW)
        assertNotNull(errors.title)
        assertNotNull(errors.description)
    }

    @Test fun missingAssigneeIsRejected() {
        assertNotNull(TaskRules.validateDraft(draft(assigneeId = " "), NOW).assignee)
    }

    @Test fun pastDueDateIsRejectedUnlessAllowed() {
        val past = draft(dueDate = NOW - 2 * DAY)
        assertNotNull(TaskRules.validateDraft(past, NOW).dueDate)
        assertNull(TaskRules.validateDraft(past, NOW, allowPastDueDate = true).dueDate)
    }

    @Test fun dueTodayIsAccepted() {
        assertNull(TaskRules.validateDraft(draft(dueDate = NOW), NOW).dueDate)
    }

    // ---------- Status changes ----------

    @Test fun legalTransitions() {
        assertTrue(TaskRules.canTransition(TaskStatus.TODO, TaskStatus.IN_PROGRESS))
        assertTrue(TaskRules.canTransition(TaskStatus.IN_PROGRESS, TaskStatus.TODO))
        assertTrue(TaskRules.canTransition(TaskStatus.IN_PROGRESS, TaskStatus.PENDING_APPROVAL))
        assertTrue(TaskRules.canTransition(TaskStatus.PENDING_APPROVAL, TaskStatus.COMPLETED))
        assertTrue(TaskRules.canTransition(TaskStatus.PENDING_APPROVAL, TaskStatus.IN_PROGRESS))
    }

    @Test fun illegalTransitions() {
        assertFalse(TaskRules.canTransition(TaskStatus.TODO, TaskStatus.COMPLETED))
        assertFalse(TaskRules.canTransition(TaskStatus.TODO, TaskStatus.PENDING_APPROVAL))
        assertFalse(TaskRules.canTransition(TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED))
        assertFalse(TaskRules.canTransition(TaskStatus.COMPLETED, TaskStatus.IN_PROGRESS))
        assertFalse(TaskRules.canTransition(TaskStatus.TODO, TaskStatus.TODO))
    }

    // ---------- Overdue / due soon ----------

    @Test fun overdueIsDerivedFromDueDateAndStatus() {
        assertTrue(TaskRules.isOverdue(TestData.task(dueDate = NOW - 1), NOW))
        assertFalse(TaskRules.isOverdue(TestData.task(dueDate = NOW + 1), NOW))
        assertFalse(TaskRules.isOverdue(TestData.task(status = TaskStatus.COMPLETED, dueDate = NOW - DAY), NOW))
    }

    @Test fun dueSoonWindowIs48Hours() {
        assertTrue(TaskRules.isDueSoon(TestData.task(dueDate = NOW + DAY), NOW))
        assertFalse(TaskRules.isDueSoon(TestData.task(dueDate = NOW + 3 * DAY), NOW))
        assertFalse(TaskRules.isDueSoon(TestData.task(dueDate = NOW - DAY), NOW))   // overdue, not "soon"
    }

    // ---------- Permissions (approval logic) ----------

    @Test fun onlyManagersCreateEditAndDelete() {
        val task = TestData.task()
        assertTrue(TaskRules.canCreate(manager))
        assertFalse(TaskRules.canCreate(employee))
        assertTrue(TaskRules.canEdit(manager, task))
        assertFalse(TaskRules.canEdit(employee, task))
        assertTrue(TaskRules.canDelete(manager, task))
        assertFalse(TaskRules.canDelete(employee, task))
    }

    @Test fun employeesWorkOnlyOnTheirOwnOpenTasks() {
        val mine = TestData.task(status = TaskStatus.IN_PROGRESS)
        assertTrue(TaskRules.canUpdateProgress(employee, mine))
        assertFalse(TaskRules.canUpdateProgress(otherEmployee, mine))
        assertFalse(TaskRules.canUpdateProgress(manager, mine))
        assertFalse(TaskRules.canUpdateProgress(employee, mine.copy(status = TaskStatus.PENDING_APPROVAL)))
    }

    @Test fun submitNeedsAnInProgressTaskOwnedByTheEmployee() {
        assertTrue(TaskRules.canSubmit(employee, TestData.task(status = TaskStatus.IN_PROGRESS)))
        assertFalse(TaskRules.canSubmit(employee, TestData.task(status = TaskStatus.TODO)))
        assertFalse(TaskRules.canSubmit(otherEmployee, TestData.task(status = TaskStatus.IN_PROGRESS)))
    }

    @Test fun onlyManagersReviewPendingTasks() {
        val pending = TestData.task(status = TaskStatus.PENDING_APPROVAL)
        assertTrue(TaskRules.canReview(manager, pending))
        assertFalse(TaskRules.canReview(employee, pending))
        assertFalse(TaskRules.canReview(manager, TestData.task(status = TaskStatus.IN_PROGRESS)))
    }

    @Test fun commentingIsForManagersAndTheAssignee() {
        val task = TestData.task()
        assertTrue(TaskRules.canComment(manager, task))
        assertTrue(TaskRules.canComment(employee, task))
        assertFalse(TaskRules.canComment(otherEmployee, task))
    }

    @Test fun firstMessageFollowsFieldOrder() {
        val errors = TaskRules.validateDraft(draft(title = "", assigneeId = ""), NOW)
        assertEquals(errors.title, errors.firstMessage)
    }
}
