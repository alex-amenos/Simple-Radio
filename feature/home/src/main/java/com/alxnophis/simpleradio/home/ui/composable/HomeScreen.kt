package com.alxnophis.simpleradio.home.ui.composable

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alxnophis.simpleradio.core.ui.adaptive.LocalBottomOverlayPadding
import com.alxnophis.simpleradio.core.ui.adaptive.consumeInsetsOutsideBounds
import com.alxnophis.simpleradio.core.ui.adaptive.rememberShouldUseSideLayout
import com.alxnophis.simpleradio.core.ui.preview.FormFactorPreviews
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.alxnophis.simpleradio.home.R
import com.alxnophis.simpleradio.home.ui.contract.HomeEvent
import com.alxnophis.simpleradio.home.ui.contract.HomeTab
import com.alxnophis.simpleradio.home.ui.contract.HomeUiState

// The classic NavigationRail ignores NavigationSuiteScaffold's item arrangement spacing, so rail items get extra padding instead.
private val RAIL_ITEM_VERTICAL_PADDING = 8.dp

@Composable
internal fun HomeScreen(
    uiState: HomeUiState,
    handleEvent: (HomeEvent) -> Unit,
    favoritesContent: @Composable () -> Unit,
    searchContent: @Composable () -> Unit,
    settingsContent: @Composable () -> Unit,
    onBack: () -> Unit,
    miniPlayerContent: @Composable () -> Unit = {},
) {
    val goToFirstTab = { handleEvent(HomeEvent.SelectTab(HomeTab.Favorites)) }
    BackHandler {
        if (uiState.selectedTab == HomeTab.Favorites) {
            onBack()
        } else {
            goToFirstTab()
        }
    }
    val useSideLayout = rememberShouldUseSideLayout()
    AppTheme {
        val itemColors =
            NavigationSuiteDefaults.itemColors(
                navigationBarItemColors = navigationBarItemColors(),
                navigationRailItemColors = navigationRailItemColors(),
            )
        val labels = HomeTab.entries.associateWith { stringResource(it.labelRes()) }
        NavigationSuiteScaffold(
            modifier = Modifier.fillMaxSize(),
            layoutType =
                if (useSideLayout) {
                    NavigationSuiteType.NavigationRail
                } else {
                    NavigationSuiteType.NavigationBar
                },
            navigationSuiteItems = {
                HomeTab.entries.forEach { tab ->
                    item(
                        selected = uiState.selectedTab == tab,
                        onClick = { handleEvent(HomeEvent.SelectTab(tab)) },
                        icon = { Icon(imageVector = tab.icon(), contentDescription = null) },
                        label = { Text(text = labels.getValue(tab)) },
                        colors = itemColors,
                        modifier =
                            Modifier
                                .then(
                                    if (useSideLayout) {
                                        Modifier.padding(vertical = RAIL_ITEM_VERTICAL_PADDING)
                                    } else {
                                        Modifier
                                    },
                                ).testTag(HomeTags.tabTag(tab)),
                    )
                }
            },
        ) {
            val density = LocalDensity.current
            // The mini player sits behind the keyboard, so content must not reserve space for it while the keyboard is open.
            val ime = WindowInsets.ime
            val imeVisible by remember(density, ime) {
                derivedStateOf { ime.getBottom(density) > 0 }
            }
            var overlayHeight by remember { mutableStateOf(0.dp) }
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .consumeInsetsOutsideBounds()
                        .testTag(HomeTags.TAG_HOME_CONTENT),
            ) {
                val tabStateHolder = rememberSaveableStateHolder()
                CompositionLocalProvider(LocalBottomOverlayPadding provides if (imeVisible) 0.dp else overlayHeight) {
                    tabStateHolder.SaveableStateProvider(key = uiState.selectedTab.name) {
                        when (uiState.selectedTab) {
                            HomeTab.Favorites -> favoritesContent()
                            HomeTab.Search -> searchContent()
                            HomeTab.Settings -> settingsContent()
                        }
                    }
                }
                // Clears the system bar when the content slot reaches the window bottom (rail mode); a no-op above the bottom bar, where the
                // inset is already consumed. It wraps the measured box so LocalBottomOverlayPadding stays the player's own height, because the
                // tab Scaffolds already pad the system inset themselves.
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .onSizeChanged { size -> overlayHeight = with(density) { size.height.toDp() } }
                                .testTag(HomeTags.TAG_HOME_MINI_PLAYER),
                    ) {
                        miniPlayerContent()
                    }
                }
            }
        }
    }
}

@Composable
private fun navigationBarItemColors() =
    NavigationBarItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        unselectedIconColor = MaterialTheme.colorScheme.primaryContainer,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        unselectedTextColor = MaterialTheme.colorScheme.primaryContainer,
        indicatorColor = Color.Transparent,
    )

@Composable
private fun navigationRailItemColors() =
    NavigationRailItemDefaults.colors(
        selectedIconColor = MaterialTheme.colorScheme.primary,
        unselectedIconColor = MaterialTheme.colorScheme.primaryContainer,
        selectedTextColor = MaterialTheme.colorScheme.primary,
        unselectedTextColor = MaterialTheme.colorScheme.primaryContainer,
        indicatorColor = Color.Transparent,
    )

private fun HomeTab.labelRes(): Int =
    when (this) {
        HomeTab.Favorites -> R.string.home_tab_favorites
        HomeTab.Search -> R.string.home_tab_search
        HomeTab.Settings -> R.string.home_tab_settings
    }

private fun HomeTab.icon(): ImageVector =
    when (this) {
        HomeTab.Favorites -> Icons.Filled.Favorite
        HomeTab.Search -> Icons.Filled.Search
        HomeTab.Settings -> Icons.Filled.Settings
    }

@FormFactorPreviews
@Composable
private fun HomeScreenPreview() {
    HomeScreen(
        uiState = HomeUiState(),
        handleEvent = {},
        favoritesContent = { Text(text = "Favorites") },
        searchContent = { Text(text = "Search") },
        settingsContent = { Text(text = "Settings") },
        onBack = {},
    )
}
