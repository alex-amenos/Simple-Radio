package com.alxnophis.simpleradio.home.ui.composable

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import com.alxnophis.simpleradio.home.ui.contract.HomeEvent
import com.alxnophis.simpleradio.home.ui.contract.HomeTab
import com.alxnophis.simpleradio.home.ui.contract.HomeUiState
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeLessThan
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
internal class HomeScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `GIVEN miniPlayerContent WHEN HomeScreen is displayed THEN miniPlayerContent is rendered`() {
        val testTag = "test_mini_player"
        composeRule.setContent {
            HomeScreen(
                uiState = HomeUiState(),
                handleEvent = {},
                favoritesContent = { Text(text = "Favorites") },
                searchContent = { Text(text = "Search") },
                settingsContent = { Text(text = "Settings") },
                miniPlayerContent = { Text(text = "Mini Player", modifier = Modifier.testTag(testTag)) },
                onBack = {},
            )
        }

        composeRule.onNodeWithTag(testTag).assertIsDisplayed()
        composeRule.onNodeWithTag(HomeTags.tabTag(HomeTab.Favorites)).assertIsDisplayed()
    }

    @Test
    fun `GIVEN portrait phone WHEN HomeScreen is displayed THEN tabs are laid out horizontally at the bottom and mini player is above them`() {
        composeRule.setContent { TestHome() }

        val favorites = bounds(HomeTags.tabTag(HomeTab.Favorites))
        val search = bounds(HomeTags.tabTag(HomeTab.Search))
        val miniPlayer = bounds(HomeTags.TAG_HOME_MINI_PLAYER)
        favorites.top shouldBeEqualTo search.top
        (favorites.left == search.left) shouldBeEqualTo false
        (favorites.top >= miniPlayer.bottom) shouldBeEqualTo true
        val root = composeRule.onRoot().getUnclippedBoundsInRoot()
        (abs(search.bottom.value - root.bottom.value) <= 1f) shouldBeEqualTo true
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN landscape phone WHEN HomeScreen is displayed THEN tabs form a vertical rail on the left`() {
        composeRule.setContent { TestHome() }

        assertVerticalRail()
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land")
    fun `GIVEN tablet landscape WHEN HomeScreen is displayed THEN tabs form a vertical rail on the left`() {
        composeRule.setContent { TestHome() }

        assertVerticalRail()
    }

    @Test
    @Config(qualifiers = "w800dp-h1280dp-port")
    fun `GIVEN tablet portrait WHEN HomeScreen is displayed THEN tabs form a vertical rail on the left`() {
        composeRule.setContent { TestHome() }

        assertVerticalRail()
    }

    @Test
    @Config(qualifiers = "w640dp-h320dp-land")
    fun `GIVEN 640x320 landscape with mini player WHEN displayed THEN all three tabs and the mini player are displayed`() {
        composeRule.setContent { TestHome() }

        HomeTab.entries.forEach { composeRule.onNodeWithTag(HomeTags.tabTag(it)).assertIsDisplayed() }
        composeRule.onNodeWithTag(HomeTags.TAG_HOME_MINI_PLAYER).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN font scale 2 in landscape WHEN displayed THEN all three tabs are displayed`() {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                TestHome()
            }
        }

        HomeTab.entries.forEach { composeRule.onNodeWithTag(HomeTags.tabTag(it)).assertIsDisplayed() }
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN landscape phone WHEN tab Search is selected and back is pressed THEN SelectTab Favorites is emitted instead of onBack`() {
        val events = mutableListOf<HomeEvent>()
        var backCalls = 0
        composeRule.setContent {
            TestHome(
                selectedTab = HomeTab.Search,
                handleEvent = { events += it },
                onBack = { backCalls++ },
            )
        }

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        events shouldBeEqualTo listOf(HomeEvent.SelectTab(HomeTab.Favorites))
        backCalls shouldBeEqualTo 0
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN landscape phone WHEN selected tab is Favorites and back is pressed THEN onBack is called`() {
        val events = mutableListOf<HomeEvent>()
        var backCalls = 0
        composeRule.setContent {
            TestHome(
                selectedTab = HomeTab.Favorites,
                handleEvent = { events += it },
                onBack = { backCalls++ },
            )
        }

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        backCalls shouldBeEqualTo 1
        events shouldBeEqualTo emptyList()
    }

    private fun assertVerticalRail() {
        val favorites = bounds(HomeTags.tabTag(HomeTab.Favorites))
        val search = bounds(HomeTags.tabTag(HomeTab.Search))
        val content = bounds(HomeTags.TAG_HOME_CONTENT)
        val root = composeRule.onRoot().getUnclippedBoundsInRoot()
        favorites.left shouldBeEqualTo search.left
        (favorites.top == search.top) shouldBeEqualTo false
        favorites.left shouldBeLessThan (root.right - root.left) / 2
        (favorites.right <= content.left) shouldBeEqualTo true

        val miniPlayer = bounds(HomeTags.TAG_HOME_MINI_PLAYER)
        val railRight = HomeTab.entries.maxOf { bounds(HomeTags.tabTag(it)).right.value }
        (miniPlayer.left.value >= railRight) shouldBeEqualTo true
        (miniPlayer.top.value >= content.bottom.value) shouldBeEqualTo true
        (abs(miniPlayer.bottom.value - root.bottom.value) <= 1f) shouldBeEqualTo true
    }

    private fun bounds(tag: String): DpRect = composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
}

@Composable
private fun TestHome(
    selectedTab: HomeTab = HomeTab.Favorites,
    handleEvent: (HomeEvent) -> Unit = {},
    onBack: () -> Unit = {},
) {
    HomeScreen(
        uiState = HomeUiState(selectedTab = selectedTab),
        handleEvent = handleEvent,
        favoritesContent = { Text(text = "Favorites") },
        searchContent = { Text(text = "Search") },
        settingsContent = { Text(text = "Settings") },
        miniPlayerContent = { Text(text = "Mini Player") },
        onBack = onBack,
    )
}
