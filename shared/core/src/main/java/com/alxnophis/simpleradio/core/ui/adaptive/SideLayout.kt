package com.alxnophis.simpleradio.core.ui.adaptive

import androidx.compose.runtime.Composable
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
    val containerSize = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val width = with(density) { containerSize.width.toDp() }
    val height = with(density) { containerSize.height.toDp() }
    return shouldUseSideLayout(width, height)
}
