package com.workflow360.app

import android.app.Application
import com.workflow360.app.di.AppContainer
import com.workflow360.app.di.DefaultAppContainer
import com.workflow360.app.notification.NotificationHelper
import com.workflow360.app.work.WorkScheduler

/**
 * Application class. Android creates exactly one instance before any screen opens,
 * which makes it the right place to hold app-wide objects (manual dependency injection).
 */
class WorkFlowApp : Application() {

    /** Holds every repository. ViewModel factories, workers and the broadcast receiver read it from here. */
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
        NotificationHelper(this).createChannels()
        WorkScheduler(this).schedulePeriodicWork()
    }
}
