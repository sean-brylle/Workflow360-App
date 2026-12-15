package com.workflow360.app.data

/**
 * "Please sync soon." Repositories call this after every local write. The real implementation
 * (WorkScheduler) queues a WorkManager job that waits for a network connection; tests use a fake.
 */
fun interface SyncScheduler {
    fun requestSync()
}
