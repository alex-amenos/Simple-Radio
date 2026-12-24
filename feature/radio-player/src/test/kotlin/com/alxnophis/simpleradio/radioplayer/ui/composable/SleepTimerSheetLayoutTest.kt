package com.alxnophis.simpleradio.radioplayer.ui.composable

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.alxnophis.simpleradio.radioplayer.R
import com.alxnophis.simpleradio.radioplayer.playback.RadioPlaybackStatus
import com.alxnophis.simpleradio.radioplayer.ui.contract.RadioPlayerEvent
import com.alxnophis.simpleradio.radioplayer.ui.contract.RadioPlayerUiState
import org.amshove.kluent.shouldBeEqualTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
internal class SleepTimerSheetLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<RadioPlayerEvent>()

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN a short landscape window WHEN the sleep timer sheet is open THEN Off can be reached and turns the timer off`() {
        openSheet()

        composeRule
            .onNodeWithText("Off")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        events shouldBeEqualTo listOf(RadioPlayerEvent.SetSleepTimer(null))
    }

    @Test
    @Config(qualifiers = "w640dp-h320dp-land")
    fun `GIVEN a very short landscape window WHEN the sleep timer sheet is open THEN Off can be reached and turns the timer off`() {
        openSheet()

        composeRule
            .onNodeWithText("Off")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        events shouldBeEqualTo listOf(RadioPlayerEvent.SetSleepTimer(null))
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun `GIVEN a portrait window WHEN the sleep timer sheet is open THEN Off is displayed`() {
        openSheet()

        composeRule.onNodeWithText("Off").assertIsDisplayed()
    }

    private fun openSheet() {
        composeRule.setContent {
            AppTheme {
                RadioPlayerScreen(
                    uiState =
                        RadioPlayerUiState(
                            stationName = "Catalunya Ràdio",
                            artworkUri = null,
                            status = RadioPlaybackStatus.Playing,
                            canPrevious = true,
                            canNext = true,
                            sleepTimerRemainingMillis = null,
                            isFavorite = null,
                        ),
                    onBack = {},
                    handleEvent = { events += it },
                )
            }
        }
        composeRule
            .onNodeWithContentDescription(RuntimeEnvironment.getApplication().getString(R.string.radioplayer_sleep_timer))
            .performClick()
        composeRule.waitForIdle()
    }
}
