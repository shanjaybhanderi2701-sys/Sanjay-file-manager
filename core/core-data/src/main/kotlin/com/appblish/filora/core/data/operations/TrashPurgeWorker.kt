package com.appblish.filora.core.data.operations

import android.content.Context
import androidx.annotation.VisibleForTesting
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.appblish.filora.core.domain.usecase.PurgeExpiredTrashUseCase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import androidx.work.ListenableWorker.Result as WorkerResult
import com.appblish.filora.core.common.result.Result as OpResult

/**
 * Hilt entry point the [TrashPurgeWorker] uses to reach the application graph.
 * Like the file-operation workers, the periodic purge worker is instantiated by
 * WorkManager's default factory (this module deliberately avoids the
 * `androidx.hilt:hilt-work` dependency, keeping the shared version catalogue
 * untouched), so [PurgeExpiredTrashUseCase] is pulled here at `doWork` time rather
 * than via constructor injection.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface TrashPurgeWorkerEntryPoint {
    fun purgeExpiredTrash(): PurgeExpiredTrashUseCase
}

/**
 * Background auto-purge of the recycle bin (M12 v1.1, T128). Runs
 * [PurgeExpiredTrashUseCase] on WorkManager's schedule — independent of the UI — so
 * the bin's on-disk footprint stays bounded even for a user who never opens the
 * Recycle Bin screen (the v1 on-open purge only fires when the screen is visited).
 *
 * The worker owns only the WorkManager mechanics; the retention policy and the
 * actual deletion live in the domain use case, so the same [com.appblish.filora
 * .core.domain.model.TrashRetention] knob drives both the on-open and background
 * paths and a future settings toggle need only change one value.
 *
 * Scheduled as unique periodic work by [TrashPurgeScheduler]; enqueue constraints
 * (device idle / battery-not-low) keep it off the user's active-usage path.
 */
internal class TrashPurgeWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    private val entryPoint by lazy {
        EntryPointAccessors.fromApplication(
            applicationContext,
            TrashPurgeWorkerEntryPoint::class.java,
        )
    }

    /**
     * Test seam: when set, the worker runs this use case instead of resolving it from
     * the Hilt [TrashPurgeWorkerEntryPoint]. Lets JVM/Robolectric tests exercise
     * [doWork] without standing up the application Hilt graph. `null` in production.
     */
    @VisibleForTesting
    internal var injectedPurge: PurgeExpiredTrashUseCase? = null

    override suspend fun doWork(): WorkerResult {
        val purge = injectedPurge ?: entryPoint.purgeExpiredTrash()
        // Default retention: the use case's own default (TrashRetention.Default, 30d),
        // the same window the on-open path uses.
        return when (purge()) {
            is OpResult.Success -> WorkerResult.success()
            // A transient failure (e.g. I/O contention) should not drop this cycle's
            // purge — WorkManager retries with backoff, and purge is idempotent so a
            // retry is safe.
            is OpResult.Error -> WorkerResult.retry()
        }
    }

    companion object {
        /** Unique-work name; keeps at most one periodic purge chain enqueued. */
        const val UNIQUE_WORK_NAME = "filora.trash.periodic-purge"
    }
}
