package com.workflow360.app.ui.approvals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.workflow360.app.core.DataResult
import com.workflow360.app.core.SystemTimeProvider
import com.workflow360.app.core.TimeProvider
import com.workflow360.app.core.UiState
import com.workflow360.app.data.repository.AuthRepository
import com.workflow360.app.data.repository.EmployeeRepository
import com.workflow360.app.data.repository.TaskRepository
import com.workflow360.app.domain.model.ApprovalDecision
import com.workflow360.app.domain.model.ApprovalRecord
import com.workflow360.app.domain.model.Employee
import com.workflow360.app.ui.components.TaskSummary
import com.workflow360.app.ui.components.toSummary
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HistoryItem(val record: ApprovalRecord, val taskTitle: String, val actorName: String)

data class ApprovalsData(
    val pending: List<TaskSummary>,
    val history: List<HistoryItem>
)

/** Manager's review queue plus the log of every approve/reject decision. */
class ApprovalsViewModel(
    private val auth: AuthRepository,
    private val tasks: TaskRepository,
    employees: EmployeeRepository,
    private val timeProvider: TimeProvider = SystemTimeProvider
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val state: StateFlow<UiState<ApprovalsData>> = combine(
        tasks.observePendingApprovals(),
        tasks.observeAllApprovals(),
        tasks.observeAllTasks(),
        employees.observeEmployees()
    ) { pending, approvals, allTasks, staff ->
        val now = timeProvider.now()
        val names = staff.associate { it.id to it.fullName }
        val titles = allTasks.associate { it.id to it.title }
        val decisions = approvals
            .filter { it.decision != ApprovalDecision.SUBMITTED }
            .map { HistoryItem(it, titles[it.taskId] ?: "Deleted task", names[it.actorId] ?: "Unknown") }
        UiState.Success(ApprovalsData(pending.map { it.toSummary(names, now) }, decisions)) as UiState<ApprovalsData>
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun approve(taskId: String) = review(taskId, ApprovalDecision.APPROVED, "", "Task approved.")
    fun reject(taskId: String, feedback: String) =
        review(taskId, ApprovalDecision.REJECTED, feedback, "Task sent back to the employee.")

    private fun review(taskId: String, decision: ApprovalDecision, feedback: String, success: String) {
        viewModelScope.launch {
            val actor: Employee = auth.currentUser.first() ?: return@launch
            when (val result = tasks.reviewTask(taskId, decision, feedback, actor)) {
                is DataResult.Success -> _messages.emit(success)
                is DataResult.Error -> _messages.emit(result.message)
            }
        }
    }
}
