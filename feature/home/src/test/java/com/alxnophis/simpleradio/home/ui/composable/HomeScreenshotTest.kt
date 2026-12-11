package com.alxnophis.simpleradio.home.ui.composable

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.alxnophis.simpleradio.home.ui.contract.HomeTab
import com.alxnophis.simpleradio.home.ui.contract.HomeUiState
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
internal class HomeScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homePortrait() = capture("HomeScreenPortrait")

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun homeLandscape() = capture("HomeScreenLandscape")

    @Test
    @Config(qualifiers = "w640dp-h320dp-land")
    fun homeSmallLandscape() = capture("HomeScreenSmallLandscape")

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land")
    fun homeTablet() = capture("HomeScreenTablet")

    private fun capture(screenName: String) {
        composeRule.setContent {
            AppTheme {
                HomeScreen(
                    uiState = HomeUiState(selectedTab = HomeTab.Favorites),
                    handleEvent = {},
                    favoritesContent = { Text(text = "Favorites content") },
                    searchContent = { Text(text = "Search content") },
                    settingsContent = { Text(text = "Settings content") },
                    miniPlayerContent = { Text(text = "Mini player") },
                    onBack = {},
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
