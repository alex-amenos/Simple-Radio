package com.alxnophis.simpleradio.settings.data.repository

import com.alxnophis.simpleradio.core.model.Country
import com.alxnophis.simpleradio.settings.data.model.SettingsPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeNull
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

internal class DefaultCountryRepositoryImplTest {
    private val settingsRepository: SettingsRepository = mock()
    private val repository = DefaultCountryRepositoryImpl(settingsRepository)

    @Test
    fun `GIVEN a default country in settings WHEN observed THEN the country is emitted`() =
        runTest {
            whenever(settingsRepository.getSettingsFlow()).thenReturn(
                flowOf(SettingsPreferences.default.copy(defaultCountryCode = "ES", defaultCountryName = "Spain")),
            )

            repository.observeDefaultCountry().first() shouldBeEqualTo Country(code = "ES", name = "Spain")
        }

    @Test
    fun `GIVEN a default country code without name WHEN observed THEN the code is used as name`() =
        runTest {
            whenever(settingsRepository.getSettingsFlow()).thenReturn(flowOf(SettingsPreferences.default.copy(defaultCountryCode = "ES")))

            repository.observeDefaultCountry().first() shouldBeEqualTo Country(code = "ES", name = "ES")
        }

    @Test
    fun `GIVEN no default country WHEN observed THEN null is emitted`() =
        runTest {
            whenever(settingsRepository.getSettingsFlow()).thenReturn(flowOf(SettingsPreferences.default))

            repository.observeDefaultCountry().first().shouldBeNull()
        }
}
