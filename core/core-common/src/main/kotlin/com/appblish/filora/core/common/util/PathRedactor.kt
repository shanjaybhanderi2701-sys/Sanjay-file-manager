package com.appblish.filora.core.common.util

/**
 * Strips filesystem paths, document URIs, and bare file/folder names out of arbitrary
 * text so diagnostic strings never carry user content off the device
 * (APP-628 — child of the APP-619 Crashlytics review, finding 3).
 *
 * Filora is a file manager: an uncaught-exception message routinely embeds the exact
 * path the user was acting on (e.g. `EACCES … /storage/emulated/0/DCIM/holiday.jpg`).
 * Firebase Crashlytics uploads exception messages verbatim, so any such path/name would
 * leave the device as diagnostics PII. The standing rule is therefore: **keep the
 * reason/errno, drop the name.** Storage-layer code that constructs or rethrows an
 * IO/SAF exception runs its message through [redact] (for values that may contain a
 * path/URI) or interpolates [redactName] (for values known to be a bare name) first.
 *
 * Pure JVM — no Android dependency — so it lives in `core-common` and is fully
 * unit-testable on the JVM.
 */
object PathRedactor {
    /** Placeholder substituted for an absolute path or a redacted name with no type hint. */
    const val REDACTED_PATH: String = "<redacted-path>"

    /** Placeholder substituted for a document/content/file URI. */
    const val REDACTED_URI: String = "<redacted-uri>"

    // A URI: `scheme://opaque` (content://, file://, http://…). The opaque part runs to
    // the next whitespace/quote/angle bracket so the whole thing — including any encoded
    // path such as `…/tree/primary%3ADCIM%2Fsecret` — is consumed in one go.
    private val URI = Regex("""\b[a-zA-Z][a-zA-Z0-9+.\-]*://[^\s"'<>]+""")

    // An absolute POSIX path with at least two separators, e.g. `/storage/emulated/0/x.jpg`
    // or `/a/b`. Requiring `(segment/)+ segment*` means a lone root (`/data`) and, more
    // importantly, prose or MIME types with a single slash (`application/octet-stream`,
    // `and/or`, `TCP/IP`) are left untouched — only real path-shaped tokens are redacted.
    private val ABSOLUTE_PATH = Regex("""/(?:[^\s/\\"'<>|:*?]+/)+[^\s/\\"'<>|:*?]*""")

    /**
     * Returns [message] with every embedded document URI and absolute path replaced by a
     * fixed placeholder. Reason words, errno codes (EACCES/ENOENT), and numbers survive.
     * URIs are stripped before paths so an encoded path inside a URI is not partially left
     * behind.
     */
    fun redact(message: String): String =
        message
            .replace(URI, REDACTED_URI)
            .replace(ABSOLUTE_PATH, REDACTED_PATH)

    /** Null-tolerant variant for values such as [Throwable.message]. */
    fun redactOrNull(message: String?): String? = message?.let(::redact)

    /**
     * Redacts a value that is known to be a bare file/folder name (no directory
     * component), preserving only a simple file extension as a non-identifying type hint:
     * `holiday.jpg` -> `<redacted-path>.jpg`, `Secret Folder` -> `<redacted-path>`,
     * `.hidden` (a dotfile, no real extension) -> `<redacted-path>`.
     */
    fun redactName(name: String?): String {
        if (name.isNullOrBlank()) return REDACTED_PATH
        val dot = name.lastIndexOf('.')
        // A leading-dot dotfile or a trailing dot carries no usable extension.
        val hasExt = dot in 1 until name.length - 1
        val ext = if (hasExt) name.substring(dot + 1) else null
        return if (ext != null && ext.all(Char::isLetterOrDigit)) "$REDACTED_PATH.$ext" else REDACTED_PATH
    }
}
