package com.alxnophis.simpleradio.radioplayer.ui.composable

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.alxnophis.simpleradio.radioplayer.playback.RadioPlaybackStatus
import com.alxnophis.simpleradio.radioplayer.ui.contract.RadioPlayerBarUiState
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
internal class RadioPlayerBarLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land")
    fun `GIVEN a tablet window WHEN bar is shown THEN it is limited to max width and centered`() {
        setBar()

        val root = composeRule.onRoot().getUnclippedBoundsInRoot()
        val bar = composeRule.onNodeWithTag(RadioPlayerBarTags.TAG_RADIO_PLAYER_BAR).getUnclippedBoundsInRoot()

        assertEquals(MINI_PLAYER_MAX_WIDTH.value, bar.width.value, 1f)
        assertEquals(root.width.value / 2, bar.left.value + bar.width.value / 2, 1f)
    }

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
    fun `GIVEN a phone portrait window WHEN bar is shown THEN it fills width minus margins and is centered`() {
        setBar()

        val root = composeRule.onRoot().getUnclippedBoundsInRoot()
        val bar = composeRule.onNodeWithTag(RadioPlayerBarTags.TAG_RADIO_PLAYER_BAR).getUnclippedBoundsInRoot()

        assertEquals(root.width.value - 2 * 8.dp.value, bar.width.value, 1f)
        assertEquals(root.width.value / 2, bar.left.value + bar.width.value / 2, 1f)
    }

    private fun setBar() {
        composeRule.setContent {
            AppTheme {
                RadioPlayerBar(
                    uiState =
                        RadioPlayerBarUiState(
                            isVisible = true,
                            stationName = "BBC Radio 1",
                            artworkUri = null,
                            status = RadioPlaybackStatus.Playing,
                        ),
                    onOpenPlayer = {},
                    onPlayPauseClick = {},
                )
            }
        }
    }
}
