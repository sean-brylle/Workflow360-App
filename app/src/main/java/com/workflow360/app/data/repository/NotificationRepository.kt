package com.workflow360.app.data.repository

import com.workflow360.app.domain.model.AppNotification
import kotlinx.coroutines.flow.Flow

interface NotificationRepository {
    /** Newest first. */
    fun observeForUser(userId: String): Flow<List<AppNotification>>
    fun observeUnreadCount(userId: String): Flow<Int>
    suspend fun markAsRead(notificationId: String)
    suspend fun markAllAsRead(userId: String)

    /** Stores a locally generated notification (e.g. a deadline reminder) and queues it for sync. */
    suspend fun add(notification: AppNotification)
}
