package com.alxnophis.simpleradio.home.ui.composable

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.alxnophis.simpleradio.core.ui.adaptive.LocalBottomOverlayPadding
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
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel7)
internal class HomeInsetsTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `GIVEN portrait with keyboard open WHEN content reads safeDrawing bottom inset THEN the navigation bar height is consumed`() {
        composeRule.setContent { InsetsHome() }
        dispatchInsets(imeBottomDp = IME_HEIGHT_DP)

        val seen = bounds(HomeTags.TAG_HOME_CONTENT).bottom.value - bounds(PROBE_TAG).bottom.value
        val distanceToWindowBottom = windowBottomDp() - bounds(HomeTags.TAG_HOME_CONTENT).bottom.value
        (distanceToWindowBottom > 0f) shouldBeEqualTo true
        approx(seen, IME_HEIGHT_DP - distanceToWindowBottom) shouldBeEqualTo true
    }

    @Test
    fun `GIVEN portrait with the keyboard open WHEN tab content is a Scaffold with safeDrawing insets THEN it ends exactly at the keyboard top`() {
        composeRule.setContent { InsetsHome(scaffoldContent = true) }
        dispatchInsets(imeBottomDp = IME_HEIGHT_DP)

        val contentBottom = bounds(SCAFFOLD_BOX_TAG).bottom.value
        approx(contentBottom, windowBottomDp() - IME_HEIGHT_DP) shouldBeEqualTo true
    }

    @Test
    fun `GIVEN a mini player WHEN the keyboard is open THEN tab content receives no bottom overlay padding`() {
        composeRule.setContent { InsetsHome(miniPlayerHeightDp = 80) }
        approx(probe(OVERLAY_KEY), 80f) shouldBeEqualTo true

        dispatchInsets(imeBottomDp = IME_HEIGHT_DP)

        probe(OVERLAY_KEY) shouldBeEqualTo 0f
    }

    @Test
    fun `GIVEN a mini player WHEN the keyboard is closed again THEN the bottom overlay padding is restored`() {
        composeRule.setContent { InsetsHome(miniPlayerHeightDp = 80) }
        dispatchInsets(imeBottomDp = IME_HEIGHT_DP)
        dispatchInsets(imeBottomDp = 0)

        approx(probe(OVERLAY_KEY), 80f) shouldBeEqualTo true
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN landscape rail WHEN a start inset exists THEN tab content only sees the part not covered by the rail`() {
        composeRule.setContent { InsetsHome() }
        dispatchInsets(navStartDp = START_INSET_DP)

        val contentLeft = bounds(HomeTags.TAG_HOME_CONTENT).left.value
        val seen = bounds(PROBE_TAG).left.value - contentLeft
        (contentLeft > 0f) shouldBeEqualTo true
        approx(seen, maxOf(0f, START_INSET_DP - contentLeft)) shouldBeEqualTo true
    }

    @Test
    fun `GIVEN 3-button navigation and keyboard WHEN content is a safeDrawing Scaffold THEN it ends exactly at the keyboard top`() {
        composeRule.setContent { InsetsHome(scaffoldContent = true) }
        dispatchInsets(imeBottomDp = IME_HEIGHT_DP, navBottomDp = THREE_BUTTON_NAV_DP)

        approx(bounds(SCAFFOLD_BOX_TAG).bottom.value, windowBottomDp() - IME_HEIGHT_DP) shouldBeEqualTo true
    }

    @Test
    fun `GIVEN gesture navigation and keyboard WHEN content is a safeDrawing Scaffold THEN it ends exactly at the keyboard top`() {
        composeRule.setContent { InsetsHome(scaffoldContent = true) }
        dispatchInsets(imeBottomDp = IME_HEIGHT_DP, navBottomDp = GESTURE_NAV_DP)

        approx(bounds(SCAFFOLD_BOX_TAG).bottom.value, windowBottomDp() - IME_HEIGHT_DP) shouldBeEqualTo true
    }

    @Test
    fun `GIVEN 3-button navigation and no keyboard WHEN content is a safeDrawing Scaffold THEN it adds no extra bottom padding`() {
        composeRule.setContent { InsetsHome(scaffoldContent = true) }
        dispatchInsets(navBottomDp = THREE_BUTTON_NAV_DP)

        approx(bounds(SCAFFOLD_BOX_TAG).bottom.value, bounds(HomeTags.TAG_HOME_CONTENT).bottom.value) shouldBeEqualTo true
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN landscape rail with a left cutout and a right navigation inset WHEN content is a Scaffold THEN only uncovered insets remain`() {
        composeRule.setContent { InsetsHome(scaffoldContent = true) }
        dispatchInsets(navEndDp = THREE_BUTTON_NAV_DP, cutoutLeftDp = CUTOUT_LEFT_DP)

        val content = bounds(HomeTags.TAG_HOME_CONTENT)
        val box = bounds(SCAFFOLD_BOX_TAG)
        approx(box.left.value - content.left.value, maxOf(0f, CUTOUT_LEFT_DP - content.left.value)) shouldBeEqualTo true
        approx(content.right.value - box.right.value, THREE_BUTTON_NAV_DP.toFloat()) shouldBeEqualTo true
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN landscape phone rail and a bottom navigation inset WHEN displayed THEN the mini player ends above the system bar`() {
        composeRule.setContent { InsetsHome(miniPlayerHeightDp = 80) }
        dispatchInsets(navBottomDp = GESTURE_NAV_DP)

        approx(bounds(HomeTags.TAG_HOME_MINI_PLAYER).bottom.value, windowBottomDp() - GESTURE_NAV_DP) shouldBeEqualTo true
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land")
    fun `GIVEN tablet rail and a 3-button navigation inset WHEN displayed THEN the mini player ends above the system bar`() {
        composeRule.setContent { InsetsHome(miniPlayerHeightDp = 80) }
        dispatchInsets(navBottomDp = THREE_BUTTON_NAV_DP)

        approx(bounds(HomeTags.TAG_HOME_MINI_PLAYER).bottom.value, windowBottomDp() - THREE_BUTTON_NAV_DP) shouldBeEqualTo true
    }

    @Test
    fun `GIVEN portrait bar and a bottom navigation inset WHEN displayed THEN the mini player stays flush with the content bottom`() {
        composeRule.setContent { InsetsHome(miniPlayerHeightDp = 80) }
        dispatchInsets(navBottomDp = THREE_BUTTON_NAV_DP)

        approx(bounds(HomeTags.TAG_HOME_MINI_PLAYER).bottom.value, bounds(HomeTags.TAG_HOME_CONTENT).bottom.value) shouldBeEqualTo true
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN rail and a bottom navigation inset WHEN displayed THEN the bottom overlay padding is only the player height`() {
        composeRule.setContent { InsetsHome(miniPlayerHeightDp = 80) }
        dispatchInsets(navBottomDp = THREE_BUTTON_NAV_DP)

        approx(probe(OVERLAY_KEY), 80f) shouldBeEqualTo true
    }

    @Test
    fun `GIVEN portrait bar and the keyboard open WHEN displayed THEN the mini player stays at the content bottom behind the keyboard`() {
        composeRule.setContent { InsetsHome(miniPlayerHeightDp = 80) }
        dispatchInsets(imeBottomDp = IME_HEIGHT_DP, navBottomDp = THREE_BUTTON_NAV_DP)

        approx(bounds(HomeTags.TAG_HOME_MINI_PLAYER).bottom.value, bounds(HomeTags.TAG_HOME_CONTENT).bottom.value) shouldBeEqualTo true
    }

    private fun dispatchInsets(
        imeBottomDp: Int = 0,
        navBottomDp: Int = 0,
        navStartDp: Int = 0,
        navEndDp: Int = 0,
        cutoutLeftDp: Int = 0,
    ) {
        val density = composeRule.activity.resources.displayMetrics.density

        fun px(dp: Int) = (dp * density).toInt()
        val insets =
            WindowInsetsCompat
                .Builder()
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, px(imeBottomDp)))
                .setVisible(WindowInsetsCompat.Type.ime(), imeBottomDp > 0)
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(px(navStartDp), 0, px(navEndDp), px(navBottomDp)))
                .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(px(cutoutLeftDp), 0, 0, 0))
                .build()
        composeRule.runOnUiThread {
            ViewCompat.dispatchApplyWindowInsets(composeRule.activity.window.decorView, insets)
        }
        composeRule.waitForIdle()
        composeRule.waitForIdle()
    }

    private fun probe(key: SemanticsPropertyKey<Float>): Float = composeRule.onNodeWithTag(PROBE_TAG).fetchSemanticsNode().config[key]

    private fun bounds(tag: String) = composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()

    private fun windowBottomDp(): Float =
        composeRule
            .onRoot()
            .getUnclippedBoundsInRoot()
            .bottom.value

    private fun approx(
        actual: Float,
        expected: Float,
    ) = abs(actual - expected) <= 1f

    private companion object {
        const val IME_HEIGHT_DP = 400
        const val START_INSET_DP = 200
        const val THREE_BUTTON_NAV_DP = 48
        const val GESTURE_NAV_DP = 24
        const val CUTOUT_LEFT_DP = 100
        const val SCAFFOLD_BOX_TAG = "scaffold_box"
    }
}

