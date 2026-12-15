package com.workflow360.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import com.workflow360.app.data.local.dao.AnnouncementDao
import com.workflow360.app.data.local.dao.ApprovalDao
import com.workflow360.app.data.local.dao.EmployeeDao
import com.workflow360.app.data.local.dao.NotificationDao
import com.workflow360.app.data.local.dao.TaskCommentDao
import com.workflow360.app.data.local.dao.TaskDao
import com.workflow360.app.data.local.entity.AnnouncementEntity
import com.workflow360.app.data.local.entity.ApprovalRecordEntity
import com.workflow360.app.data.local.entity.EmployeeEntity
import com.workflow360.app.data.local.entity.NotificationEntity
import com.workflow360.app.data.local.entity.TaskCommentEntity
import com.workflow360.app.data.local.entity.TaskEntity

/** The app's SQLite database (Room). Version 1; the schema JSON is exported to app/schemas. */
@Database(
    entities = [
        EmployeeEntity::class,
        TaskEntity::class,
        TaskCommentEntity::class,
        ApprovalRecordEntity::class,
        AnnouncementEntity::class,
        NotificationEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun employeeDao(): EmployeeDao
    abstract fun taskDao(): TaskDao
    abstract fun taskCommentDao(): TaskCommentDao
    abstract fun approvalDao(): ApprovalDao
    abstract fun announcementDao(): AnnouncementDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "workflow360.db")
                .build()
    }
}

/**
 * Lets repositories group several writes into one all-or-nothing database transaction
 * (e.g. update a task AND create its notification) while staying testable without Room.
 */
interface TransactionRunner {
    suspend fun <T> inTransaction(block: suspend () -> T): T
}

class RoomTransactionRunner(private val db: AppDatabase) : TransactionRunner {
    override suspend fun <T> inTransaction(block: suspend () -> T): T = db.withTransaction { block() }
}

/** For tests: just runs the block. */
object ImmediateTransactionRunner : TransactionRunner {
    override suspend fun <T> inTransaction(block: suspend () -> T): T = block()
}
