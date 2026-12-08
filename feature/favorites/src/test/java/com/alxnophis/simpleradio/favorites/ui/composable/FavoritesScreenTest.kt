package com.alxnophis.simpleradio.favorites.ui.composable

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import org.amshove.kluent.shouldBeGreaterOrEqualTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
internal class FavoritesScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN landscape phone WHEN stations are shown THEN at least three rows of cards are fully visible`() {
        composeRule.setContent {
            AppTheme {
                FavoritesScreen(
                    uiState = manyStationsState(),
                    onStationSelected = { _, _ -> },
                    handleEvent = {},
                )
            }
        }

        composeRule.onNodeWithText("Station 0").assertIsDisplayed()
        val rootHeight =
            composeRule
                .onRoot()
                .getUnclippedBoundsInRoot()
                .bottom.value
        val fullyVisibleRowTops = (0 until 14).mapNotNull { fullyVisibleStationTop(it, rootHeight) }.distinct()

        // 3 rows: square cards fit only 2 fully at 411dp high, so 3 proves the shorter landscape cards are applied
        fullyVisibleRowTops.size shouldBeGreaterOrEqualTo 3
    }

    private fun fullyVisibleStationTop(
        index: Int,
        rootHeight: Float,
    ): Float? {
        val node = composeRule.onNodeWithText("Station $index")
        if (!node.isDisplayed()) return null
        val bounds = node.getUnclippedBoundsInRoot()
        return if (bounds.bottom.value <= rootHeight) bounds.top.value else null
    }
}
