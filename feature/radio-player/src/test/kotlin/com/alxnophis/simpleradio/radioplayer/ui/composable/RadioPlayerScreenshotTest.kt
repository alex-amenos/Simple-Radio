package com.alxnophis.simpleradio.radioplayer.ui.composable

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.alxnophis.simpleradio.radioplayer.playback.RadioPlaybackStatus
import com.alxnophis.simpleradio.radioplayer.ui.contract.RadioPlayerUiState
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
internal class RadioPlayerScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun radioPlayerPlaying() {
        val uiState =
            uiState(
                status = RadioPlaybackStatus.Playing,
                canPrevious = true,
                canNext = true,
            )
        composeRule.setContent {
            AppTheme {
                RadioPlayerScreen(
                    uiState,
                    onBack = {},
                    handleEvent = {},
                )
            }
        }

        composeRule
            .onRoot()
            .captureScreenshot(screenName = "RadioPlayerScreen", stateIndex = 0)
    }

    @Test
    fun radioPlayerPlayingDark() {
        val uiState =
            uiState(
                status = RadioPlaybackStatus.Playing,
                canPrevious = true,
                canNext = true,
                isFavorite = true,
            )
        composeRule.setContent {
            AppTheme(darkTheme = true) {
                RadioPlayerScreen(
                    uiState,
                    onBack = {},
                    handleEvent = {},
                )
            }
        }

        composeRule
            .onRoot()
            .captureScreenshot(screenName = "RadioPlayerScreenDark", stateIndex = 0)
    }

    @Test
    fun radioPlayerError() {
        val uiState =
            uiState(
                status = RadioPlaybackStatus.Error,
                canPrevious = false,
                canNext = false,
            )
        composeRule.setContent {
            AppTheme {
                RadioPlayerScreen(
                    uiState,
                    onBack = {},
                    handleEvent = {},
                )
            }
        }

        composeRule
            .onRoot()
            .captureScreenshot(
                screenName = "RadioPlayerScreen",
                stateIndex = 1,
            )
    }

    private fun uiState(
        status: RadioPlaybackStatus,
        canPrevious: Boolean,
        canNext: Boolean,
        isFavorite: Boolean = false,
    ) = RadioPlayerUiState(
        stationName = "Catalunya Ràdio",
        artworkUri = null,
        status = status,
        canPrevious = canPrevious,
        canNext = canNext,
        sleepTimerRemainingMillis = null,
        isFavorite = isFavorite,
    )
}
