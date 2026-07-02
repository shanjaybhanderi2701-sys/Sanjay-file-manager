package com.appblish.filora.feature.storage

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.appblish.filora.core.domain.model.FileItem
import com.appblish.filora.core.domain.usecase.ShareIntentPlanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Open / share / delete for a file surfaced by the largest-files view (FR-8.2).
 *
 * The view lists plain filesystem entries (the storage scan returns absolute paths),
 * so open and share can't hand a `file://` URI to another app — that throws
 * `FileUriExposedException` on modern Android. Each such file is therefore **staged**
 * into the cache's `shared/` directory (the only root `file_paths.xml` exposes) and
 * served through [FileProvider] under a scoped, time-bounded read grant (NFR-3.3).
 *
 * Every outcome is non-fatal: a missing handler, a vanished file, or a denied delete
 * all return `false` so the screen can show a message instead of crashing.
 */
object LargestFileActions {
    private const val STAGE_DIR = "shared"
    private const val CONTENT_SCHEME = "content://"

    private fun authorityFor(context: Context): String = "${context.packageName}.fileprovider"

    /** Opens [item] in the system-associated app via `ACTION_VIEW`. */
    suspend fun open(
        context: Context,
        item: FileItem,
    ): Boolean {
        if (item.isDirectory) return false
        val uri = shareUri(context, item) ?: return false
        val intent =
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, ShareIntentPlanner.openType(item))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                clipData = ClipData.newRawUri(item.name, uri)
            }
        return dispatch(context, intent, title = context.getString(R.string.storage_chooser_open_with))
    }

    /** Shares [item] through the system share sheet via `ACTION_SEND`. */
    suspend fun share(
        context: Context,
        item: FileItem,
    ): Boolean {
        if (item.isDirectory) return false
        val uri = shareUri(context, item) ?: return false
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = ShareIntentPlanner.plan(listOf(item)).mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                clipData = ClipData.newRawUri(item.name, uri)
            }
        return dispatch(context, intent, title = context.getString(R.string.storage_chooser_share))
    }

    /**
     * Permanently removes [item] from disk, off the main thread. Returns whether the
     * file is gone (already-absent counts as success so the row still drops).
     */
    suspend fun delete(item: FileItem): Boolean =
        withContext(Dispatchers.IO) {
            val file = File(item.path)
            try {
                !file.exists() || file.delete()
            } catch (e: SecurityException) {
                false
            }
        }

    /**
     * A content URI other apps can read: a content locator is forwarded as-is, a
     * filesystem path is staged into the cache and served via [FileProvider]. Returns
     * null when staging fails (e.g. the file disappeared mid-scan).
     */
    private suspend fun shareUri(
        context: Context,
        item: FileItem,
    ): Uri? =
        if (item.path.startsWith(CONTENT_SCHEME)) {
            Uri.parse(item.path)
        } else {
            withContext(Dispatchers.IO) { stage(context, item) }
        }

    private fun stage(
        context: Context,
        item: FileItem,
    ): Uri? {
        val source = File(item.path)
        if (!source.exists()) return null
        val stageDir = File(context.cacheDir, STAGE_DIR).apply { mkdirs() }
        val staged = File(stageDir, item.name)
        val stale =
            !staged.exists() ||
                staged.length() != source.length() ||
                staged.lastModified() < source.lastModified()
        if (stale) {
            source.copyTo(staged, overwrite = true)
        }
        return try {
            FileProvider.getUriForFile(context, authorityFor(context), staged)
        } catch (e: IllegalArgumentException) {
            null
        }
    }

    private fun dispatch(
        context: Context,
        intent: Intent,
        title: String,
    ): Boolean {
        val chooser =
            Intent.createChooser(intent, title).apply {
                // The launching context may be the application context, not an Activity.
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        return try {
            context.startActivity(chooser)
            true
        } catch (e: ActivityNotFoundException) {
            false
        }
    }
}
