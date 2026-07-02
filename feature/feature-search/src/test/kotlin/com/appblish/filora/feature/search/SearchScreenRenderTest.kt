package com.appblish.filora.feature.search

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.appblish.filora.core.domain.model.FileItem
import com.appblish.filora.core.domain.model.FileTypeFilter
import com.appblish.filora.core.domain.model.SearchFilter
import com.appblish.filora.core.ui.theme.FiloraTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * APP-175 — JVM render/coverage tests for [SearchContent].
 *
 * Renders the search surface across results / empty / searching states and with active
 * filter chips so the `SearchScreenKt` composition contributes to the aggregate Kover line.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class SearchScreenRenderTest {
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

    private fun file(name: String) =
        FileItem(
            name = name,
            path = "/storage/emulated/0/Pictures/$name",
            isDirectory = false,
            sizeBytes = 3_000_000L,
            lastModifiedEpochMillis = 1_700_000_000_000L,
            mimeType = "image/jpeg",
            extension = "jpg",
        )

    private fun content(uiState: SearchUiState): @Composable () -> Unit =
        {
            SearchContent(
                uiState = uiState,
                onQueryChange = {},
                onToggleType = {},
                onSelectSize = {},
                onSelectDate = {},
                onRemoveChip = {},
                onOpenResult = {},
            )
        }

    @Test
    fun results_render() =
        render(
            content(
                SearchUiState(
                    query = "photo",
                    results = listOf(file("photo1.jpg"), file("photo2.jpg")),
                    hasSearched = true,
                ),
            ),
        )

    @Test
    fun resultsWithChips_render() =
        render(
            content(
                SearchUiState(
                    query = "report",
                    filter = SearchFilter(types = setOf(FileTypeFilter.Image, FileTypeFilter.Document)),
                    selectedSize = SizeBucket.Large,
                    selectedDate = DateBucket.Week,
                    results = listOf(file("report.jpg")),
                    hasSearched = true,
                ),
            ),
        )

    @Test
    fun empty_render() =
        render(
            content(
                SearchUiState(query = "nomatch", results = emptyList(), hasSearched = true),
            ),
        )

    @Test
    fun searching_render() =
        render(
            content(
                SearchUiState(query = "loading", isSearching = true, hasSearched = true),
            ),
        )

    @Test
    fun idle_render() = render(content(SearchUiState()))
}
