package com.alxnophis.simpleradio.core.ui.adaptive

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalWindowInfo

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

internal fun WindowEdgeOffsets.toWindowInsets(): WindowInsets =
    WindowInsets(
        left = left.toInt(),
        top = top.toInt(),
        right = right.toInt(),
        bottom = bottom.toInt(),
    )

/**
 * A [Box] that consumes the window insets covered by UI outside it (e.g. a navigation bar or rail placed around it), so that children
 * using window insets do not pad for them a second time. The distance from each edge of the box to the window edge is measured, and the
 * insets consumed for children become the union of that distance and whatever ancestors (such as NavigationSuiteScaffold) already
 * consumed, so the total consumed per side equals the distance to the window edge and is never counted twice. The first frame is laid
 * out before the measurement is available.
 *
 * This is a container and not a `Modifier` because consuming insets from a custom `Modifier.Node` needs Compose internal API, and
 * `Modifier.composed` is discouraged.
 */
@Composable
fun ConsumeInsetsOutsideBounds(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    var offsets by remember { mutableStateOf(WindowEdgeOffsets()) }
    val windowInfo = LocalWindowInfo.current
    Box(
        modifier =
            modifier
                .onGloballyPositioned { coordinates ->
                    // Read the size at measure time so a window resize is never applied with a stale container size.
                    val windowSize = windowInfo.containerSize
                    val bounds = coordinates.boundsInWindow()
                    offsets = windowEdgeOffsets(bounds.left, bounds.top, bounds.right, bounds.bottom, windowSize.width, windowSize.height)
                }.consumeWindowInsets(offsets.toWindowInsets()),
        content = content,
    )
}
