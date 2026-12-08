package com.alxnophis.simpleradio.search.ui.composable

import android.content.ComponentName
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.alxnophis.simpleradio.search.ui.contract.SearchStatus
import com.alxnophis.simpleradio.search.ui.contract.SearchUiState
import com.alxnophis.simpleradio.search.ui.model.SearchStationUiModel
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStation
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import kotlinx.collections.immutable.toImmutableList
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

internal class SearchHostActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val stations =
            (0 until STATION_COUNT)
                .map {
                    SearchStationUiModel(
                        station = FavoriteStation("$it", "Station $it", "https://example.com/$it", null, "MP3", 128, "Spain", votes = it),
                        country = "Spain",
                        isFavorite = false,
                    )
                }.toImmutableList()
        setContent {
            AppTheme {
                SearchScreen(
                    uiState = SearchUiState.initialState.copy(status = SearchStatus.Content, stations = stations),
                    onStationSelected = { _, _ -> },
                    handleEvent = {},
                )
            }
        }
    }

    private companion object {
        const val STATION_COUNT = 40
    }
}

@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
internal class SearchOrientationChangeTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun `GIVEN results scrolled down in portrait WHEN orientation changes to landscape at runtime THEN scroll position is preserved`() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        shadowOf(context.packageManager).addActivityIfNotPresent(ComponentName(context, SearchHostActivity::class.java))

        ActivityScenario.launch(SearchHostActivity::class.java).use {
            composeRule.onNode(hasScrollToIndexAction()).performScrollToIndex(30)
            composeRule.onNodeWithText("Station 30").assertIsDisplayed()

            RuntimeEnvironment.setQualifiers("+w891dp-h411dp-land")
            composeRule.waitForIdle()

            composeRule.onNodeWithText("Station 30").assertIsDisplayed()
        }
    }
}
