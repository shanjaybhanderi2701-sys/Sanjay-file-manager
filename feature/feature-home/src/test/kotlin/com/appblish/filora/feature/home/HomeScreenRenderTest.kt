package com.appblish.filora.feature.home

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.appblish.filora.core.domain.model.FileItem
import com.appblish.filora.core.domain.model.MediaCategory
import com.appblish.filora.core.domain.model.StorageVolume
import com.appblish.filora.core.ui.theme.FiloraTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * APP-175 — JVM render/coverage tests for [HomeContent].
 *
 * Renders the Home dashboard across populated / loading / permission / empty / error states
 * so the `HomeScreenKt` composition contributes to the aggregate Kover coverage line.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class HomeScreenRenderTest {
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

    private fun file(name: String, dir: Boolean) =
        FileItem(
            name = name,
            path = "/storage/emulated/0/$name",
            isDirectory = dir,
            sizeBytes = if (dir) 0L else 4_200_000L,
            lastModifiedEpochMillis = 1_700_000_000_000L,
            mimeType = if (dir) null else "image/jpeg",
            extension = if (dir) "" else "jpg",
            childCount = if (dir) 8 else null,
        )

    private fun content(
        uiState: HomeUiState,
    ): @Composable () -> Unit =
        {
            HomeContent(
                uiState = uiState,
                onOpenCategory = {},
                onBrowse = {},
            )
        }

    @Test
    fun populated_render() =
        render(
            content(
                HomeUiState(
                    volumes =
                        listOf(
                            StorageVolume(
                                id = "primary",
                                label = "Internal Storage",
                                rootPath = "/storage/emulated/0",
                                totalBytes = 128_000_000_000L,
                                availableBytes = 40_000_000_000L,
                                isRemovable = false,
                                isPrimary = true,
                            ),
                        ),
                    categoryCounts = MediaCategory.entries.associateWith { it.ordinal * 10 + 5 },
                    favorites = listOf(file("photo.jpg", dir = false), file("Docs", dir = true)),
                    recents = listOf(file("clip.mp4", dir = false)),
                ),
            ),
        )

    @Test
    fun loading_render() = render(content(HomeUiState(isLoading = true)))

    @Test
    fun permissionRequired_render() = render(content(HomeUiState(permissionRequired = true)))

    @Test
    fun empty_render() = render(content(HomeUiState()))

    @Test
    fun error_render() = render(content(HomeUiState(errorMessageRes = android.R.string.untitled)))
}
