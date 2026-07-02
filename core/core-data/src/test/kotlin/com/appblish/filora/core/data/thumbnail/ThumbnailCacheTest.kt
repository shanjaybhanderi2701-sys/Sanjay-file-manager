package com.appblish.filora.core.data.thumbnail

import android.graphics.Bitmap
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit tests for [ThumbnailCache] (T162, FR-6.2). The eviction maths live in
 * [BoundedLruCacheTest]; this pins the bitmap-typed wrapper — that entries are sized by
 * their real allocation, retrievable by key, and cleared on demand. Robolectric supplies
 * working [Bitmap]s under the JVM (no emulator).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ThumbnailCacheTest {
    private fun bitmap(
        width: Int = 8,
        height: Int = 8,
    ): Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

    private fun key(path: String): ThumbnailKey =
        ThumbnailKey(sourcePath = path, targetWidthPx = 8, targetHeightPx = 8, lastModifiedEpochMillis = 0L)

    @Test
    fun `put then get returns the cached bitmap`() {
        val cache = ThumbnailCache(maxSizeBytes = 1_000_000)
        val bmp = bitmap()

        cache.put(key("a"), bmp)

        assertThat(cache.get(key("a"))).isSameInstanceAs(bmp)
        assertThat(cache.count).isEqualTo(1)
        assertThat(cache.sizeBytes).isEqualTo(bmp.allocationByteCount.toLong())
    }

    @Test
    fun `get returns null for an absent key`() {
        val cache = ThumbnailCache(maxSizeBytes = 1_000_000)

        assertThat(cache.get(key("missing"))).isNull()
    }

    @Test
    fun `clear empties the cache`() {
        val cache = ThumbnailCache(maxSizeBytes = 1_000_000)
        cache.put(key("a"), bitmap())
        cache.put(key("b"), bitmap())

        cache.clear()

        assertThat(cache.count).isEqualTo(0)
        assertThat(cache.sizeBytes).isEqualTo(0)
        assertThat(cache.get(key("a"))).isNull()
    }

    @Test
    fun `exceeding the byte budget evicts the least-recently-used entry`() {
        val single = bitmap().allocationByteCount.toLong()
        // Budget holds exactly one bitmap, so inserting a second evicts the first.
        val cache = ThumbnailCache(maxSizeBytes = single)

        cache.put(key("first"), bitmap())
        cache.put(key("second"), bitmap())

        assertThat(cache.get(key("first"))).isNull()
        assertThat(cache.get(key("second"))).isNotNull()
        assertThat(cache.count).isEqualTo(1)
    }
}
