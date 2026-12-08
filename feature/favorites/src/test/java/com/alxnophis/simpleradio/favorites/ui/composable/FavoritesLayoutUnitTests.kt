package com.alxnophis.simpleradio.favorites.ui.composable

import androidx.compose.ui.unit.dp
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.Test

internal class FavoritesLayoutUnitTests {
    @Test
    fun `GIVEN grid area size WHEN favoriteCardAspectRatio THEN ratio`() {
        favoriteCardAspectRatio(740.dp, 347.dp) shouldBeEqualTo 1.6f
        favoriteCardAspectRatio(640.dp, 250.dp) shouldBeEqualTo 1.6f
        favoriteCardAspectRatio(1200.dp, 740.dp) shouldBeEqualTo 1f
        favoriteCardAspectRatio(411.dp, 500.dp) shouldBeEqualTo 1f
        favoriteCardAspectRatio(360.dp, 470.dp) shouldBeEqualTo 1f
        favoriteCardAspectRatio(800.dp, 1100.dp) shouldBeEqualTo 1f
    }
}
