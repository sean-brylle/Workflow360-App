package com.workflow360.app.ui

import com.workflow360.app.TestData
import com.workflow360.app.TestData.DAY
import com.workflow360.app.TestData.NOW
import com.workflow360.app.core.TimeProvider
import com.workflow360.app.core.UiState
import com.workflow360.app.domain.model.Priority
import com.workflow360.app.domain.model.TaskStatus
import com.workflow360.app.fakes.FakeAuthRepository
import com.workflow360.app.fakes.FakeEmployeeRepository
import com.workflow360.app.fakes.FakeTaskRepository
import com.workflow360.app.fakes.MainDispatcherRule
import com.workflow360.app.ui.tasks.TaskFilter
import com.workflow360.app.ui.tasks.TaskListUi
import com.workflow360.app.ui.tasks.TaskListViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class TaskListViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val tasks = FakeTaskRepository(
        listOf(
            TestData.task("a", title = "Budget summary", dueDate = NOW + 2 * DAY, priority = Priority.HIGH),
            TestData.task("b", title = "Fix login bug", dueDate = NOW - DAY, status = TaskStatus.IN_PROGRESS),
            TestData.task("c", title = "Old report", status = TaskStatus.COMPLETED, completedAt = NOW - DAY, dueDate = NOW - 3 * DAY),
            TestData.task("d", title = "Other person's task", assigneeId = TestData.otherEmployee.id)
        )
    )
    private val staff = FakeEmployeeRepository(listOf(TestData.manager, TestData.employee, TestData.otherEmployee))

    @Before fun setUp() = TestData.useUtc()

    private fun viewModel(user: com.workflow360.app.domain.model.Employee) =
        TaskListViewModel(FakeAuthRepository(user), tasks, staff, TimeProvider { NOW })

    private suspend fun TaskListViewModel.loaded(): TaskListUi =
        (state.first { it is UiState.Success } as UiState.Success<TaskListUi>).data

    @Test fun employeesSeeOnlyTheirOwnTasks() = runTest {
        val ui = viewModel(TestData.employee).loaded()
        assertEquals(setOf("a", "b", "c"), ui.items.map { it.task.id }.toSet())
    }

    @Test fun managersSeeEveryTask() = runTest {
        val ui = viewModel(TestData.manager).loaded()
        assertEquals(4, ui.items.size)
        assertTrue(ui.isManager)
    }

    @Test fun openTasksComeBeforeCompletedOnes() = runTest {
        val ui = viewModel(TestData.employee).loaded()
        assertEquals("c", ui.items.last().task.id)
    }

    @Test fun overdueFilterUsesTheDerivedOverdueState() = runTest {
        val vm = viewModel(TestData.employee)
        vm.onFilterChange(TaskFilter.OVERDUE)
        assertEquals(listOf("b"), vm.loaded().items.map { it.task.id })
    }

    @Test fun searchMatchesTitles() = runTest {
        val vm = viewModel(TestData.manager)
        vm.onQueryChange("login")
        assertEquals(listOf("b"), vm.loaded().items.map { it.task.id })
    }

    @Test fun priorityFilterNarrowsTheList() = runTest {
        val vm = viewModel(TestData.employee)
        vm.onPriorityChange(Priority.HIGH)
        assertEquals(listOf("a"), vm.loaded().items.map { it.task.id })
    }

    @Test fun noTasksAtAllIsTheEmptyState() = runTest {
        val vm = TaskListViewModel(FakeAuthRepository(TestData.employee), FakeTaskRepository(), staff, TimeProvider { NOW })
        assertEquals(UiState.Empty, vm.state.first { it !is UiState.Loading })
    }
}
