package com.workflow360.app.data.repository.impl

import com.workflow360.app.data.SyncScheduler
import com.workflow360.app.data.local.dao.NotificationDao
import com.workflow360.app.data.mapper.toDomain
import com.workflow360.app.data.mapper.toEntity
import com.workflow360.app.data.repository.NotificationRepository
import com.workflow360.app.domain.model.AppNotification
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class NotificationRepositoryImpl(
    private val notificationDao: NotificationDao,
    private val syncScheduler: SyncScheduler
) : NotificationRepository {

    override fun observeForUser(userId: String): Flow<List<AppNotification>> =
        notificationDao.observeForUser(userId).map { list -> list.map { it.toDomain() } }

    override fun observeUnreadCount(userId: String): Flow<Int> = notificationDao.observeUnreadCount(userId)

    override suspend fun markAsRead(notificationId: String) {
        notificationDao.markRead(notificationId)
        syncScheduler.requestSync()
    }

    override suspend fun markAllAsRead(userId: String) {
        notificationDao.markAllRead(userId)
        syncScheduler.requestSync()
    }

    override suspend fun add(notification: AppNotification) {
        notificationDao.upsert(notification.toEntity())
        syncScheduler.requestSync()
    }
}
