package com.alxnophis.simpleradio.favorites.ui.composable

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val SHORT_LANDSCAPE_MAX_HEIGHT = 480.dp
private const val SHORT_LANDSCAPE_CARD_ASPECT_RATIO = 1.6f
private const val DEFAULT_CARD_ASPECT_RATIO = 1f

/** Wide, short cards in short landscape so more rows fit on screen; square cards otherwise. */
internal fun favoriteCardAspectRatio(
    width: Dp,
    height: Dp,
): Float =
    if (width > height && height < SHORT_LANDSCAPE_MAX_HEIGHT) {
        SHORT_LANDSCAPE_CARD_ASPECT_RATIO
    } else {
        DEFAULT_CARD_ASPECT_RATIO
    }
