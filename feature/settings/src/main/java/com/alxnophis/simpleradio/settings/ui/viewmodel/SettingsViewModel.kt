package com.alxnophis.simpleradio.settings.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alxnophis.simpleradio.settings.data.repository.SettingsRepository
import com.alxnophis.simpleradio.settings.ui.contract.SettingsUiEvent
import com.alxnophis.simpleradio.settings.ui.contract.SettingsUiState
import com.alxnophis.simpleradio.settings.ui.contract.Theme
import com.alxnophis.simpleradio.settings.ui.mapper.map
import com.alxnophis.simpleradio.storage.favorites.repository.FavoritesSortPreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val favoritesSortRepository: FavoritesSortPreferencesRepository,
    initialState: SettingsUiState = SettingsUiState.initialState,
) : ViewModel() {
    val uiState =
        combine(
            settingsRepository.getSettingsFlow(),
            favoritesSortRepository.observeSortPreference(),
        ) { preferences, sortPreference ->
            SettingsUiState(
                themeOption = preferences.themeOption.map(),
                defaultCountryCode = preferences.defaultCountryCode,
                defaultCountryName = preferences.defaultCountryName,
                favoritesSortPreference = sortPreference,
            )
        }.stateIn(
            scope = viewModelScope,
            initialValue = initialState,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
        )

    fun handleEvent(event: SettingsUiEvent) {
        viewModelScope.launch {
            when (event) {
                is SettingsUiEvent.SetTheme -> setTheme(event.theme)
                is SettingsUiEvent.SetDefaultCountry -> setDefaultCountry(event.countryCode, event.countryName)
                is SettingsUiEvent.SetFavoritesSortCriterion -> favoritesSortRepository.updateCriterion(event.criterion)
                is SettingsUiEvent.SetFavoritesSortDirection -> favoritesSortRepository.updateDirection(event.direction)
            }
        }
    }

    private suspend fun setTheme(theme: Theme) {
        settingsRepository.updateThemeOption(theme.map())
    }

    private suspend fun setDefaultCountry(
        countryCode: String?,
        countryName: String?,
    ) {
        settingsRepository.updateDefaultCountry(countryCode, countryName)
    }
}
