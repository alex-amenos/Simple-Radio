package com.alxnophis.simpleradio.home.ui.composable

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.alxnophis.simpleradio.core.ui.adaptive.LocalBottomOverlayPadding
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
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
            AppTheme {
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
        val content = bounds(HomeTags.TAG_HOME_CONTENT)
        (miniPlayer.top < content.bottom) shouldBeEqualTo true
        (abs(miniPlayer.bottom.value - favorites.top.value) <= 1f) shouldBeEqualTo true
        (abs(miniPlayer.bottom.value - content.bottom.value) <= 1f) shouldBeEqualTo true
        val root = composeRule.onRoot().getUnclippedBoundsInRoot()
        (abs(search.bottom.value - root.bottom.value) <= 1f) shouldBeEqualTo true
    }

    @Test
    fun `GIVEN a mini player of 80dp WHEN HomeScreen is displayed THEN tab content receives 80dp bottom overlay padding`() {
        composeRule.setContent { TestHome(miniPlayerContent = { Box(modifier = Modifier.height(80.dp).fillMaxWidth()) }, probe = true) }

        val padding = composeRule.onNodeWithTag(PROBE_TAG).fetchSemanticsNode().config[ProbeKey]
        (abs(padding - 80f) <= 1f) shouldBeEqualTo true
    }

    @Test
    fun `GIVEN no mini player WHEN HomeScreen is displayed THEN tab content receives no bottom overlay padding`() {
        composeRule.setContent { TestHome(miniPlayerContent = {}, probe = true) }

        composeRule.onNodeWithTag(PROBE_TAG).fetchSemanticsNode().config[ProbeKey] shouldBeEqualTo 0f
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

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN landscape phone WHEN HomeScreen is displayed THEN rail items are separated by the rail spacing`() {
        composeRule.setContent { TestHome() }

        assertRailSpacing()
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land")
    fun `GIVEN tablet landscape WHEN HomeScreen is displayed THEN rail items are separated by the rail spacing`() {
        composeRule.setContent { TestHome() }

        assertRailSpacing()
    }

    @Test
    @Config(qualifiers = "w640dp-h320dp-land")
    fun `GIVEN 640x320 landscape with mini player WHEN displayed THEN all three tabs stay within the root bounds`() {
        composeRule.setContent { TestHome() }

        val root = composeRule.onRoot().getUnclippedBoundsInRoot()
        HomeTab.entries.forEach {
            val tab = bounds(HomeTags.tabTag(it))
            (tab.top >= root.top) shouldBeEqualTo true
            (tab.bottom <= root.bottom) shouldBeEqualTo true
        }
        val miniPlayer = bounds(HomeTags.TAG_HOME_MINI_PLAYER)
        (miniPlayer.bottom <= root.bottom) shouldBeEqualTo true
    }

    private fun assertRailSpacing() {
        val tabs = HomeTab.entries.map { bounds(HomeTags.tabTag(it)) }
        tabs.zipWithNext().forEach { (previous, next) ->
            ((next.top - previous.bottom) >= RAIL_ITEM_SPACING - 1.dp) shouldBeEqualTo true
        }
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
        (miniPlayer.top.value < content.bottom.value) shouldBeEqualTo true
        (abs(miniPlayer.bottom.value - root.bottom.value) <= 1f) shouldBeEqualTo true
    }

    private fun bounds(tag: String): DpRect = composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()

    private companion object {
        val RAIL_ITEM_SPACING = 16.dp
    }
}

@Composable
private fun TestHome(
    selectedTab: HomeTab = HomeTab.Favorites,
    handleEvent: (HomeEvent) -> Unit = {},
    onBack: () -> Unit = {},
    miniPlayerContent: @Composable () -> Unit = { Text(text = "Mini Player") },
    probe: Boolean = false,
) {
    val tabContent: @Composable (String) -> Unit = { label ->
        if (probe) {
            val padding = LocalBottomOverlayPadding.current.value
            Box(modifier = Modifier.testTag(PROBE_TAG).semantics { this[ProbeKey] = padding })
        } else {
            Text(text = label)
        }
    }
    AppTheme {
        HomeScreen(
            uiState = HomeUiState(selectedTab = selectedTab),
            handleEvent = handleEvent,
            favoritesContent = { tabContent("Favorites") },
            searchContent = { tabContent("Search") },
            settingsContent = { tabContent("Settings") },
            miniPlayerContent = miniPlayerContent,
            onBack = onBack,
        )
    }
}

private const val PROBE_TAG = "bottom_overlay_probe"
private val ProbeKey = SemanticsPropertyKey<Float>("BottomOverlayPaddingDp")
