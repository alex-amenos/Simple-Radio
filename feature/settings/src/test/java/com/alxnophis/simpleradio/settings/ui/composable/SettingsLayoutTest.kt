package com.alxnophis.simpleradio.settings.ui.composable

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.alxnophis.simpleradio.core.ui.adaptive.LocalBottomOverlayPadding
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.alxnophis.simpleradio.settings.ui.contract.SettingsUiState
import com.alxnophis.simpleradio.settings.ui.contract.Theme
import org.amshove.kluent.shouldBeEqualTo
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
internal class SettingsLayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(qualifiers = "w1280dp-h800dp-land")
    fun `GIVEN tablet WHEN SettingsScreen is displayed THEN content width is at most 600dp and is centered`() {
        show()

        val root = rootBounds()
        val content = contentBounds()
        (abs((content.right - content.left).value - SETTINGS_MAX_CONTENT_WIDTH.value) <= CENTER_TOLERANCE_DP) shouldBeEqualTo true
        val leftMargin = content.left - root.left
        val rightMargin = root.right - content.right
        (abs(leftMargin.value - rightMargin.value) <= CENTER_TOLERANCE_DP) shouldBeEqualTo true
        (leftMargin > 0.dp) shouldBeEqualTo true
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp")
    fun `GIVEN phone portrait WHEN SettingsScreen is displayed THEN content fills the width`() {
        show()

        val root = rootBounds()
        val content = contentBounds()
        (content.right - content.left).value shouldBeEqualTo (root.right - root.left).value
        content.left.value shouldBeEqualTo root.left.value
        (content.right - content.left).value shouldBeLessOrEqualTo SETTINGS_MAX_CONTENT_WIDTH.value
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN a bottom overlay WHEN scrolled to the end THEN the app version item is fully above the overlay`() {
        show(bottomOverlay = 80.dp)

        composeRule.onNodeWithText("1.0.0").performScrollTo()
        composeRule.onNodeWithTag(SettingsTags.TAG_CONTENT).performTouchInput { swipeUp() }

        val root = rootBounds()
        composeRule
            .onNodeWithText("1.0.0")
            .getUnclippedBoundsInRoot()
            .bottom.value shouldBeLessOrEqualTo root.bottom.value - 80f + 1f
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `GIVEN no bottom overlay WHEN scrolled to the end THEN the app version item stays within the root bounds`() {
        show()

        composeRule.onNodeWithText("1.0.0").performScrollTo()
        composeRule.onNodeWithTag(SettingsTags.TAG_CONTENT).performTouchInput { swipeUp() }

        val root = rootBounds()
        composeRule
            .onNodeWithText("1.0.0")
            .getUnclippedBoundsInRoot()
            .bottom.value shouldBeLessOrEqualTo root.bottom.value
    }

    private fun show(bottomOverlay: Dp = 0.dp) {
        composeRule.setContent {
            CompositionLocalProvider(LocalBottomOverlayPadding provides bottomOverlay) {
                AppTheme {
                    SettingsScreen(
                        state = SettingsUiState(themeOption = Theme.SYSTEM),
                        appVersion = "1.0.0",
                    )
                }
            }
        }
    }

    private fun rootBounds(): DpRect = composeRule.onRoot().getUnclippedBoundsInRoot()

    private fun contentBounds(): DpRect = composeRule.onNodeWithTag(SettingsTags.TAG_CONTENT).getUnclippedBoundsInRoot()

    private companion object {
        const val CENTER_TOLERANCE_DP = 1f
    }
}
