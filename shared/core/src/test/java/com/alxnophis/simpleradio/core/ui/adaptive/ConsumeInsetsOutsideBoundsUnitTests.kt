package com.alxnophis.simpleradio.core.ui.adaptive

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.Test

internal class ConsumeInsetsOutsideBoundsUnitTests {
    private val density = Density(density = 2f)

    @Test
    fun `GIVEN bounds inside the window WHEN offsets are computed THEN each side is the distance to the window edge`() {
        val offsets = windowEdgeOffsets(left = 100f, top = 0f, right = 1000f, bottom = 2100f, windowWidth = 1080, windowHeight = 2400)

        offsets shouldBeEqualTo WindowEdgeOffsets(left = 100f, top = 0f, right = 80f, bottom = 300f)
    }

    @Test
    fun `GIVEN bounds larger than the window WHEN offsets are computed THEN offsets never go negative`() {
        val offsets = windowEdgeOffsets(left = -5f, top = -5f, right = 1100f, bottom = 2500f, windowWidth = 1080, windowHeight = 2400)

        offsets shouldBeEqualTo WindowEdgeOffsets()
    }

    @Test
    fun `GIVEN a left offset WHEN converted in LTR THEN it becomes the start padding in dp`() {
        val padding = WindowEdgeOffsets(left = 200f, bottom = 100f).toPaddingValues(density, LayoutDirection.Ltr)

        padding.calculateLeftPadding(LayoutDirection.Ltr) shouldBeEqualTo 100.dp
        padding.calculateRightPadding(LayoutDirection.Ltr) shouldBeEqualTo 0.dp
        padding.calculateBottomPadding() shouldBeEqualTo 50.dp
    }

    @Test
    fun `GIVEN a left offset WHEN converted in RTL THEN it stays on the physical left side`() {
        val padding = WindowEdgeOffsets(left = 200f).toPaddingValues(density, LayoutDirection.Rtl)

        padding.calculateLeftPadding(LayoutDirection.Rtl) shouldBeEqualTo 100.dp
        padding.calculateRightPadding(LayoutDirection.Rtl) shouldBeEqualTo 0.dp
    }

    @Test
    fun `GIVEN offsets partly consumed by ancestors WHEN subtracted THEN only the remainder is left per side`() {
        val remaining = WindowEdgeOffsets(left = 100f, bottom = 336f) - WindowEdgeOffsets(bottom = 126f, right = 40f)

        remaining shouldBeEqualTo WindowEdgeOffsets(left = 100f, bottom = 210f)
    }
}
