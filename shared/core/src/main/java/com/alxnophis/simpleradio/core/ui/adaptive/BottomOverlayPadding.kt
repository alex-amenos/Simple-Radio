package com.alxnophis.simpleradio.core.ui.adaptive

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp

/**
 * Height of UI floating over the bottom of the screen content (e.g. the mini player); scrollable content should add it to its bottom
 * content padding.
 */
val LocalBottomOverlayPadding = compositionLocalOf { 0.dp }
