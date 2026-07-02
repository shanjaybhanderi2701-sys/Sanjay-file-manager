package com.appblish.filora.feature.storage

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.appblish.filora.core.domain.model.CategoryUsage
import com.appblish.filora.core.domain.model.MediaCategory
import com.appblish.filora.core.domain.model.StorageBreakdown
import com.appblish.filora.core.domain.model.StorageVolume
import com.appblish.filora.core.domain.model.VolumeBreakdown
import com.appblish.filora.core.ui.theme.FiloraTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * APP-175 — JVM render/coverage tests for [StorageContent].
 *
 * Robolectric renders real Compose on the JVM (no emulator), so exercising the stateless
 * screen composable across its loaded / loading / error / empty states executes the
 * `StorageScreenKt` composition and feeds the aggregate Kover coverage line. These are
 * render-smoke tests (compose without crashing); behavioural assertions live in the
 * instrumented `androidTest` suite.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class StorageScreenRenderTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render(content: @Composable () -> Unit) {
        composeRule.setContent {
            FiloraTheme(darkTheme = false, dynamicColor = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    content()
                }
            }
        }
        composeRule.onRoot().assertExists()
    }

    private fun volume(id: String, primary: Boolean, removable: Boolean) =
        StorageVolume(
            id = id,
            label = if (primary) "Internal Storage" else "SD Card",
            rootPath = "/storage/$id",
            totalBytes = 128_000_000_000L,
            availableBytes = 64_000_000_000L,
            isRemovable = removable,
            isPrimary = primary,
        )

    private fun populatedBreakdown() =
        StorageBreakdown(
            volumes =
                listOf(
                    VolumeBreakdown(
                        volume = volume("primary", primary = true, removable = false),
                        categories =
                            MediaCategory.entries.mapIndexed { i, cat ->
                                CategoryUsage(
                                    category = cat,
                                    sizeBytes = (i + 1) * 1_000_000_000L,
                                    itemCount = (i + 1) * 25,
                                )
                            },
                    ),
                    VolumeBreakdown(
                        volume = volume("sdcard", primary = false, removable = true),
                        categories =
                            listOf(
                                CategoryUsage(MediaCategory.Images, 2_000_000_000L, 40),
                                CategoryUsage(MediaCategory.Video, 8_000_000_000L, 12),
                            ),
                    ),
                ),
        )

    @Test
    fun loaded_render() =
        render {
            StorageContent(
                uiState = StorageUiState(isLoading = false, breakdown = populatedBreakdown()),
                onOpenCategory = { _, _ -> },
                onOpenLargestFiles = {},
                onOpenRecycleBin = {},
            )
        }

    @Test
    fun loaded_render_dark() {
        composeRule.setContent {
            FiloraTheme(darkTheme = true, dynamicColor = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    StorageContent(
                        uiState = StorageUiState(isLoading = false, breakdown = populatedBreakdown()),
                        onOpenCategory = { _, _ -> },
                        onOpenLargestFiles = {},
                        onOpenRecycleBin = {},
                    )
                }
            }
        }
        composeRule.onRoot().assertExists()
    }

    @Test
    fun loading_render() =
        render {
            StorageContent(
                uiState = StorageUiState(isLoading = true, breakdown = null),
                onOpenCategory = { _, _ -> },
                onOpenLargestFiles = {},
                onOpenRecycleBin = {},
            )
        }

    @Test
    fun error_render() =
        render {
            StorageContent(
                uiState =
                    StorageUiState(
                        isLoading = false,
                        breakdown = null,
                        errorMessageRes = android.R.string.untitled,
                    ),
                onOpenCategory = { _, _ -> },
                onOpenLargestFiles = {},
                onOpenRecycleBin = {},
            )
        }

    @Test
    fun empty_render() =
        render {
            StorageContent(
                uiState = StorageUiState(isLoading = false, breakdown = StorageBreakdown(volumes = emptyList())),
                onOpenCategory = { _, _ -> },
                onOpenLargestFiles = {},
                onOpenRecycleBin = {},
            )
        }
}
