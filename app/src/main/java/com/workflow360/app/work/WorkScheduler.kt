package com.workflow360.app.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.workflow360.app.core.AppConstants
import com.workflow360.app.data.SyncScheduler
import java.util.concurrent.TimeUnit

/**
 * Plans all WorkManager jobs. WorkManager keeps them across app restarts and phone reboots,
 * which a plain coroutine cannot do.
 */
class WorkScheduler(context: Context) : SyncScheduler {

    private val workManager = WorkManager.getInstance(context.applicationContext)
    private val needsNetwork = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    /** Repeating jobs: sync every 15 min (when online) and check deadlines every 15 min. */
    fun schedulePeriodicWork() {
        workManager.enqueueUniquePeriodicWork(
            AppConstants.WORK_PERIODIC_SYNC,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<SyncWorker>(AppConstants.SYNC_INTERVAL_MINUTES, TimeUnit.MINUTES)
                .setConstraints(needsNetwork)
                .build()
        )
        workManager.enqueueUniquePeriodicWork(
            AppConstants.WORK_DEADLINE_CHECK,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<DeadlineCheckWorker>(AppConstants.DEADLINE_CHECK_INTERVAL_MINUTES, TimeUnit.MINUTES)
                .build()
        )
    }

    /** One-off sync that waits for a connection. Called after every local change. */
    override fun requestSync() {
        workManager.enqueueUniqueWork(
            AppConstants.WORK_PUSH_PENDING,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(needsNetwork).build()
        )
    }

    /** "Snooze 1 h" button: re-run the deadline check for one task after a delay. */
    fun scheduleSnooze(taskId: String) {
        workManager.enqueueUniqueWork(
            "snooze_$taskId",
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<DeadlineCheckWorker>()
                .setInitialDelay(AppConstants.SNOOZE_MINUTES, TimeUnit.MINUTES)
                .setInputData(workDataOf(AppConstants.EXTRA_TASK_ID to taskId))
                .build()
        )
    }
}
