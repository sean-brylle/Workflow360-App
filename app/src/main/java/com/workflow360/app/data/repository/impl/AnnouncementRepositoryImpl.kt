package com.workflow360.app.data.repository.impl

import com.workflow360.app.core.AppConstants
import com.workflow360.app.core.DataResult
import com.workflow360.app.core.TimeProvider
import com.workflow360.app.core.guarded
import com.workflow360.app.data.SyncScheduler
import com.workflow360.app.data.local.TransactionRunner
import com.workflow360.app.data.local.dao.AnnouncementDao
import com.workflow360.app.data.local.dao.EmployeeDao
import com.workflow360.app.data.local.dao.NotificationDao
import com.workflow360.app.data.mapper.toDomain
import com.workflow360.app.data.mapper.toEntity
import com.workflow360.app.data.repository.AnnouncementRepository
import com.workflow360.app.domain.NotificationFactory
import com.workflow360.app.domain.model.Announcement
import com.workflow360.app.domain.model.Employee
import com.workflow360.app.domain.model.Role
import com.workflow360.app.domain.model.SyncState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class AnnouncementRepositoryImpl(
    private val tx: TransactionRunner,
    private val announcementDao: AnnouncementDao,
    private val employeeDao: EmployeeDao,
    private val notificationDao: NotificationDao,
    private val timeProvider: TimeProvider,
    private val syncScheduler: SyncScheduler,
    private val newId: () -> String = { UUID.randomUUID().toString() }
) : AnnouncementRepository {

    override fun observeAnnouncements(): Flow<List<Announcement>> =
        announcementDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun publish(
        title: String, body: String, isImportant: Boolean, actor: Employee
    ): DataResult<Announcement> = guarded {
        if (actor.role != Role.MANAGER) return@guarded DataResult.Error("Only managers can publish announcements.")
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        if (cleanTitle.length < AppConstants.MIN_TITLE_LENGTH) {
            return@guarded DataResult.Error("Title must be at least ${AppConstants.MIN_TITLE_LENGTH} characters.")
        }
        if (cleanBody.isEmpty()) return@guarded DataResult.Error("Write the announcement text.")

        val now = timeProvider.now()
        val announcement = Announcement(newId(), cleanTitle, cleanBody, actor.id, isImportant, now, SyncState.PENDING_CREATE)
        val recipients = employeeDao.getAll().filter { it.role == Role.EMPLOYEE }
        tx.inTransaction {
            announcementDao.upsert(announcement.toEntity())
            notificationDao.upsertAll(
                recipients.map { NotificationFactory.announcement(announcement, it.id, now, newId()).toEntity() }
            )
        }
        syncScheduler.requestSync()
        DataResult.Success(announcement)
    }

    override suspend fun delete(announcementId: String, actor: Employee): DataResult<Unit> = guarded {
        if (actor.role != Role.MANAGER) return@guarded DataResult.Error("Only managers can delete announcements.")
        val existing = announcementDao.getById(announcementId)
            ?: return@guarded DataResult.Error("Announcement not found.")
        if (existing.syncState == SyncState.PENDING_CREATE) {
            announcementDao.deleteById(announcementId)
        } else {
            announcementDao.upsert(existing.copy(syncState = SyncState.PENDING_DELETE))
        }
        syncScheduler.requestSync()
        DataResult.Success(Unit)
    }
}
