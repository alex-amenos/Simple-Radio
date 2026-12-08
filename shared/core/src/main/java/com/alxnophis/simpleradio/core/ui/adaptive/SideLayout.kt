package com.alxnophis.simpleradio.core.ui.adaptive

import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val SIDE_LAYOUT_MIN_WIDTH: Dp = 600.dp

fun shouldUseSideLayout(
    width: Dp,
    height: Dp,
): Boolean = width > height || width >= SIDE_LAYOUT_MIN_WIDTH

@Composable
fun rememberShouldUseSideLayout(): Boolean {
    val windowInfo = LocalWindowInfo.current
    val density = LocalDensity.current
    // containerSize is read inside derivedStateOf, so callers only recompose when the Boolean flips,
    // not on every size change (e.g. freeform window resizing on a Chromebook).
    val useSideLayout by remember(windowInfo, density) {
        derivedStateOf {
            val size = windowInfo.containerSize
            shouldUseSideLayout(
                width = with(density) { size.width.toDp() },
                height = with(density) { size.height.toDp() },
            )
        }
    }
    return useSideLayout
}
