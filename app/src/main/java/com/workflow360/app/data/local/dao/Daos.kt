package com.workflow360.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.workflow360.app.data.local.entity.AnnouncementEntity
import com.workflow360.app.data.local.entity.ApprovalRecordEntity
import com.workflow360.app.data.local.entity.EmployeeEntity
import com.workflow360.app.data.local.entity.NotificationEntity
import com.workflow360.app.data.local.entity.TaskCommentEntity
import com.workflow360.app.data.local.entity.TaskEntity
import com.workflow360.app.data.local.relation.TaskWithRelations
import kotlinx.coroutines.flow.Flow

/*
 * Data access objects. Functions returning Flow re-emit automatically whenever the table changes,
 * which is what keeps the UI up to date. Rows with syncState = 'PENDING_DELETE' are hidden from the
 * UI queries: they are waiting for the server to confirm the deletion.
 * @Upsert = insert, or update if the primary key already exists.
 */

@Dao
interface EmployeeDao {
    @Query("SELECT * FROM employees ORDER BY fullName")
    fun observeAll(): Flow<List<EmployeeEntity>>

    @Query("SELECT * FROM employees WHERE id = :id")
    fun observeById(id: String): Flow<EmployeeEntity?>

    @Query("SELECT * FROM employees WHERE id = :id")
    suspend fun getById(id: String): EmployeeEntity?

    @Query("SELECT * FROM employees WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getByEmail(email: String): EmployeeEntity?

    @Query("SELECT * FROM employees")
    suspend fun getAll(): List<EmployeeEntity>

    @Query("SELECT COUNT(*) FROM employees")
    suspend fun count(): Int

    @Upsert
    suspend fun upsertAll(items: List<EmployeeEntity>)
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE syncState != 'PENDING_DELETE' ORDER BY dueDate ASC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query(
        "SELECT * FROM tasks WHERE assigneeId = :employeeId AND syncState != 'PENDING_DELETE' " +
                "ORDER BY dueDate ASC"
    )
    fun observeForAssignee(employeeId: String): Flow<List<TaskEntity>>

    @Query(
        "SELECT * FROM tasks WHERE status = 'PENDING_APPROVAL' AND syncState != 'PENDING_DELETE' " +
                "ORDER BY updatedAt ASC"
    )
    fun observePendingApproval(): Flow<List<TaskEntity>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :id AND syncState != 'PENDING_DELETE'")
    fun observeWithRelations(id: String): Flow<TaskWithRelations?>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: String): TaskEntity?

    @Query("SELECT * FROM tasks")
    suspend fun getAll(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE syncState != 'SYNCED'")
    suspend fun getPending(): List<TaskEntity>

    @Upsert
    suspend fun upsert(item: TaskEntity)

    @Upsert
    suspend fun upsertAll(items: List<TaskEntity>)

    /** Marks a row as synced only if it was not edited again while the request was in flight. */
    @Query("UPDATE tasks SET syncState = 'SYNCED' WHERE id = :id AND updatedAt = :updatedAt")
    suspend fun markSyncedIfUnchanged(id: String, updatedAt: Long)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM tasks WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)
}

@Dao
interface TaskCommentDao {
    @Query("SELECT * FROM task_comments")
    suspend fun getAll(): List<TaskCommentEntity>

    @Query("SELECT * FROM task_comments WHERE syncState != 'SYNCED'")
    suspend fun getPending(): List<TaskCommentEntity>

    @Upsert
    suspend fun upsert(item: TaskCommentEntity)

    @Upsert
    suspend fun upsertAll(items: List<TaskCommentEntity>)

    @Query("DELETE FROM task_comments WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)
}

@Dao
interface ApprovalDao {
    @Query("SELECT * FROM approval_records ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ApprovalRecordEntity>>

    @Query("SELECT * FROM approval_records")
    suspend fun getAll(): List<ApprovalRecordEntity>

    @Query("SELECT * FROM approval_records WHERE syncState != 'SYNCED'")
    suspend fun getPending(): List<ApprovalRecordEntity>

    @Upsert
    suspend fun upsert(item: ApprovalRecordEntity)

    @Upsert
    suspend fun upsertAll(items: List<ApprovalRecordEntity>)

    @Query("DELETE FROM approval_records WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)
}

@Dao
interface AnnouncementDao {
    @Query(
        "SELECT * FROM announcements WHERE syncState != 'PENDING_DELETE' " +
                "ORDER BY isImportant DESC, createdAt DESC"
    )
    fun observeAll(): Flow<List<AnnouncementEntity>>

    @Query("SELECT * FROM announcements WHERE id = :id")
    suspend fun getById(id: String): AnnouncementEntity?

    @Query("SELECT * FROM announcements")
    suspend fun getAll(): List<AnnouncementEntity>

    @Query("SELECT * FROM announcements WHERE syncState != 'SYNCED'")
    suspend fun getPending(): List<AnnouncementEntity>

    @Upsert
    suspend fun upsert(item: AnnouncementEntity)

    @Upsert
    suspend fun upsertAll(items: List<AnnouncementEntity>)

    @Query("DELETE FROM announcements WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM announcements WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications WHERE recipientId = :userId ORDER BY createdAt DESC")
    fun observeForUser(userId: String): Flow<List<NotificationEntity>>

    @Query("SELECT COUNT(*) FROM notifications WHERE recipientId = :userId AND isRead = 0")
    fun observeUnreadCount(userId: String): Flow<Int>

    @Query("SELECT * FROM notifications WHERE recipientId = :userId")
    suspend fun getForUser(userId: String): List<NotificationEntity>

    @Query("SELECT * FROM notifications WHERE syncState != 'SYNCED'")
    suspend fun getPending(): List<NotificationEntity>

    @Upsert
    suspend fun upsert(item: NotificationEntity)

    @Upsert
    suspend fun upsertAll(items: List<NotificationEntity>)

    /** Read-state change must reach the server: new rows stay PENDING_CREATE, others become PENDING_UPDATE. */
    @Query(
        "UPDATE notifications SET isRead = 1, syncState = " +
                "CASE WHEN syncState = 'PENDING_CREATE' THEN 'PENDING_CREATE' ELSE 'PENDING_UPDATE' END " +
                "WHERE id = :id"
    )
    suspend fun markRead(id: String)

    @Query(
        "UPDATE notifications SET isRead = 1, syncState = " +
                "CASE WHEN syncState = 'PENDING_CREATE' THEN 'PENDING_CREATE' ELSE 'PENDING_UPDATE' END " +
                "WHERE recipientId = :userId AND isRead = 0"
    )
    suspend fun markAllRead(userId: String)

    @Query("DELETE FROM notifications WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)
}
