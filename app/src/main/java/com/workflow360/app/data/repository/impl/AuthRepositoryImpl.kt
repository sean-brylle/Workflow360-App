@file:OptIn(ExperimentalCoroutinesApi::class)

package com.workflow360.app.data.repository.impl

import com.workflow360.app.core.DataResult
import com.workflow360.app.core.Hashing
import com.workflow360.app.core.guarded
import com.workflow360.app.data.SyncScheduler
import com.workflow360.app.data.local.DatabaseSeeder
import com.workflow360.app.data.local.dao.EmployeeDao
import com.workflow360.app.data.mapper.toDomain
import com.workflow360.app.data.repository.AuthRepository
import com.workflow360.app.data.session.SessionManager
import com.workflow360.app.domain.model.Employee
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Demo login against the local employee table (seeded, then refreshed by sync).
 * The password is hashed and compared with the stored hash. This is NOT production
 * authentication: the hash lives on the device and the server does not verify it.
 */
class AuthRepositoryImpl(
    private val employeeDao: EmployeeDao,
    private val session: SessionManager,
    private val seeder: DatabaseSeeder,
    private val syncScheduler: SyncScheduler
) : AuthRepository {

    override val currentUser: Flow<Employee?> = session.userId.flatMapLatest { id ->
        if (id == null) flowOf(null) else employeeDao.observeById(id).map { it?.toDomain() }
    }

    override suspend fun login(email: String, password: String): DataResult<Employee> = guarded {
        seeder.ensureSeeded()   // make sure the demo accounts exist on a brand-new install
        val entity = employeeDao.getByEmail(email.trim())
        if (entity == null || entity.passwordHash != Hashing.sha256Hex(password)) {
            return@guarded DataResult.Error("Invalid email or password.")
        }
        session.setUser(entity.id)
        syncScheduler.requestSync()
        DataResult.Success(entity.toDomain())
    }

    override suspend fun logout() {
        session.clear()
    }
}
