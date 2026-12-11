package com.alxnophis.simpleradio.home.ui.composable

import android.content.ComponentName
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.alxnophis.simpleradio.home.ui.contract.HomeEvent
import com.alxnophis.simpleradio.home.ui.contract.HomeTab
import com.alxnophis.simpleradio.home.ui.contract.HomeUiState
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.amshove.kluent.shouldBeEqualTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

internal class HomeHostActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var selectedTab by rememberSaveable { mutableStateOf(HomeTab.Favorites) }
            AppTheme {
                HomeScreen(
                    uiState = HomeUiState(selectedTab = selectedTab),
                    handleEvent = { if (it is HomeEvent.SelectTab) selectedTab = it.tab },
                    favoritesContent = { Text(text = "Favorites") },
                    searchContent = {
                        var count by rememberSaveable { mutableIntStateOf(0) }
                        Text(text = "Search count $count", modifier = Modifier.clickable { count++ })
                    },
                    settingsContent = { Text(text = "Settings") },
                    onBack = {},
                )
            }
        }
    }
}

@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
internal class HomeOrientationChangeTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun `GIVEN a rememberSaveable value in the Search tab WHEN orientation changes to landscape at runtime THEN selected tab and value survive`() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        shadowOf(context.packageManager).addActivityIfNotPresent(ComponentName(context, HomeHostActivity::class.java))

        ActivityScenario.launch(HomeHostActivity::class.java).use {
            composeRule.onNodeWithTag(HomeTags.tabTag(HomeTab.Search)).performClick()
            composeRule.onNodeWithText("Search count 0").performClick()
            composeRule.onNodeWithText("Search count 1").assertIsDisplayed()
            val portraitTop = composeRule.onNodeWithTag(HomeTags.tabTag(HomeTab.Search)).getUnclippedBoundsInRoot().top
            val portraitFavoritesTop = composeRule.onNodeWithTag(HomeTags.tabTag(HomeTab.Favorites)).getUnclippedBoundsInRoot().top
            portraitTop shouldBeEqualTo portraitFavoritesTop

            RuntimeEnvironment.setQualifiers("+w891dp-h411dp-land")
            composeRule.waitForIdle()

            composeRule.onNodeWithText("Search count 1").assertIsDisplayed()
            val favorites = composeRule.onNodeWithTag(HomeTags.tabTag(HomeTab.Favorites)).getUnclippedBoundsInRoot()
            val search = composeRule.onNodeWithTag(HomeTags.tabTag(HomeTab.Search)).getUnclippedBoundsInRoot()
            favorites.left shouldBeEqualTo search.left
        }
    }
}
