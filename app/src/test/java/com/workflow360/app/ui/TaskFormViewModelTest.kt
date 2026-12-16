package com.workflow360.app.ui

import com.workflow360.app.TestData
import com.workflow360.app.TestData.DAY
import com.workflow360.app.TestData.NOW
import com.workflow360.app.core.DateUtils
import com.workflow360.app.core.TimeProvider
import com.workflow360.app.domain.model.Priority
import com.workflow360.app.fakes.FakeAuthRepository
import com.workflow360.app.fakes.FakeEmployeeRepository
import com.workflow360.app.fakes.FakeTaskRepository
import com.workflow360.app.fakes.MainDispatcherRule
import com.workflow360.app.ui.tasks.TaskFormViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TaskFormViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val tasks = FakeTaskRepository()
    private val staff = FakeEmployeeRepository(listOf(TestData.manager, TestData.employee, TestData.otherEmployee))

    @Before fun setUp() = TestData.useUtc()

    private fun newViewModel(user: com.workflow360.app.domain.model.Employee = TestData.manager) =
        TaskFormViewModel(null, FakeAuthRepository(user), tasks, staff, TimeProvider { NOW })

    @Test fun assigneeListContainsOnlyEmployees() {
        val vm = newViewModel()
        assertEquals(listOf(TestData.employee.id, TestData.otherEmployee.id), vm.state.value.employees.map { it.id })
    }

    @Test fun emptyFormShowsFieldErrorsAndDoesNotSave() {
        val vm = newViewModel()
        vm.save()
        val errors = vm.state.value.errors
        assertNotNull(errors.title)
        assertNotNull(errors.assignee)
        assertNotNull(errors.dueDate)
        assertTrue(tasks.createdDrafts.isEmpty())
    }

    @Test fun pastDueDateIsRejected() {
        val vm = newViewModel()
        vm.onTitleChange("Prepare report")
        vm.onAssigneeChange(TestData.employee.id)
        vm.onDueDateSelected(DateUtils.toPickerMillis(NOW - 5 * DAY))
        vm.save()
        assertNotNull(vm.state.value.errors.dueDate)
        assertTrue(tasks.createdDrafts.isEmpty())
    }

    @Test fun editingAFieldClearsItsError() {
        val vm = newViewModel()
        vm.save()
        vm.onTitleChange("Prepare report")
        assertNull(vm.state.value.errors.title)
    }

    @Test fun validFormCreatesTheTaskAndReportsSaved() = runTest {
        val vm = newViewModel()
        var saved = false
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.saved.collect { saved = true } }

        vm.onTitleChange("  Prepare report ")
        vm.onPriorityChange(Priority.HIGH)
        vm.onAssigneeChange(TestData.employee.id)
        vm.onDueDateSelected(DateUtils.toPickerMillis(NOW + 3 * DAY))
        vm.save()

        assertEquals(1, tasks.createdDrafts.size)
        assertEquals(Priority.HIGH, tasks.createdDrafts.first().priority)
        assertEquals(TestData.employee.id, tasks.createdDrafts.first().assigneeId)
        assertTrue(saved)
        assertFalse(vm.state.value.isSaving)
    }

    @Test fun employeesCannotCreateTasksThroughTheRepository() = runTest {
        val vm = newViewModel(TestData.employee)
        val messages = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.messages.collect { messages += it } }

        vm.onTitleChange("Prepare report")
        vm.onAssigneeChange(TestData.employee.id)
        vm.onDueDateSelected(DateUtils.toPickerMillis(NOW + 3 * DAY))
        vm.save()

        assertEquals(listOf("Only managers can create tasks."), messages)
        assertTrue(tasks.createdDrafts.isEmpty())
    }
}
