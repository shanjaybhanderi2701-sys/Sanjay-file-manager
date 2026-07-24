package com.appblish.filora.core.common.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Redaction-coverage tests for [PathRedactor] (APP-628 — the repro/coverage suite the
 * Security review asks for). The invariant under test: after redaction, no user path or
 * name survives, while the errno/reason text is preserved for diagnostics.
 */
class PathRedactorTest {
    @Test
    fun `redacts an absolute path but keeps the reason`() {
        val result = PathRedactor.redact("Cannot rename: /storage/emulated/0/DCIM/holiday.jpg")
        assertEquals("Cannot rename: ${PathRedactor.REDACTED_PATH}", result)
    }

    @Test
    fun `redacts a bare absolute path with no surrounding reason`() {
        // FileNotFoundException(path) — the whole message is the path.
        assertEquals(
            PathRedactor.REDACTED_PATH,
            PathRedactor.redact("/storage/emulated/0/Download/tax-return-2025.pdf")
        )
    }

    // The finding's motivating example: APP-574 `EACCES … .vaultkey`.
    @Test
    fun `security repro - EACCES message loses the vaultkey path but keeps the errno`() {
        val raw = "open failed: EACCES (Permission denied): /data/user/0/com.appblish.filora/files/.vaultkey"
        val redacted = PathRedactor.redact(raw)

        assertFalse("path leaked", redacted.contains(".vaultkey"))
        assertFalse("path leaked", redacted.contains("/data/user"))
        assertTrue("errno lost", redacted.contains("EACCES"))
        assertTrue("reason lost", redacted.contains("Permission denied"))
        assertEquals("open failed: EACCES (Permission denied): ${PathRedactor.REDACTED_PATH}", redacted)
    }

    @Test
    fun `redacts content and file and http URIs`() {
        assertEquals(
            "Cannot read ${PathRedactor.REDACTED_URI}",
            PathRedactor.redact(
                "Cannot read content://com.android.externalstorage.documents/tree/primary%3ADCIM%2Fsecret.jpg"
            ),
        )
        assertEquals(
            "Cannot open ${PathRedactor.REDACTED_URI}",
            PathRedactor.redact("Cannot open file:///storage/emulated/0/Movies/private.mp4"),
        )
    }

    @Test
    fun `redacts several paths in one message`() {
        val result = PathRedactor.redact("copy /storage/emulated/0/a/b.txt to /storage/emulated/0/c/d.txt failed")
        assertEquals("copy ${PathRedactor.REDACTED_PATH} to ${PathRedactor.REDACTED_PATH} failed", result)
    }

    @Test
    fun `preserves non-path text - MIME types, prose, and numbers`() {
        // A single-slash token is not a path: MIME types and prose must survive verbatim.
        assertEquals(
            "Unsupported type application/octet-stream",
            PathRedactor.redact("Unsupported type application/octet-stream")
        )
        assertEquals("retry now and/or cancel", PathRedactor.redact("retry now and/or cancel"))
        assertEquals("failed after 3 attempts (code 13)", PathRedactor.redact("failed after 3 attempts (code 13)"))
    }

    @Test
    fun `redactName keeps extension as a type hint but drops the stem`() {
        assertEquals("${PathRedactor.REDACTED_PATH}.jpg", PathRedactor.redactName("holiday.jpg"))
        assertEquals("${PathRedactor.REDACTED_PATH}.pdf", PathRedactor.redactName("Bank Statement.pdf"))
    }

    @Test
    fun `redactName drops names with no usable extension`() {
        assertEquals(PathRedactor.REDACTED_PATH, PathRedactor.redactName("Secret Folder"))
        assertEquals(PathRedactor.REDACTED_PATH, PathRedactor.redactName(".hidden"))
        assertEquals(PathRedactor.REDACTED_PATH, PathRedactor.redactName("archive."))
        assertEquals(PathRedactor.REDACTED_PATH, PathRedactor.redactName(null))
        assertEquals(PathRedactor.REDACTED_PATH, PathRedactor.redactName(""))
    }

    @Test
    fun `redactOrNull passes through null and empty`() {
        assertEquals(null, PathRedactor.redactOrNull(null))
        assertEquals("", PathRedactor.redactOrNull(""))
    }
}
