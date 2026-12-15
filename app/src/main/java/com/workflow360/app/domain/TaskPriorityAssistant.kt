package com.workflow360.app.domain

import com.workflow360.app.core.DateUtils
import com.workflow360.app.core.SystemTimeProvider
import com.workflow360.app.core.TimeProvider
import com.workflow360.app.domain.model.PriorityRecommendation
import com.workflow360.app.domain.model.Task
import com.workflow360.app.domain.model.TaskStatus
import com.workflow360.app.domain.model.Urgency

/**
 * Task Priority Assistant: a local, rule-based agent (no external AI service).
 *
 * Perceives:  each open task's priority, deadline, progress and status, plus the current time.
 * Decides:    gives every open task a score from fixed rules (below), then ranks the tasks.
 * Acts:       returns the top recommendations with a plain-language reason; the dashboard shows
 *             them and the deadline worker can reuse the same urgency classification.
 *
 * Scoring rules (higher = do it sooner):
 *  - Base: priority weight x 10 (Low 10 ... Critical 40)
 *  - Overdue: +50, plus +3 per day overdue (capped at 10 days)
 *  - Due within 24 h: +30; within 72 h: +15; within 7 days: +5
 *  - Due within 72 h but less than 50% done: +10 (at risk of being late)
 *  - Already started (IN_PROGRESS): +3 (finish what you started)
 * Completed tasks and tasks waiting for approval are never recommended.
 */
class TaskPriorityAssistant(private val timeProvider: TimeProvider = SystemTimeProvider) {

    fun recommend(tasks: List<Task>, limit: Int = 3): List<PriorityRecommendation> {
        val now = timeProvider.now()
        return tasks
            .filter { it.status == TaskStatus.TODO || it.status == TaskStatus.IN_PROGRESS }
            .map { evaluate(it, now) }
            .sortedWith(compareByDescending<PriorityRecommendation> { it.score }.thenBy { it.task.dueDate })
            .take(limit)
    }

    /** Scores one task. Public so tests (and the UI) can inspect a single decision. */
    fun evaluate(task: Task, nowMs: Long): PriorityRecommendation {
        var score = task.priority.weight * 10
        val msLeft = task.dueDate - nowMs
        val urgency: Urgency

        if (TaskRules.isOverdue(task, nowMs)) {
            val daysLate = DateUtils.calendarDaysBetween(task.dueDate, nowMs).coerceIn(0, 10)
            score += 50 + 3 * daysLate.toInt()
            urgency = Urgency.OVERDUE
        } else {
            urgency = when {
                msLeft <= 72 * DateUtils.HOUR_MS -> Urgency.DUE_SOON
                msLeft <= 7 * DateUtils.DAY_MS -> Urgency.UPCOMING
                else -> Urgency.ON_TRACK
            }
            score += when {
                msLeft <= DateUtils.DAY_MS -> 30
                msLeft <= 72 * DateUtils.HOUR_MS -> 15
                msLeft <= 7 * DateUtils.DAY_MS -> 5
                else -> 0
            }
            if (msLeft <= 72 * DateUtils.HOUR_MS && task.progress < 50) score += 10
        }
        if (task.status == TaskStatus.IN_PROGRESS) score += 3

        val reason = buildString {
            append(DateUtils.formatRelativeDue(task.dueDate, nowMs))
            append(" · ").append(task.priority.label).append(" priority")
            append(" · ").append(task.progress).append("% done")
        }
        return PriorityRecommendation(task, score, urgency, reason)
    }
}
