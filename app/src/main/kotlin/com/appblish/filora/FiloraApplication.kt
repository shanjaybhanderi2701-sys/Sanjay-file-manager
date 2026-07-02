package com.appblish.filora

import android.app.Application
import android.content.pm.ApplicationInfo
import android.os.StrictMode
import com.appblish.filora.core.data.operations.TrashPurgeScheduler
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/** Application entry point. `@HiltAndroidApp` triggers Hilt's code generation and
 * creates the application-level dependency container.
 *
 * `onCreate` is intentionally lean (T147 cold-start): no eager initialization runs
 * here. Hilt builds the dependency graph lazily and `ProfileInstaller` (baseline
 * profiles, T144) handles startup AOT. The only work on this hot path is a debug-only
 * [StrictMode] install (a no-op in release) and enqueuing the background trash-purge —
 * a cheap, idempotent `WorkManager` call (M12 v1.1, T128) whose DB write runs on
 * WorkManager's own executor, not the main thread. */
@HiltAndroidApp
class FiloraApplication : Application() {
    /**
     * Injected schedule for the periodic recycle-bin auto-purge (M12 v1.1). Field
     * injection because `Application` is framework-constructed; Hilt injects it before
     * [onCreate] runs.
     */
    @Inject
    lateinit var trashPurgeScheduler: TrashPurgeScheduler

    override fun onCreate() {
        super.onCreate()
        // Idempotent (ExistingPeriodicWorkPolicy.KEEP): re-running on every cold start
        // leaves an already-scheduled purge untouched, so the bin stays bounded even if
        // the user never opens the Recycle Bin screen.
        trashPurgeScheduler.schedule()
        if (isDebuggable()) {
            enableStrictMode()
        }
    }

    private fun isDebuggable(): Boolean = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    /**
     * T149 — surface accidental main-thread disk/network I/O and leaked resources during
     * development. We use `penaltyLog` rather than `penaltyDeath`: violations are logged
     * (and visible to LeakCanary / logcat) without crashing debug sessions on benign
     * third-party hits. Never installed in release (guarded by [isDebuggable]).
     */
    private fun enableStrictMode() {
        StrictMode.setThreadPolicy(
            StrictMode.ThreadPolicy
                .Builder()
                .detectDiskReads()
                .detectDiskWrites()
                .detectNetwork()
                .penaltyLog()
                .build(),
        )
        StrictMode.setVmPolicy(
            StrictMode.VmPolicy
                .Builder()
                .detectLeakedClosableObjects()
                .detectLeakedRegistrationObjects()
                .detectActivityLeaks()
                .penaltyLog()
                .build(),
        )
    }
}
