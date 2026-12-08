package com.alxnophis.simpleradio.favorites.ui.composable

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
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
}
