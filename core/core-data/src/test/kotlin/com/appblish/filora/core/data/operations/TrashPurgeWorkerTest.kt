package com.appblish.filora.core.data.operations

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.appblish.filora.core.common.result.OperationError
import com.appblish.filora.core.common.result.Result
import com.appblish.filora.core.common.result.asSuccess
import com.appblish.filora.core.domain.model.TrashRetention
import com.appblish.filora.core.domain.model.TrashedItem
import com.appblish.filora.core.domain.repository.TrashRepository
import com.appblish.filora.core.domain.usecase.PurgeExpiredTrashUseCase
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * JVM execution tests for [TrashPurgeWorker] (M12 v1.1, T128). Covers the worker's
 * only responsibility — delegating to [PurgeExpiredTrashUseCase] and mapping the
 * domain result onto the WorkManager result — on Robolectric with no emulator.
 *
 * The Hilt `@EntryPoint` is bypassed via the [TrashPurgeWorker.injectedPurge] seam,
 * wiring the real use case over a recording fake [TrashRepository] directly. The
 * retention math itself is covered by the domain purge/repository tests.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class TrashPurgeWorkerTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()

    private fun buildWorker(purge: PurgeExpiredTrashUseCase): TrashPurgeWorker =
        TestListenableWorkerBuilder
            .from(context, TrashPurgeWorker::class.java)
            .build()
            .apply { injectedPurge = purge }

    @Test
    fun `succeeds and delegates to the purge use case with the default retention`() {
        val repo = RecordingTrashRepository(purgeResult = 3.asSuccess())
        val worker = buildWorker(PurgeExpiredTrashUseCase(repo))

        val result = runBlocking { worker.doWork() }

        assertThat(result).isEqualTo(ListenableWorker.Result.success())
        assertThat(repo.purgeCalls).isEqualTo(1)
        assertThat(repo.lastRetention).isEqualTo(TrashRetention.Default)
    }

    @Test
    fun `succeeds even when nothing is eligible to purge`() {
        val repo = RecordingTrashRepository(purgeResult = 0.asSuccess())
        val worker = buildWorker(PurgeExpiredTrashUseCase(repo))

        val result = runBlocking { worker.doWork() }

        assertThat(result).isEqualTo(ListenableWorker.Result.success())
        assertThat(repo.purgeCalls).isEqualTo(1)
    }

    @Test
    fun `retries when the purge fails so a transient error does not skip the cycle`() {
        val repo = RecordingTrashRepository(purgeResult = Result.Error(OperationError.Unknown()))
        val worker = buildWorker(PurgeExpiredTrashUseCase(repo))

        val result = runBlocking { worker.doWork() }

        assertThat(result).isEqualTo(ListenableWorker.Result.retry())
        assertThat(repo.purgeCalls).isEqualTo(1)
    }
}

/**
 * Minimal fake that records the [purgeExpired] call and returns a canned result;
 * every other [TrashRepository] member is an unused no-op for these worker tests.
 */
private class RecordingTrashRepository(
    private val purgeResult: Result<Int>,
) : TrashRepository {
    var purgeCalls: Int = 0
        private set
    var lastRetention: TrashRetention? = null
        private set

    override suspend fun purgeExpired(retention: TrashRetention): Result<Int> {
        purgeCalls++
        lastRetention = retention
        return purgeResult
    }

    override fun observeTrash(): Flow<List<TrashedItem>> = flowOf(emptyList())

    override fun observeTrashSize(): Flow<Long> = flowOf(0L)

    override fun canTrash(path: String): Boolean = true

    override suspend fun moveToTrash(paths: List<String>): Result<Int> = 0.asSuccess()

    override suspend fun restore(ids: List<String>): Result<Int> = 0.asSuccess()

    override suspend fun deleteForever(ids: List<String>): Result<Int> = 0.asSuccess()

    override suspend fun emptyTrash(): Result<Int> = 0.asSuccess()
}
