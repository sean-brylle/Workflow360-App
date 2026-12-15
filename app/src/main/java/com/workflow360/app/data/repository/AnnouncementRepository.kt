package com.workflow360.app.data.repository

import com.workflow360.app.core.DataResult
import com.workflow360.app.domain.model.Announcement
import com.workflow360.app.domain.model.Employee
import kotlinx.coroutines.flow.Flow

interface AnnouncementRepository {
    /** Important announcements first, then newest first. */
    fun observeAnnouncements(): Flow<List<Announcement>>
    suspend fun publish(title: String, body: String, isImportant: Boolean, actor: Employee): DataResult<Announcement>
    suspend fun delete(announcementId: String, actor: Employee): DataResult<Unit>
}
