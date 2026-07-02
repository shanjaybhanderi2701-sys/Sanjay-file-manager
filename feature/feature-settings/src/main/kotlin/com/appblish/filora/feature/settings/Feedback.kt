package com.appblish.filora.feature.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import java.util.Locale

/**
 * Beta feedback channel (T177, M17). The single swappable target for where beta
 * feedback lands: today a `mailto:` address so triage gets device/build context in
 * the prefilled body. To move feedback to a hosted form instead, point this at an
 * `https://` URL and fire it with [Intent.ACTION_VIEW] in [sendBetaFeedback].
 */
const val BETA_FEEDBACK_EMAIL = "filora-beta@appblish.com"

/**
 * Non-PII metadata attached to a beta feedback report so the bug-triage process has
 * context (app/build version, device, OS, locale). Nothing here identifies the user.
 */
data class FeedbackMetadata(
    val appVersion: String,
    val buildNumber: String,
    val deviceModel: String,
    val androidVersion: String,
    val locale: String,
)

/**
 * The addressed, prefilled feedback email — the full payload of the feedback intent.
 * Kept as a plain value so the recipient, subject, and body (including the metadata
 * footer) can be asserted in a pure unit test without an Android launcher.
 */
data class FeedbackEmail(
    val recipient: String,
    val subject: String,
    val body: String,
)

/** Builds the prefilled feedback email from collected [metadata]. Pure and testable. */
fun betaFeedbackEmail(
    metadata: FeedbackMetadata,
    recipient: String = BETA_FEEDBACK_EMAIL,
): FeedbackEmail =
    FeedbackEmail(
        recipient = recipient,
        subject = "Filora beta feedback (v${metadata.appVersion})",
        body = feedbackBody(metadata),
    )

/**
 * Prefilled body: a blank space for the tester's message, then a metadata footer the
 * triage process reads. Order and labels are stable so triage tooling can parse it.
 */
fun feedbackBody(metadata: FeedbackMetadata): String =
    buildString {
        appendLine()
        appendLine()
        appendLine("———")
        appendLine("Please describe the issue or feedback above this line.")
        appendLine("App version: ${metadata.appVersion} (${metadata.buildNumber})")
        appendLine("Device: ${metadata.deviceModel}")
        appendLine("Android: ${metadata.androidVersion}")
        append("Locale: ${metadata.locale}")
    }

/** Collects non-PII device/build metadata for a feedback report. */
fun deviceFeedbackMetadata(context: Context): FeedbackMetadata {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    return FeedbackMetadata(
        appVersion = info.versionName ?: "unknown",
        buildNumber = PackageInfoCompat.getLongVersionCode(info).toString(),
        deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
        androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        locale = Locale.getDefault().toLanguageTag(),
    )
}

/** Builds the `mailto:` intent that opens the user's email client, prefilled. */
fun feedbackEmailIntent(email: FeedbackEmail): Intent =
    Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", email.recipient, null)).apply {
        putExtra(Intent.EXTRA_SUBJECT, email.subject)
        putExtra(Intent.EXTRA_TEXT, email.body)
    }

/**
 * Opens the beta feedback channel from Settings (T177). The user opts in by tapping
 * the row; only then is any metadata gathered or sent. A missing email client must
 * not crash the app — the intent is best-effort, mirroring the About screen links.
 */
fun sendBetaFeedback(context: Context) {
    val intent = feedbackEmailIntent(betaFeedbackEmail(deviceFeedbackMetadata(context)))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // No email client installed — nothing to open.
    }
}
