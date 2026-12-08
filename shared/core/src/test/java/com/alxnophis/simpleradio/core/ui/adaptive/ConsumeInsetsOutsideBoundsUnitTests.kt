package com.alxnophis.simpleradio.core.ui.adaptive

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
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
    fun `GIVEN offsets WHEN converted to window insets THEN each physical side keeps its pixel value`() {
        val insets = WindowEdgeOffsets(left = 200f, top = 10f, right = 30f, bottom = 100f).toWindowInsets()

        insets.getLeft(density, LayoutDirection.Rtl) shouldBeEqualTo 200
        insets.getTop(density) shouldBeEqualTo 10
        insets.getRight(density, LayoutDirection.Rtl) shouldBeEqualTo 30
        insets.getBottom(density) shouldBeEqualTo 100
    }
}
