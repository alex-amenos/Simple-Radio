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
 * stay light-on-dark there. The navigation bar icons follow the in-app theme only: below API 31 the night mode is applied with
 * AppCompatDelegate, which does not reach a ComponentActivity, so `enableEdgeToEdge()` would otherwise style them from the system theme
 * and a forced Light or Dark theme could leave three-button navigation icons unreadable. Nothing else in the app writes this state.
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
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !isDarkTheme && isOnline
            isAppearanceLightNavigationBars = !isDarkTheme
        }
    }
}