@Composable
private fun InsetsHome(
    miniPlayerHeightDp: Int = 0,
    scaffoldContent: Boolean = false,
) {
    val tabContent: @Composable () -> Unit = {
        val overlay = LocalBottomOverlayPadding.current.value
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .testTag(PROBE_TAG)
                        .semantics { this[OVERLAY_KEY] = overlay },
            )
        }
        if (scaffoldContent) {
            Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { padding ->
                Box(
                    modifier =
                        Modifier
                            .padding(padding)
                            .fillMaxSize()
                            .testTag("scaffold_box"),
                )
            }
        }
    }
    AppTheme {
        HomeScreen(
            uiState = HomeUiState(selectedTab = HomeTab.Search),
            handleEvent = { _: HomeEvent -> },
            favoritesContent = { tabContent() },
            searchContent = { tabContent() },
            settingsContent = { tabContent() },
            miniPlayerContent = {
                if (miniPlayerHeightDp > 0) {
                    Box(
                        modifier =
                            Modifier
                                .height(miniPlayerHeightDp.dp)
                                .fillMaxWidth(),
                    )
                }
            },
            onBack = {},
        )
    }
}

private const val PROBE_TAG = "insets_probe"
private val OVERLAY_KEY = SemanticsPropertyKey<Float>("OverlayDp")
