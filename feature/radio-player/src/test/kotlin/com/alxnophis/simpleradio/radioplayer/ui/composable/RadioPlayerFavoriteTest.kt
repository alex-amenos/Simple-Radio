package com.alxnophis.simpleradio.radioplayer.ui.composable

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.alxnophis.simpleradio.radioplayer.R
import com.alxnophis.simpleradio.radioplayer.playback.RadioPlaybackStatus
import com.alxnophis.simpleradio.radioplayer.ui.contract.RadioPlayerEvent
import com.alxnophis.simpleradio.radioplayer.ui.contract.RadioPlayerUiState
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

private const val STATION = "Catalunya Ràdio"

@RunWith(RobolectricTestRunner::class)
internal class RadioPlayerFavoriteTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<RadioPlayerEvent>()

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun `GIVEN a portrait window and not a favorite WHEN the star is clicked THEN ToggleFavorite is dispatched`() {
        assertAddStarDispatchesToggle()
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN a landscape window and not a favorite WHEN the star is clicked THEN ToggleFavorite is dispatched`() {
        assertAddStarDispatchesToggle()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun `GIVEN a favorite station WHEN shown THEN the star offers to remove it`() {
        setScreen(isFavorite = true)

        composeRule.onNodeWithContentDescription(removeDescription()).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(addDescription()).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun `GIVEN no station that can be saved WHEN shown THEN there is no star`() {
        setScreen(isFavorite = null)

        composeRule.onNodeWithContentDescription(addDescription()).assertDoesNotExist()
        composeRule.onNodeWithContentDescription(removeDescription()).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun `GIVEN a portrait window WHEN shown THEN the star is in the top right corner`() {
        assertStarInTopRightCorner()
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN a landscape window WHEN shown THEN the star is in the top right corner`() {
        assertStarInTopRightCorner()
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp")
    fun `GIVEN a narrow portrait error WHEN shown THEN the banner does not cover the star`() {
        assertBannerDoesNotCoverStar()
    }

    @Test
    @Config(qualifiers = "w640dp-h320dp-land")
    fun `GIVEN a short landscape error WHEN shown THEN the banner does not cover the star`() {
        assertBannerDoesNotCoverStar()
    }

    @Test
    @Config(qualifiers = "w411dp-h400dp-land")
    fun `GIVEN a split screen window with an error WHEN shown THEN the banner does not cover the star`() {
        assertBannerDoesNotCoverStar()
    }

    private fun assertAddStarDispatchesToggle() {
        setScreen(isFavorite = false)

        composeRule.onNodeWithContentDescription(addDescription()).performClick()

        events shouldBeEqualTo listOf(RadioPlayerEvent.ToggleFavorite)
    }

    private fun assertStarInTopRightCorner() {
        setScreen(isFavorite = false)

        val root = composeRule.onRoot().getUnclippedBoundsInRoot()
        val star = composeRule.onNodeWithContentDescription(addDescription()).getUnclippedBoundsInRoot()
        val back = composeRule.onNodeWithContentDescription(string(R.string.radioplayer_back)).getUnclippedBoundsInRoot()

        (root.right - star.right) shouldBeEqualTo 16.dp
        star.top shouldBeEqualTo back.top
    }

    private fun assertBannerDoesNotCoverStar() {
        setScreen(isFavorite = false, status = RadioPlaybackStatus.Error)

        val star = composeRule.onNodeWithContentDescription(addDescription()).getUnclippedBoundsInRoot()
        val banner =
            composeRule
                .onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
                .getUnclippedBoundsInRoot()

        (banner.right <= star.left || banner.top >= star.bottom).shouldBeTrue()
    }

    private fun addDescription() = string(R.string.radioplayer_cd_add_favorite, STATION)

    private fun removeDescription() = string(R.string.radioplayer_cd_remove_favorite, STATION)

    private fun string(
        id: Int,
        vararg args: Any,
    ) = RuntimeEnvironment.getApplication().getString(id, *args)

    private fun setScreen(
        isFavorite: Boolean?,
        status: RadioPlaybackStatus = RadioPlaybackStatus.Playing,
    ) {
        composeRule.setContent {
            AppTheme {
                RadioPlayerScreen(
                    uiState =
                        RadioPlayerUiState(
                            stationName = STATION,
                            artworkUri = null,
                            status = status,
                            canPrevious = true,
                            canNext = true,
                            sleepTimerRemainingMillis = null,
                            isFavorite = isFavorite,
                        ),
                    onBack = {},
                    handleEvent = { events += it },
                )
            }
        }
    }
}
