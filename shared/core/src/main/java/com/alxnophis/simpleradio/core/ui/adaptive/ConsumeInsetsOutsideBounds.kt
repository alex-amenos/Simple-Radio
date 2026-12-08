package com.alxnophis.simpleradio.core.ui.adaptive

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.onConsumedWindowInsetsChanged
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

/** Distances, in pixels, between the edges of a layout and the edges of the window, in absolute (left/top/right/bottom) terms. */
internal data class WindowEdgeOffsets(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 0f,
    val bottom: Float = 0f,
)

internal fun windowEdgeOffsets(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    windowWidth: Int,
    windowHeight: Int,
): WindowEdgeOffsets =
    WindowEdgeOffsets(
        left = left.coerceAtLeast(0f),
        top = top.coerceAtLeast(0f),
        right = (windowWidth - right).coerceAtLeast(0f),
        bottom = (windowHeight - bottom).coerceAtLeast(0f),
    )

/** Remaining offsets once [consumed] (already consumed by ancestors) is taken away; consumption is additive, so it must not be repeated. */
internal operator fun WindowEdgeOffsets.minus(consumed: WindowEdgeOffsets): WindowEdgeOffsets =
    WindowEdgeOffsets(
        left = (left - consumed.left).coerceAtLeast(0f),
        top = (top - consumed.top).coerceAtLeast(0f),
        right = (right - consumed.right).coerceAtLeast(0f),
        bottom = (bottom - consumed.bottom).coerceAtLeast(0f),
    )

internal fun WindowEdgeOffsets.toPaddingValues(
    density: Density,
    layoutDirection: LayoutDirection,
): PaddingValues =
    with(density) {
        val isLtr = layoutDirection == LayoutDirection.Ltr
        PaddingValues(
            start = (if (isLtr) left else right).toDp(),
            top = top.toDp(),
            end = (if (isLtr) right else left).toDp(),
            bottom = bottom.toDp(),
        )
    }

/**
 * Consumes the window insets covered by UI outside this layout (e.g. a navigation bar or rail placed around it), so that children using
 * window insets do not pad for them a second time. The distance from each layout edge to the window edge is measured, minus whatever
 * ancestors (such as NavigationSuiteScaffold) already consumed, and applied with [consumeWindowInsets] so the total consumed per side equals
 * that distance; the first frame is laid out before the measurement is available.
 */
fun Modifier.consumeInsetsOutsideBounds(): Modifier =
    composed {
        var offsets by remember { mutableStateOf(WindowEdgeOffsets()) }
        var consumedByAncestors by remember { mutableStateOf<WindowInsets>(WindowInsets(0, 0, 0, 0)) }
        val windowInfo = LocalWindowInfo.current
        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current
        val consumed =
            WindowEdgeOffsets(
                left = consumedByAncestors.getLeft(density, layoutDirection).toFloat(),
                top = consumedByAncestors.getTop(density).toFloat(),
                right = consumedByAncestors.getRight(density, layoutDirection).toFloat(),
                bottom = consumedByAncestors.getBottom(density).toFloat(),
            )
        this
            .onConsumedWindowInsetsChanged { consumedByAncestors = it }
            .onGloballyPositioned { coordinates ->
                // Read the size at measure time so a window resize is never applied with a stale container size.
                val windowSize = windowInfo.containerSize
                val bounds = coordinates.boundsInWindow()
                offsets = windowEdgeOffsets(bounds.left, bounds.top, bounds.right, bounds.bottom, windowSize.width, windowSize.height)
            }.consumeWindowInsets((offsets - consumed).toPaddingValues(density, layoutDirection))
    }
