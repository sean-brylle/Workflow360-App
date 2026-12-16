package com.workflow360.app.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.workflow360.app.core.DataResult
import com.workflow360.app.core.DemoAccounts
import com.workflow360.app.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

/** Simple client-side format check; the real check is the password comparison in the repository. */
fun validateEmail(email: String): String? {
    val trimmed = email.trim()
    return when {
        trimmed.isEmpty() -> "Enter your work email."
        !trimmed.contains("@") || !trimmed.substringAfter("@").contains(".") -> "Enter a valid email address."
        else -> null
    }
}

class LoginViewModel(private val auth: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onEmailChange(value: String) = _state.update { it.copy(email = value, emailError = null, errorMessage = null) }
    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, passwordError = null, errorMessage = null) }

    /** Fills the form with a seeded demo account (handy for the demonstration). */
    fun fillDemo(manager: Boolean) = _state.update {
        it.copy(
            email = if (manager) DemoAccounts.MANAGER_EMAIL else DemoAccounts.EMPLOYEE_EMAIL,
            password = if (manager) DemoAccounts.MANAGER_PASSWORD else DemoAccounts.EMPLOYEE_PASSWORD,
            emailError = null, passwordError = null, errorMessage = null
        )
    }

    fun login() {
        val current = _state.value
        if (current.isLoading) return
        val emailError = validateEmail(current.email)
        val passwordError = if (current.password.isBlank()) "Enter your password." else null
        if (emailError != null || passwordError != null) {
            _state.update { it.copy(emailError = emailError, passwordError = passwordError) }
            return
        }
        _state.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = auth.login(current.email, current.password)) {
                // On success the session changes and the navigation host moves to the dashboard.
                is DataResult.Success -> _state.update { it.copy(isLoading = false) }
                is DataResult.Error -> _state.update { it.copy(isLoading = false, errorMessage = result.message) }
            }
        }
    }
}
