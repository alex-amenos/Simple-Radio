package com.alxnophis.simpleradio.settings.ui.composable

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.alxnophis.simpleradio.settings.ui.composable.provider.SettingsPreviewProvider
import com.alxnophis.simpleradio.settings.ui.contract.SettingsUiState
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
internal class SettingsScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun settingsPortrait() = capture("SettingsScreenPortrait")

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun settingsLandscape() = capture("SettingsScreenLandscape")

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land")
    fun settingsTablet() = capture("SettingsScreenTablet")

    private fun capture(screenName: String) {
        composeRule.setContent {
            AppTheme {
                SettingsScreen(
                    state = SettingsPreviewProvider().values.first(),
                    appVersion = APP_VERSION,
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

    private companion object {
        const val APP_VERSION = "1.0.0"
    }
}
