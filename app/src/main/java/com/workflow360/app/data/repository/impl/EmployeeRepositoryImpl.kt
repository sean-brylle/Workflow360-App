package com.workflow360.app.data.repository.impl

import com.workflow360.app.data.local.dao.EmployeeDao
import com.workflow360.app.data.mapper.toDomain
import com.workflow360.app.data.repository.EmployeeRepository
import com.workflow360.app.domain.model.Employee
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class EmployeeRepositoryImpl(private val employeeDao: EmployeeDao) : EmployeeRepository {
    override fun observeEmployees(): Flow<List<Employee>> =
        employeeDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeEmployee(id: String): Flow<Employee?> =
        employeeDao.observeById(id).map { it?.toDomain() }
}
