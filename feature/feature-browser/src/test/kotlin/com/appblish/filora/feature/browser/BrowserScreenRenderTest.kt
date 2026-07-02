package com.appblish.filora.feature.browser

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.appblish.filora.core.domain.model.FileItem
import com.appblish.filora.core.domain.model.ViewLayout
import com.appblish.filora.core.ui.theme.FiloraTheme
import com.appblish.filora.feature.browser.selection.SelectionState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * APP-175 — JVM render/coverage tests for [BrowserContent].
 *
 * Renders the browser list/grid across its content / loading / empty / error phases and in
 * selection mode so the `BrowserScreenKt` composition contributes to the aggregate Kover
 * coverage line.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class BrowserScreenRenderTest {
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

    private fun file(name: String, dir: Boolean, hidden: Boolean = false) =
        FileItem(
            name = name,
            path = "/storage/emulated/0/Pictures/$name",
            isDirectory = dir,
            sizeBytes = if (dir) 0L else 3_500_000L,
            lastModifiedEpochMillis = 1_700_000_000_000L,
            mimeType = if (dir) null else "image/jpeg",
            extension = if (dir) "" else "jpg",
            isHidden = hidden,
            childCount = if (dir) 4 else null,
        )

    private val entries =
        listOf(
            file("Camera", dir = true),
            file("vacation.jpg", dir = false),
            file("clip.mp4", dir = false),
            file(".thumbnails", dir = true, hidden = true),
        )

    private fun content(uiState: BrowserUiState): @Composable () -> Unit =
        {
            BrowserContent(
                uiState = uiState,
                onItemTap = {},
                onToggleSelection = {},
                onToggleFavorite = {},
                onToggleLayout = {},
                onSortBy = {},
                onToggleHidden = {},
                onRefresh = {},
            )
        }

    @Test
    fun contentList_render() =
        render(
            content(
                BrowserUiState(
                    location = "/storage/emulated/0/Pictures",
                    phase = BrowserUiState.Phase.Content,
                    entries = entries,
                    layout = ViewLayout.List,
                    showHidden = true,
                    favoritePaths = setOf("/storage/emulated/0/Pictures/vacation.jpg"),
                ),
            ),
        )

    @Test
    fun contentGrid_render() =
        render(
            content(
                BrowserUiState(
                    location = "/storage/emulated/0/Pictures",
                    phase = BrowserUiState.Phase.Content,
                    entries = entries,
                    layout = ViewLayout.Grid,
                ),
            ),
        )

    @Test
    fun selectionMode_render() =
        render(
            content(
                BrowserUiState(
                    location = "/storage/emulated/0/Pictures",
                    phase = BrowserUiState.Phase.Content,
                    entries = entries,
                    selection = SelectionState(selected = mapOf("/storage/emulated/0/Pictures/Camera" to true)),
                ),
            ),
        )

    @Test
    fun loading_render() =
        render(content(BrowserUiState(phase = BrowserUiState.Phase.Loading)))

    @Test
    fun empty_render() =
        render(content(BrowserUiState(phase = BrowserUiState.Phase.Empty)))

    @Test
    fun error_render() =
        render(
            content(
                BrowserUiState(
                    phase = BrowserUiState.Phase.Error,
                    errorMessageRes = android.R.string.untitled,
                ),
            ),
        )
}
