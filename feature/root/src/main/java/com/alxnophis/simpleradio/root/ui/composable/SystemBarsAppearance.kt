package com.alxnophis.simpleradio.root.ui.composable

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * Single owner of the system bar icon appearance.
 *
 * The status bar icons are light only on a light theme while online: the offline banner is dark green in both themes, so its icons must
 * stay light-on-dark there. Nothing else in the app writes this state.
 */
@Composable
internal fun SystemBarsAppearance(
    isDarkTheme: Boolean,
    isOnline: Boolean,
) {
    val view = LocalView.current
    if (view.isInEditMode) return
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDarkTheme && isOnline
    }
}
