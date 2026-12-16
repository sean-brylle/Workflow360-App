package com.workflow360.app.data.repository.impl

import com.workflow360.app.core.AppConstants
import com.workflow360.app.core.DataResult
import com.workflow360.app.core.TimeProvider
import com.workflow360.app.data.local.dao.AnnouncementDao
import com.workflow360.app.data.local.dao.ApprovalDao
import com.workflow360.app.data.local.dao.EmployeeDao
import com.workflow360.app.data.local.dao.NotificationDao
import com.workflow360.app.data.local.dao.TaskCommentDao
import com.workflow360.app.data.local.dao.TaskDao
import com.workflow360.app.data.mapper.toDto
import com.workflow360.app.data.mapper.toEntity
import com.workflow360.app.data.remote.NetworkMonitor
import com.workflow360.app.data.remote.WorkFlowApi
import com.workflow360.app.data.repository.SyncRepository
import com.workflow360.app.data.session.PrefsStore
import com.workflow360.app.data.session.SessionManager
import com.workflow360.app.domain.model.SyncState
import com.workflow360.app.domain.model.SyncStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Offline-first synchronisation between Room and the REST API.
 *
 *  1. PUSH: every local row whose syncState is not SYNCED is sent to the server
 *     (POST for new rows, PUT for edits, DELETE for deletions) and then marked SYNCED.
 *  2. PULL: the server's data is downloaded and merged into Room. A local row that still has
 *     unsent changes is never overwritten, and a SYNCED row that no longer exists on the server
 *     is removed. Conflict rule: the device wins for rows it changed since the last sync.
 *
 * If the server cannot be reached, nothing is lost: the pending rows simply wait for the next
 * attempt (periodic WorkManager job, or the moment the network returns).
 */
