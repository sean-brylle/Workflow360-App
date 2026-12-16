package com.workflow360.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.workflow360.app.data.local.AppDatabase
import com.workflow360.app.data.local.SeedData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Runs on an emulator/device against a real (in-memory) Room database. */
@RunWith(AndroidJUnit4::class)
class AppDatabaseTest {

    private lateinit var db: AppDatabase

    @Before fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    }

    @After fun closeDb() = db.close()

    private fun seed() = runBlocking {
        val data = SeedData.build(System.currentTimeMillis())
        db.employeeDao().upsertAll(data.employees)
        db.taskDao().upsertAll(data.tasks)
        db.taskCommentDao().upsertAll(data.comments)
        db.approvalDao().upsertAll(data.approvals)
        db.notificationDao().upsertAll(data.notifications)
        data
    }

    @Test fun employeeCanBeFoundByEmailIgnoringCase() = runBlocking {
        seed()
        assertEquals("emp-1", db.employeeDao().getByEmail("MAYA.CHEN@workflow360.demo")?.id)
    }

    @Test fun tasksAreFilteredByAssignee() = runBlocking {
        val data = seed()
        val mine = db.taskDao().observeForAssignee("emp-2").first()
        assertEquals(data.tasks.count { it.assigneeId == "emp-2" }, mine.size)
    }

    @Test fun pendingDeleteRowsAreHiddenFromTheUi() = runBlocking {
        seed()
        val task = db.taskDao().getById("task-3")!!
        db.taskDao().upsert(task.copy(syncState = com.workflow360.app.domain.model.SyncState.PENDING_DELETE))
        assertTrue(db.taskDao().observeAll().first().none { it.id == "task-3" })
        assertEquals(1, db.taskDao().getPending().size)
    }

    @Test fun taskRelationLoadsCommentsAndApprovals() = runBlocking {
        seed()
        val relations = db.taskDao().observeWithRelations("task-2").first()!!
        assertEquals(2, relations.comments.size)
        assertEquals(2, relations.approvals.size)
    }

    @Test fun markingReadQueuesAnUpdateForSync() = runBlocking {
        seed()
        db.notificationDao().markRead("notif-3")
        val updated = db.notificationDao().getForUser("emp-2").first { it.id == "notif-3" }
        assertTrue(updated.isRead)
        assertEquals(com.workflow360.app.domain.model.SyncState.PENDING_UPDATE, updated.syncState)
        assertEquals(1, db.notificationDao().observeUnreadCount("emp-2").first())
    }
}
