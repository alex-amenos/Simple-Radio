package com.alxnophis.simpleradio.favorites.ui.composable

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.alxnophis.simpleradio.favorites.ui.composable.provider.FavoritesPreviewProvider
import com.alxnophis.simpleradio.favorites.ui.contract.FavoritesStatus
import com.alxnophis.simpleradio.favorites.ui.contract.FavoritesUiState
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStation
import com.alxnophis.simpleradio.testing.screenshot.ScreenshotTestUtils.captureScreenshot
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import kotlinx.collections.immutable.toImmutableList
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
internal class FavoritesScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun favoritesPortrait() =
        capture(
            screenName = "FavoritesScreenPortrait",
            uiState = FavoritesPreviewProvider().values.first(),
        )

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun favoritesLandscape() = capture("FavoritesScreenLandscape", manyStationsState())

    @Test
    @Config(qualifiers = "w640dp-h320dp-land")
    fun favoritesSmallLandscape() = capture("FavoritesScreenSmallLandscape", manyStationsState())

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land")
    fun favoritesTablet() = capture("FavoritesScreenTablet", manyStationsState())

    private fun capture(
        screenName: String,
        uiState: FavoritesUiState,
    ) {
        composeRule.setContent {
            AppTheme {
                FavoritesScreen(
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

internal fun manyStationsState(count: Int = 14): FavoritesUiState =
    FavoritesUiState(
        status = FavoritesStatus.Content,
        stations =
            List(count) { index ->
                FavoriteStation("$index", "Station $index", "https://example.com/$index", null, "MP3", 128, "Spain")
            }.toImmutableList(),
    )
