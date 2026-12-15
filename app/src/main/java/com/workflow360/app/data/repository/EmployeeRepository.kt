package com.workflow360.app.data.repository

import com.workflow360.app.domain.model.Employee
import kotlinx.coroutines.flow.Flow

interface EmployeeRepository {
    fun observeEmployees(): Flow<List<Employee>>
    fun observeEmployee(id: String): Flow<Employee?>
}
