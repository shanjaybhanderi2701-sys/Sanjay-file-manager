package com.appblish.filora.feature.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.appblish.filora.core.domain.model.SortOrder
import com.appblish.filora.core.domain.model.ThemeMode
import com.appblish.filora.core.domain.model.UserPreferences
import com.appblish.filora.core.domain.model.ViewLayout
import com.appblish.filora.core.ui.theme.FiloraTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * APP-175 — JVM render/coverage tests for [SettingsContent].
 *
 * Renders the settings surface across theme / layout / sort preference permutations so the
 * `SettingsScreenKt` composition runs under the aggregate Kover coverage line.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class SettingsScreenRenderTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render(
        darkTheme: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        composeRule.setContent {
            FiloraTheme(darkTheme = darkTheme, dynamicColor = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    content()
                }
            }
        }
        composeRule.onRoot().assertExists()
    }

    @Test
    fun defaults_render() =
        render {
            SettingsContent(preferences = UserPreferences.Default)
        }

    @Test
    fun customized_render_dark() =
        render(darkTheme = true) {
            SettingsContent(
                preferences =
                    UserPreferences(
                        themeMode = ThemeMode.Dark,
                        useDynamicColor = false,
                        showHiddenFiles = true,
                        defaultViewLayout = ViewLayout.Grid,
                        defaultSortOrder =
                            SortOrder(
                                by = SortOrder.By.Size,
                                ascending = false,
                                foldersFirst = false,
                            ),
                    ),
                onOpenAbout = {},
                onSendFeedback = {},
            )
        }

    @Test
    fun lightTheme_render() =
        render {
            SettingsContent(
                preferences =
                    UserPreferences(
                        themeMode = ThemeMode.Light,
                        useDynamicColor = true,
                        showHiddenFiles = false,
                        defaultViewLayout = ViewLayout.List,
                        defaultSortOrder = SortOrder(by = SortOrder.By.DateModified),
                    ),
            )
        }
}
