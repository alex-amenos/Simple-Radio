package com.alxnophis.simpleradio.core.ui.adaptive

import androidx.compose.ui.unit.dp
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

internal class SideLayoutUnitTests {
    @ParameterizedTest(name = "{0}x{1} -> {2}")
    @CsvSource(
        "411, 891, false",
        "360, 640, false",
        "599, 900, false",
        "891, 411, true",
        "640, 320, true",
        "600, 600, true",
        "800, 1280, true",
        "1280, 800, true",
    )
    fun `GIVEN window size WHEN shouldUseSideLayout THEN expected`(
        width: Int,
        height: Int,
        expected: Boolean,
    ) {
        shouldUseSideLayout(width.dp, height.dp) shouldBeEqualTo expected
    }
}
