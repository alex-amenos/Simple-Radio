package com.alxnophis.simpleradio.settings.data.repository

import com.alxnophis.simpleradio.core.model.Country
import com.alxnophis.simpleradio.core.data.repository.DefaultCountryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class DefaultCountryRepositoryImpl(
    private val settingsRepository: SettingsRepository,
) : DefaultCountryRepository {
    override fun observeDefaultCountry(): Flow<Country?> =
        settingsRepository.getSettingsFlow().map { preferences ->
            preferences.defaultCountryCode?.let { code ->
                Country(code = code, name = preferences.defaultCountryName ?: code)
            }
        }
}
