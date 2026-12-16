package com.workflow360.app.data.remote

import com.workflow360.app.data.remote.dto.AnnouncementDto
import com.workflow360.app.data.remote.dto.ApprovalDto
import com.workflow360.app.data.remote.dto.CommentDto
import com.workflow360.app.data.remote.dto.EmployeeDto
import com.workflow360.app.data.remote.dto.NotificationDto
import com.workflow360.app.data.remote.dto.TaskDto
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/**
 * REST API of the JSON Server backend. Suspend functions run off the main thread automatically.
 * A non-2xx answer makes Retrofit throw HttpException; a network failure throws IOException.
 * SyncRepositoryImpl translates both into friendly messages.
 */
interface WorkFlowApi {
    @GET("employees") suspend fun getEmployees(): List<EmployeeDto>

    @GET("tasks") suspend fun getTasks(): List<TaskDto>
    @POST("tasks") suspend fun createTask(@Body task: TaskDto): TaskDto
    @PUT("tasks/{id}") suspend fun updateTask(@Path("id") id: String, @Body task: TaskDto): TaskDto
    @DELETE("tasks/{id}") suspend fun deleteTask(@Path("id") id: String): Response<Unit>

    @GET("comments") suspend fun getComments(): List<CommentDto>
    @POST("comments") suspend fun createComment(@Body comment: CommentDto): CommentDto

    @GET("approvals") suspend fun getApprovals(): List<ApprovalDto>
    @POST("approvals") suspend fun createApproval(@Body approval: ApprovalDto): ApprovalDto

    @GET("announcements") suspend fun getAnnouncements(): List<AnnouncementDto>
    @POST("announcements") suspend fun createAnnouncement(@Body announcement: AnnouncementDto): AnnouncementDto
    @DELETE("announcements/{id}") suspend fun deleteAnnouncement(@Path("id") id: String): Response<Unit>

    /** Only the signed-in user's notifications are downloaded. */
    @GET("notifications") suspend fun getNotifications(@Query("recipientId") recipientId: String): List<NotificationDto>
    @POST("notifications") suspend fun createNotification(@Body notification: NotificationDto): NotificationDto
    @PUT("notifications/{id}") suspend fun updateNotification(
        @Path("id") id: String,
        @Body notification: NotificationDto
    ): NotificationDto
}

/** Builds the Retrofit client. Kept separate so tests can point it at a MockWebServer. */
object ApiFactory {
    fun create(baseUrl: String, enableLogging: Boolean): WorkFlowApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .apply {
                if (enableLogging) {
                    // BASIC logs method, URL and status code only (never request bodies).
                    addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
                }
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(WorkFlowApi::class.java)
    }
}
