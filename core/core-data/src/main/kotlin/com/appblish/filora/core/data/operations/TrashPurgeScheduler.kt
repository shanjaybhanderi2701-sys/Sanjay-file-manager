package com.appblish.filora.core.data.operations

import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Schedules the background recycle-bin auto-purge (M12 v1.1, T128). Enqueues
 * [TrashPurgeWorker] as unique periodic work so at most one purge chain exists no
 * matter how often [schedule] is called.
 *
 * Meant to be driven from application start. [schedule] is deliberately cheap and
 * idempotent — [ExistingPeriodicWorkPolicy.KEEP] leaves an already-scheduled job's
 * interval running rather than resetting it, so calling it on every cold start does
 * not perturb the schedule and honours the lean cold-start budget (T147).
 */
@Singleton
class TrashPurgeScheduler
    @Inject
    constructor(
        private val workManager: WorkManager,
    ) {
        /**
         * Enqueues the daily background purge if it is not already scheduled. Constrained
         * to device-idle + battery-not-low so it never competes with the user's active
         * usage; the actual retention window lives in the domain use case.
         */
        fun schedule() {
            val constraints = Constraints
                .Builder()
                .setRequiresDeviceIdle(true)
                .setRequiresBatteryNotLow(true)
                .build()
            val request = PeriodicWorkRequestBuilder<TrashPurgeWorker>(PURGE_INTERVAL_HOURS, TimeUnit.HOURS)
                .setConstraints(constraints)
                .addTag(TAG)
                .build()
            workManager.enqueueUniquePeriodicWork(
                TrashPurgeWorker.UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        private companion object {
            /** Daily; the retention window (30d) makes a finer cadence pointless. */
            const val PURGE_INTERVAL_HOURS = 24L
            const val TAG = "filora.trash.purge"
        }
    }
