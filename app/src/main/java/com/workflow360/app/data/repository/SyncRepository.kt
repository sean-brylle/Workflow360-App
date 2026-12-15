package com.workflow360.app.data.repository

import com.workflow360.app.core.DataResult
import com.workflow360.app.domain.model.SyncStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface SyncRepository {
    val status: StateFlow<SyncStatus>
    val lastSyncTime: Flow<Long?>

    /** True while the device has an internet-capable network. */
    val isOnline: StateFlow<Boolean>

    /** Pushes pending local changes, then pulls the server's data into Room. */
    suspend fun syncNow(): DataResult<Unit>
}
