package com.alxnophis.simpleradio.settings.ui.composable.provider

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.alxnophis.simpleradio.settings.ui.contract.SettingsUiState
import com.alxnophis.simpleradio.settings.ui.contract.Theme
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortCriterion
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortDirection
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortPreference

internal class SettingsPreviewProvider : PreviewParameterProvider<SettingsUiState> {
    override val values: Sequence<SettingsUiState>
        get() =
            sequenceOf(
                SettingsUiState(
                    themeOption = Theme.DARK,
                ),
                SettingsUiState(
                    themeOption = Theme.SYSTEM,
                    favoritesSortPreference =
                        FavoritesSortPreference(
                            criterion = FavoritesSortCriterion.VOTES,
                            direction = FavoritesSortDirection.ASCENDING,
                        ),
                ),
            )
}
