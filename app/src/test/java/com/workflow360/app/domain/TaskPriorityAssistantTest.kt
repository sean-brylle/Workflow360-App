package com.workflow360.app.domain

import com.workflow360.app.TestData
import com.workflow360.app.TestData.DAY
import com.workflow360.app.TestData.NOW
import com.workflow360.app.core.TimeProvider
import com.workflow360.app.domain.model.Priority
import com.workflow360.app.domain.model.TaskStatus
import com.workflow360.app.domain.model.Urgency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TaskPriorityAssistantTest {

    private val assistant = TaskPriorityAssistant(TimeProvider { NOW })

    @Before fun setUp() = TestData.useUtc()

    @Test fun overdueWorkOutranksDistantHighPriorityWork() {
        val overdueLow = TestData.task("a", priority = Priority.LOW, dueDate = NOW - 2 * DAY)
        val farCritical = TestData.task("b", priority = Priority.CRITICAL, dueDate = NOW + 20 * DAY)
        val ranked = assistant.recommend(listOf(farCritical, overdueLow))
        assertEquals("a", ranked.first().task.id)
        assertEquals(Urgency.OVERDUE, ranked.first().urgency)
    }

    @Test fun completedAndPendingApprovalTasksAreNeverRecommended() {
        val tasks = listOf(
            TestData.task("done", status = TaskStatus.COMPLETED),
            TestData.task("waiting", status = TaskStatus.PENDING_APPROVAL),
            TestData.task("open", status = TaskStatus.IN_PROGRESS)
        )
        assertEquals(listOf("open"), assistant.recommend(tasks).map { it.task.id })
    }

    @Test fun nearerDeadlineWinsWhenPriorityIsEqual() {
        val soon = TestData.task("soon", priority = Priority.HIGH, dueDate = NOW + DAY / 2)
        val later = TestData.task("later", priority = Priority.HIGH, dueDate = NOW + 6 * DAY)
        assertEquals("soon", assistant.recommend(listOf(later, soon)).first().task.id)
    }

    @Test fun lowProgressNearDeadlineIsMoreUrgent() {
        val behind = TestData.task("behind", dueDate = NOW + 2 * DAY, progress = 10, status = TaskStatus.IN_PROGRESS)
        val ahead = TestData.task("ahead", dueDate = NOW + 2 * DAY, progress = 80, status = TaskStatus.IN_PROGRESS)
        assertEquals("behind", assistant.recommend(listOf(ahead, behind)).first().task.id)
    }

    @Test fun limitIsRespected() {
        val tasks = (1..6).map { TestData.task("t$it", dueDate = NOW + it * DAY) }
        assertEquals(3, assistant.recommend(tasks, limit = 3).size)
        assertEquals(1, assistant.recommend(tasks, limit = 1).size)
    }

    @Test fun reasonMentionsLateness() {
        val rec = assistant.evaluate(TestData.task(dueDate = NOW - 3 * DAY, priority = Priority.CRITICAL), NOW)
        assertTrue(rec.reason.contains("Overdue"))
        assertTrue(rec.reason.contains("Critical"))
    }

    @Test fun urgencyBands() {
        assertEquals(Urgency.DUE_SOON, assistant.evaluate(TestData.task(dueDate = NOW + DAY), NOW).urgency)
        assertEquals(Urgency.UPCOMING, assistant.evaluate(TestData.task(dueDate = NOW + 5 * DAY), NOW).urgency)
        assertEquals(Urgency.ON_TRACK, assistant.evaluate(TestData.task(dueDate = NOW + 30 * DAY), NOW).urgency)
    }

    @Test fun emptyInputGivesEmptyOutput() {
        assertTrue(assistant.recommend(emptyList()).isEmpty())
    }
}
