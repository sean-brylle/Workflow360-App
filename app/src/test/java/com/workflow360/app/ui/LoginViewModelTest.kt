package com.workflow360.app.ui

import com.workflow360.app.TestData
import com.workflow360.app.core.DemoAccounts
import com.workflow360.app.fakes.FakeAuthRepository
import com.workflow360.app.fakes.MainDispatcherRule
import com.workflow360.app.ui.login.LoginViewModel
import com.workflow360.app.ui.login.validateEmail
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val auth = FakeAuthRepository(
        accounts = mapOf("daniel@workflow360.demo" to ("Employee@123" to TestData.employee))
    )

    @Test fun emailFormatIsChecked() {
        assertNotNull(validateEmail(""))
        assertNotNull(validateEmail("not-an-email"))
        assertNull(validateEmail("daniel@workflow360.demo"))
    }

    @Test fun invalidInputNeverReachesTheRepository() = runTest {
        val vm = LoginViewModel(auth)
        vm.onEmailChange("bad")
        vm.login()
        assertNotNull(vm.state.value.emailError)
        assertNotNull(vm.state.value.passwordError)
        assertEquals(0, auth.loginAttempts)
    }

    @Test fun wrongPasswordShowsAnError() = runTest {
        val vm = LoginViewModel(auth)
        vm.onEmailChange("daniel@workflow360.demo")
        vm.onPasswordChange("wrong")
        vm.login()
        assertEquals("Invalid email or password.", vm.state.value.errorMessage)
        assertFalse(vm.state.value.isLoading)
    }

    @Test fun successfulLoginStartsASession() = runTest {
        val vm = LoginViewModel(auth)
        vm.onEmailChange("daniel@workflow360.demo")
        vm.onPasswordChange("Employee@123")
        vm.login()
        assertEquals(TestData.employee, auth.currentUser.first())
        assertNull(vm.state.value.errorMessage)
    }

    @Test fun demoButtonsFillTheForm() {
        val vm = LoginViewModel(auth)
        vm.fillDemo(manager = true)
        assertEquals(DemoAccounts.MANAGER_EMAIL, vm.state.value.email)
        vm.fillDemo(manager = false)
        assertEquals(DemoAccounts.EMPLOYEE_PASSWORD, vm.state.value.password)
    }
}
