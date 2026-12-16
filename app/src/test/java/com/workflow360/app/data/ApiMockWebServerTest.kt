package com.workflow360.app.data

import com.workflow360.app.data.remote.ApiFactory
import com.workflow360.app.data.remote.WorkFlowApi
import com.workflow360.app.data.remote.dto.TaskDto
import com.workflow360.app.domain.model.Priority
import com.workflow360.app.domain.model.TaskStatus
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException

/** Exercises the real Retrofit/OkHttp stack against a local fake server (no internet needed). */
class ApiMockWebServerTest {

    private lateinit var server: MockWebServer
    private lateinit var api: WorkFlowApi

    @Before fun setUp() {
        server = MockWebServer()
        server.start()
        api = ApiFactory.create(server.url("/").toString(), enableLogging = false)
    }

    @After fun tearDown() = server.shutdown()

    private fun json(body: String, code: Int = 200) =
        MockResponse().setResponseCode(code).addHeader("Content-Type", "application/json").setBody(body)

    private val taskJson = """
        {"id":"task-1","title":"Fix bug","description":"d","priority":"CRITICAL","status":"IN_PROGRESS",
         "assigneeId":"emp-2","createdById":"emp-1","dueDate":1800000000000,"progress":40,
         "completedAt":null,"createdAt":1700000000000,"updatedAt":1700000100000}
    """.trimIndent()

    @Test fun getTasksParsesEnumsAndNullableFields() = runBlocking {
        server.enqueue(json("[$taskJson]"))
        val tasks = api.getTasks()
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/tasks", request.path)
        assertEquals(1, tasks.size)
        assertEquals(Priority.CRITICAL, tasks[0].priority)
        assertEquals(TaskStatus.IN_PROGRESS, tasks[0].status)
        assertNull(tasks[0].completedAt)
    }

    @Test fun createTaskPostsJsonBody() = runBlocking {
        server.enqueue(json(taskJson, 201))
        val dto = TaskDto("task-1", "Fix bug", "d", Priority.CRITICAL, TaskStatus.IN_PROGRESS, "emp-2", "emp-1",
            1_800_000_000_000L, 40, null, 1_700_000_000_000L, 1_700_000_100_000L)
        api.createTask(dto)
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/tasks", request.path)
        val body = request.body.readUtf8()
        assertTrue(body.contains("\"id\":\"task-1\""))
        assertTrue(body.contains("\"priority\":\"CRITICAL\""))
        assertTrue(!body.contains("syncState"))          // client-only bookkeeping never leaves the phone
    }

    @Test fun missingRowSurfacesAsHttp404() {
        server.enqueue(json("{}", 404))
        val error = runCatching { runBlocking { api.updateTask("nope", sampleDto()) } }.exceptionOrNull()
        assertTrue(error is HttpException)
        assertEquals(404, (error as HttpException).code())
    }

    @Test fun serverErrorSurfacesAsHttp500() {
        server.enqueue(json("{}", 500))
        val error = runCatching { runBlocking { api.getEmployees() } }.exceptionOrNull()
        assertEquals(500, (error as HttpException).code())
    }

    @Test fun deleteReturnsTheRawResponse() = runBlocking {
        server.enqueue(json("{}", 200))
        val response = api.deleteTask("task-1")
        assertTrue(response.isSuccessful)
        assertEquals("DELETE", server.takeRequest().method)
    }

    @Test fun notificationsAreFilteredByRecipient() = runBlocking {
        server.enqueue(json("[]"))
        api.getNotifications("emp-2")
        assertEquals("/notifications?recipientId=emp-2", server.takeRequest().path)
    }

    private fun sampleDto() = TaskDto("x", "t", "d", Priority.LOW, TaskStatus.TODO, "emp-2", "emp-1", 1L, 0, null, 1L, 1L)
}
