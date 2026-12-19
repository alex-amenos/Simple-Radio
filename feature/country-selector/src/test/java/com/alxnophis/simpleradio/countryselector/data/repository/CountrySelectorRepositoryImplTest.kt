package com.alxnophis.simpleradio.countryselector.data.repository

import arrow.core.Either
import arrow.core.left
import arrow.retrofit.adapter.either.networkhandling.IOError
import arrow.retrofit.adapter.either.networkhandling.UnexpectedCallError
import com.alxnophis.simpleradio.api.exception.NoConnectivityException
import com.alxnophis.simpleradio.api.radiobrowser.RadioBrowserSearchService
import com.alxnophis.simpleradio.api.radiobrowser.model.CountryApiModel
import com.alxnophis.simpleradio.core.model.Country
import com.alxnophis.simpleradio.countryselector.data.model.CountrySelectorError
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.Test
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import java.util.Locale

internal class CountrySelectorRepositoryImplTest {
    @Test
    fun `GIVEN api returns countries WHEN getCountries THEN maps filters and sorts distinct countries`() =
        runTest {
            val apiCountries =
                listOf(
                    CountryApiModel(name = "Spain", isoCode = "ES", stationCount = 10),
                    CountryApiModel(name = "spain duplicate", isoCode = "ES", stationCount = 5),
                    CountryApiModel(name = "Andorra", isoCode = "AD", stationCount = 2),
                    CountryApiModel(name = "Empty Code", isoCode = "", stationCount = 1),
                    CountryApiModel(name = "Zero Stations", isoCode = "ZZ", stationCount = 0),
                    CountryApiModel(name = "   ", isoCode = "BL", stationCount = 4),
                )
            val service =
                mock<RadioBrowserSearchService> {
                    onBlocking { getCountries() } doReturn Either.Right(apiCountries)
                }
            val repository = CountrySelectorRepositoryImpl(service)

            val result = repository.getCountries()

            result shouldBeEqualTo
                Either.Right(
                    listOf(
                        Country(code = "AD", name = "Andorra"),
                        Country(code = "ES", name = "Spain"),
                    ),
                )
        }

    @Test
    fun `GIVEN accented names WHEN getCountries THEN they sort by their base letters like the favorites screen`() =
        runTest {
            val service =
                mock<RadioBrowserSearchService> {
                    onBlocking { getCountries() } doReturn
                        Either.Right(
                            listOf(
                                CountryApiModel(name = "Zimbabwe", isoCode = "ZW", stationCount = 1),
                                CountryApiModel(name = "Albania", isoCode = "AL", stationCount = 1),
                                CountryApiModel(name = "Åland", isoCode = "AX", stationCount = 1),
                            ),
                        )
                }
            val previousLocale = Locale.getDefault()
            Locale.setDefault(Locale.US)

            try {
                val result = CountrySelectorRepositoryImpl(service).getCountries()

                result shouldBeEqualTo
                    Either.Right(
                        listOf(
                            Country(code = "AX", name = "Åland"),
                            Country(code = "AL", name = "Albania"),
                            Country(code = "ZW", name = "Zimbabwe"),
                        ),
                    )
            } finally {
                Locale.setDefault(previousLocale)
            }
        }

    @Test
    fun `GIVEN api fails without connectivity WHEN getCountries THEN network unavailable is returned`() =
        runTest {
            val service =
                mock<RadioBrowserSearchService> {
                    onBlocking { getCountries() } doReturn IOError(NoConnectivityException()).left()
                }

            CountrySelectorRepositoryImpl(service).getCountries() shouldBeEqualTo CountrySelectorError.NetworkUnavailable.left()
        }

    @Test
    fun `GIVEN api fails unexpectedly WHEN getCountries THEN server error is returned`() =
        runTest {
            val service =
                mock<RadioBrowserSearchService> {
                    onBlocking { getCountries() } doReturn UnexpectedCallError(RuntimeException()).left()
                }

            CountrySelectorRepositoryImpl(service).getCountries() shouldBeEqualTo CountrySelectorError.ServerError.left()
        }
}
