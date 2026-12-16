package com.workflow360.app.data.repository

import com.workflow360.app.core.DataResult
import com.workflow360.app.domain.model.Employee
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    /** Emits the logged-in employee, or null when logged out. Survives app restarts. */
    val currentUser: Flow<Employee?>
    suspend fun login(email: String, password: String): DataResult<Employee>
    suspend fun logout()
}