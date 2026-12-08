package com.alxnophis.simpleradio.favorites.ui.composable

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.alxnophis.simpleradio.core.ui.adaptive.LocalBottomOverlayPadding
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.amshove.kluent.shouldBeLessOrEqualTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
internal class FavoritesScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
    fun `GIVEN portrait phone WHEN stations are shown THEN cards are square`() = assertCardsAreSquare()

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN landscape phone WHEN stations are shown THEN cards are square`() = assertCardsAreSquare()

    @Test
    @Config(qualifiers = "w640dp-h320dp-land")
    fun `GIVEN small landscape WHEN stations are shown THEN cards are square`() = assertCardsAreSquare()

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land")
    fun `GIVEN tablet WHEN stations are shown THEN cards are square`() = assertCardsAreSquare()

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
    fun `GIVEN a bottom overlay WHEN scrolled to the last station THEN it is fully above the overlay`() {
        showWithOverlay(overlay = 80.dp)

        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(STATION_COUNT - 1)

        val root = composeRule.onRoot().getUnclippedBoundsInRoot()
        val last = composeRule.onNodeWithText("Station ${STATION_COUNT - 1}").getUnclippedBoundsInRoot()
        last.bottom.value shouldBeLessOrEqualTo root.bottom.value - 80f + 1f
    }

    @Test
    @Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
    fun `GIVEN no bottom overlay WHEN scrolled to the last station THEN it stays within the root bounds`() {
        showWithOverlay(overlay = null)

        composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(STATION_COUNT - 1)

        val root = composeRule.onRoot().getUnclippedBoundsInRoot()
        val last = composeRule.onNodeWithText("Station ${STATION_COUNT - 1}").getUnclippedBoundsInRoot()
        last.bottom.value shouldBeLessOrEqualTo root.bottom.value
    }

    private fun showWithOverlay(overlay: Dp?) {
        composeRule.setContent {
            AppTheme {
                CompositionLocalProvider(LocalBottomOverlayPadding provides (overlay ?: 0.dp)) {
                    FavoritesScreen(
                        uiState = manyStationsState(count = STATION_COUNT),
                        onStationSelected = { _, _ -> },
                        handleEvent = {},
                    )
                }
            }
        }
    }

    private fun assertCardsAreSquare() {
        composeRule.setContent {
            AppTheme {
                FavoritesScreen(
                    uiState = manyStationsState(),
                    onStationSelected = { _, _ -> },
                    handleEvent = {},
                )
            }
        }

        val bounds =
            composeRule
                .onAllNodesWithTag(FavoritesTags.TAG_FAVORITE_CARD)
                .onFirst()
                .getUnclippedBoundsInRoot()

        abs(bounds.right.value - bounds.left.value - (bounds.bottom.value - bounds.top.value)) shouldBeLessOrEqualTo 1f
    }

    private companion object {
        const val STATION_COUNT = 31
    }
}
