package com.alxnophis.simpleradio.home.ui.composable

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.alxnophis.simpleradio.core.ui.adaptive.consumeInsetsOutsideBounds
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
internal class ConsumeInsetsOutsideBoundsTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `GIVEN a box offset 100dp from the left edge WHEN a 150dp left inset exists THEN content inside sees 50dp on the left`() {
        composeRule.setContent {
            Row(modifier = Modifier.fillMaxSize()) {
                Spacer(modifier = Modifier.width(100.dp))
                ConsumingBox(modifier = Modifier.weight(1f))
            }
        }
        dispatchInsets(left = 150)

        approx(bounds(PROBE).left.value - bounds(BOX).left.value, 50f) shouldBeEqualTo true
        approx(bounds(BOX).right.value - bounds(PROBE).right.value, 0f) shouldBeEqualTo true
    }

    @Test
    fun `GIVEN RTL and a box offset 100dp from the right edge WHEN a 150dp right inset exists THEN content inside sees 50dp on the right`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Spacer(modifier = Modifier.width(100.dp))
                    ConsumingBox(modifier = Modifier.weight(1f))
                }
            }
        }
        dispatchInsets(right = 150)

        approx(bounds(BOX).right.value - bounds(PROBE).right.value, 50f) shouldBeEqualTo true
        approx(bounds(PROBE).left.value - bounds(BOX).left.value, 0f) shouldBeEqualTo true
    }

    @Test
    fun `GIVEN a box with an 80dp bar below WHEN a 200dp bottom inset exists THEN content inside sees 120dp at the bottom`() {
        composeRule.setContent {
            Column(modifier = Modifier.fillMaxSize()) {
                ConsumingBox(modifier = Modifier.weight(1f))
                Spacer(
                    modifier =
                        Modifier
                            .height(80.dp)
                            .fillMaxWidth(),
                )
            }
        }
        dispatchInsets(bottom = 200)

        approx(bounds(BOX).bottom.value - bounds(PROBE).bottom.value, 120f) shouldBeEqualTo true
    }

    private fun dispatchInsets(
        left: Int = 0,
        right: Int = 0,
        bottom: Int = 0,
    ) {
        val density = composeRule.activity.resources.displayMetrics.density

        fun px(dp: Int) = (dp * density).toInt()
        val insets =
            WindowInsetsCompat
                .Builder()
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(px(left), 0, px(right), px(bottom)))
                .build()
        composeRule.runOnUiThread {
            ViewCompat.dispatchApplyWindowInsets(composeRule.activity.window.decorView, insets)
        }
        composeRule.waitForIdle()
        composeRule.waitForIdle()
    }

    private fun bounds(tag: String) = composeRule.onNodeWithTag(tag).getUnclippedBoundsInRoot()

    private fun approx(
        actual: Float,
        expected: Float,
    ) = abs(actual - expected) <= 1f

    private companion object {
        const val BOX = "consuming_box"
        const val PROBE = "consuming_probe"
    }
}

@Composable
private fun ConsumingBox(modifier: Modifier) {
    Box(
        modifier =
            modifier
                .consumeInsetsOutsideBounds()
                .testTag("consuming_box"),
    ) {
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
                        .testTag("consuming_probe"),
            )
        }
    }
}