class SyncRepositoryImpl(
    private val api: WorkFlowApi,
    private val employeeDao: EmployeeDao,
    private val taskDao: TaskDao,
    private val commentDao: TaskCommentDao,
    private val approvalDao: ApprovalDao,
    private val announcementDao: AnnouncementDao,
    private val notificationDao: NotificationDao,
    private val session: SessionManager,
    private val prefs: PrefsStore,
    private val networkMonitor: NetworkMonitor,
    private val timeProvider: TimeProvider
) : SyncRepository {

    private val mutex = Mutex()   // never run two syncs at once
    private val _status = MutableStateFlow<SyncStatus>(SyncStatus.Idle)

    override val status: StateFlow<SyncStatus> = _status.asStateFlow()
    override val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
    override val lastSyncTime: Flow<Long?> = prefs.observe(AppConstants.KEY_LAST_SYNC) { p ->
        if (p.contains(AppConstants.KEY_LAST_SYNC)) p.getLong(AppConstants.KEY_LAST_SYNC, 0L) else null
    }

    override suspend fun syncNow(): DataResult<Unit> = mutex.withLock {
        _status.value = SyncStatus.Syncing
        try {
            pushPending()
            pullRemote()
            val now = timeProvider.now()
            prefs.putLong(AppConstants.KEY_LAST_SYNC, now)
            _status.value = SyncStatus.Success(now)
            DataResult.Success(Unit)
        } catch (e: CancellationException) {
            _status.value = SyncStatus.Idle
            throw e
        } catch (e: Exception) {
            val message = describe(e)
            _status.value = SyncStatus.Failed(message)
            DataResult.Error(message, e)
        }
    }

    // ---------------------------------------------------------------- PUSH

    private suspend fun pushPending() {
        // Tasks first, so related rows never reference a task the server has not seen yet.
        for (local in taskDao.getPending()) {
            when (local.syncState) {
                SyncState.PENDING_CREATE -> {
                    api.createTask(local.toDto())
                    taskDao.markSyncedIfUnchanged(local.id, local.updatedAt)
                }
                SyncState.PENDING_UPDATE -> {
                    try {
                        api.updateTask(local.id, local.toDto())
                    } catch (e: HttpException) {
                        // The server lost the row (e.g. db.json was reset): create it again.
                        if (e.code() == 404) api.createTask(local.toDto()) else throw e
                    }
                    taskDao.markSyncedIfUnchanged(local.id, local.updatedAt)
                }
                SyncState.PENDING_DELETE -> {
                    requireOkOr404(api.deleteTask(local.id))
                    taskDao.deleteById(local.id)
                }
                SyncState.SYNCED -> Unit
            }
        }
        for (local in commentDao.getPending()) {
            api.createComment(local.toDto())
            commentDao.upsert(local.copy(syncState = SyncState.SYNCED))
        }
        for (local in approvalDao.getPending()) {
            api.createApproval(local.toDto())
            approvalDao.upsert(local.copy(syncState = SyncState.SYNCED))
        }
        for (local in announcementDao.getPending()) {
            when (local.syncState) {
                SyncState.PENDING_CREATE -> {
                    api.createAnnouncement(local.toDto())
                    announcementDao.upsert(local.copy(syncState = SyncState.SYNCED))
                }
                SyncState.PENDING_DELETE -> {
                    requireOkOr404(api.deleteAnnouncement(local.id))
                    announcementDao.deleteById(local.id)
                }
                else -> Unit
            }
        }
        for (local in notificationDao.getPending()) {
            when (local.syncState) {
                SyncState.PENDING_CREATE -> api.createNotification(local.toDto())
                SyncState.PENDING_UPDATE -> {
                    try {
                        api.updateNotification(local.id, local.toDto())
                    } catch (e: HttpException) {
                        if (e.code() == 404) api.createNotification(local.toDto()) else throw e
                    }
                }
                else -> Unit
            }
            notificationDao.upsert(local.copy(syncState = SyncState.SYNCED))
        }
    }

    private fun requireOkOr404(response: Response<Unit>) {
        if (!response.isSuccessful && response.code() != 404) throw HttpException(response)
    }

    // ---------------------------------------------------------------- PULL

    private suspend fun pullRemote() {
        employeeDao.upsertAll(api.getEmployees().map { it.toEntity() })

        mergeRemote(
            remote = api.getTasks(), local = taskDao.getAll(),
            remoteId = { it.id }, localId = { it.id }, localState = { it.syncState },
            toEntity = { it.toEntity() }, upsertAll = taskDao::upsertAll, deleteByIds = taskDao::deleteByIds
        )
        mergeRemote(
            remote = api.getComments(), local = commentDao.getAll(),
            remoteId = { it.id }, localId = { it.id }, localState = { it.syncState },
            toEntity = { it.toEntity() }, upsertAll = commentDao::upsertAll, deleteByIds = commentDao::deleteByIds
        )
        mergeRemote(
            remote = api.getApprovals(), local = approvalDao.getAll(),
            remoteId = { it.id }, localId = { it.id }, localState = { it.syncState },
            toEntity = { it.toEntity() }, upsertAll = approvalDao::upsertAll, deleteByIds = approvalDao::deleteByIds
        )
        mergeRemote(
            remote = api.getAnnouncements(), local = announcementDao.getAll(),
            remoteId = { it.id }, localId = { it.id }, localState = { it.syncState },
            toEntity = { it.toEntity() }, upsertAll = announcementDao::upsertAll, deleteByIds = announcementDao::deleteByIds
        )

        // Notifications are private to each user, so only the signed-in user's are downloaded.
        val userId = session.currentUserId()
        if (userId != null) {
            mergeRemote(
                remote = api.getNotifications(userId), local = notificationDao.getForUser(userId),
                remoteId = { it.id }, localId = { it.id }, localState = { it.syncState },
                toEntity = { it.toEntity() }, upsertAll = notificationDao::upsertAll,
                deleteByIds = notificationDao::deleteByIds
            )
        }
    }

    /**
     * Generic merge: accept every server row unless the phone has unsent changes to it,
     * and delete local SYNCED rows the server no longer has.
     */
    private suspend fun <E : Any, D : Any> mergeRemote(
        remote: List<D>,
        local: List<E>,
        remoteId: (D) -> String,
        localId: (E) -> String,
        localState: (E) -> SyncState,
        toEntity: (D) -> E,
        upsertAll: suspend (List<E>) -> Unit,
        deleteByIds: suspend (List<String>) -> Unit
    ) {
        val localById = local.associateBy(localId)
        val accepted = remote
            .filter { dto -> localById[remoteId(dto)]?.let { localState(it) == SyncState.SYNCED } ?: true }
            .map(toEntity)
        upsertAll(accepted)

        val remoteIds = remote.map(remoteId).toSet()
        val stale = local
            .filter { localState(it) == SyncState.SYNCED && localId(it) !in remoteIds }
            .map(localId)
        if (stale.isNotEmpty()) deleteByIds(stale)
    }

    private fun describe(e: Exception): String = when (e) {
        is HttpException -> "Server error (${e.code()}). Changes are kept on this device."
        is IOException -> "Server unreachable. Working offline; changes will sync later."
        else -> e.message ?: "Sync failed."
    }
}
