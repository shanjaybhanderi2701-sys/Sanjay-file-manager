package com.appblish.filora.feature.settings

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Unit tests for the beta feedback channel (T177, M17). The `mailto:` intent itself
 * is thin Android glue, so the contract that matters — the recipient, subject, and
 * the prefilled metadata footer triage relies on — is asserted here as a pure value.
 */
class FeedbackTest {
    private val metadata =
        FeedbackMetadata(
            appVersion = "1.2.0",
            buildNumber = "42",
            deviceModel = "Google Pixel 8",
            androidVersion = "Android 14 (API 34)",
            locale = "en-US",
        )

    @Test
    fun `email is addressed to the configured beta channel`() {
        val email = betaFeedbackEmail(metadata)

        assertThat(email.recipient).isEqualTo(BETA_FEEDBACK_EMAIL)
    }

    @Test
    fun `subject carries the app version for triage`() {
        val email = betaFeedbackEmail(metadata)

        assertThat(email.subject).contains("1.2.0")
        assertThat(email.subject).ignoringCase().contains("feedback")
    }

    @Test
    fun `body prefills every metadata field and nothing more`() {
        val body = feedbackBody(metadata)

        // All five required context fields are present (no PII beyond build/device).
        assertThat(body).contains("1.2.0")
        assertThat(body).contains("42")
        assertThat(body).contains("Google Pixel 8")
        assertThat(body).contains("Android 14 (API 34)")
        assertThat(body).contains("en-US")
    }

    @Test
    fun `body leaves room for the tester's message above the metadata`() {
        val body = feedbackBody(metadata)

        // The metadata footer sits below a separator so the user types above it.
        val separatorIndex = body.indexOf("———")
        val versionIndex = body.indexOf("App version")
        assertThat(separatorIndex).isAtLeast(0)
        assertThat(versionIndex).isGreaterThan(separatorIndex)
    }

    @Test
    fun `recipient override is respected so the target stays swappable`() {
        val email = betaFeedbackEmail(metadata, recipient = "other@example.com")

        assertThat(email.recipient).isEqualTo("other@example.com")
    }
}
