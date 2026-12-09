package com.alxnophis.simpleradio.search.ui.composable

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.alxnophis.simpleradio.search.ui.contract.SearchStatus
import com.alxnophis.simpleradio.search.ui.contract.SearchUiState
import com.alxnophis.simpleradio.testing.screenshot.ScreenshotTestUtils.captureScreenshot
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
internal class SearchScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun searchPortrait() = capture("SearchScreenPortrait", contentState())

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun searchLandscape() = capture("SearchScreenLandscape", contentState())

    @Test
    @Config(qualifiers = "w640dp-h320dp-land")
    fun searchSmallLandscape() = capture("SearchScreenSmallLandscape", contentState())

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land")
    fun searchTablet() = capture("SearchScreenTablet", contentState())

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun searchLandscapeEmpty() = capture("SearchScreenLandscapeEmpty", stateWithStatus(SearchStatus.Empty))

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun searchLandscapeError() = capture("SearchScreenLandscapeError", stateWithStatus(SearchStatus.Offline))

    private fun capture(
        screenName: String,
        uiState: SearchUiState,
    ) {
        composeRule.setContent {
            AppTheme {
                SearchScreen(
                    uiState = uiState,
                    onStationSelected = { _, _ -> },
                    handleEvent = {},
                )
            }
        }
        composeRule
            .onRoot()
            .captureScreenshot(
                screenName = screenName,
                stateIndex = 0,
            )
    }
}
