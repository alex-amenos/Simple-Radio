package com.alxnophis.simpleradio.settings.ui.contract

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import arrow.optics.optics
import com.alxnophis.simpleradio.core.ui.viewmodel.UiEvent
import com.alxnophis.simpleradio.core.ui.viewmodel.UiState
import com.alxnophis.simpleradio.settings.R
import com.alxnophis.simpleradio.settings.data.model.SettingsPreferences
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortCriterion
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortDirection
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortPreference

internal sealed class SettingsUiEvent : UiEvent {
    data class SetTheme(
        val theme: Theme,
    ) : SettingsUiEvent()

    data class SetDefaultCountry(
        val countryCode: String?,
        val countryName: String?,
    ) : SettingsUiEvent()

    data class SetFavoritesSortCriterion(
        val criterion: FavoritesSortCriterion,
    ) : SettingsUiEvent()

    data class SetFavoritesSortDirection(
        val direction: FavoritesSortDirection,
    ) : SettingsUiEvent()
}

@optics
@Immutable
internal data class SettingsUiState(
    val themeOption: Theme,
    val defaultCountryCode: String? = null,
    val defaultCountryName: String? = null,
    val favoritesSortPreference: FavoritesSortPreference = FavoritesSortPreference.default,
) : UiState {
    internal companion object {
        val initialState =
            SettingsUiState(
                themeOption = Theme.SYSTEM,
                defaultCountryCode = null,
                defaultCountryName = null,
                favoritesSortPreference = FavoritesSortPreference.default,
            )
    }
}

internal enum class Theme(
    @StringRes val label: Int,
) {
    LIGHT(R.string.settings_light),
    DARK(R.string.settings_dark),
    SYSTEM(R.string.settings_system),
    ;

    fun map(): SettingsPreferences.ThemeOptions =
        when (this) {
            LIGHT -> SettingsPreferences.ThemeOptions.LIGHT
            DARK -> SettingsPreferences.ThemeOptions.DARK
            SYSTEM -> SettingsPreferences.ThemeOptions.SYSTEM
        }
}
