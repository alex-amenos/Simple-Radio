package com.alxnophis.simpleradio.countryselector.data.repository

import arrow.core.Either
import arrow.retrofit.adapter.either.networkhandling.CallError
import arrow.retrofit.adapter.either.networkhandling.HttpError
import arrow.retrofit.adapter.either.networkhandling.IOError
import arrow.retrofit.adapter.either.networkhandling.UnexpectedCallError
import com.alxnophis.simpleradio.api.exception.NoConnectivityException
import com.alxnophis.simpleradio.api.radiobrowser.RadioBrowserSearchService
import com.alxnophis.simpleradio.api.radiobrowser.model.CountryApiModel
import com.alxnophis.simpleradio.core.model.Country
import com.alxnophis.simpleradio.countryselector.data.model.CountrySelectorError
import java.text.Collator
import java.util.Locale

internal class CountrySelectorRepositoryImpl(
    private val service: RadioBrowserSearchService,
) : CountrySelectorRepository {
    // Same collation the Favorites screen uses, so accented names sort the same way on both screens.
    private val collator: Collator
        get() = Collator.getInstance(Locale.getDefault()).apply { strength = Collator.PRIMARY }

    override suspend fun getCountries(): Either<CountrySelectorError, List<Country>> =
        service
            .getCountries()
            .map { countries ->
                countries
                    .mapNotNull { it.toCountryOrNull() }
                    .distinctBy { it.code }
                    .sortedWith { first, second -> collator.compare(first.name, second.name) }
            }.mapLeft { error -> error.toCountrySelectorError() }

    private fun CallError.toCountrySelectorError(): CountrySelectorError =
        when (this) {
            is IOError -> if (cause is NoConnectivityException) CountrySelectorError.NetworkUnavailable else CountrySelectorError.ServerError
            is UnexpectedCallError -> CountrySelectorError.ServerError
            is HttpError -> CountrySelectorError.ServerError
        }

    private fun CountryApiModel.toCountryOrNull(): Country? {
        val code = isoCode?.takeIf { it.isNotBlank() } ?: return null
        if (name.isBlank() || stationCount <= 0) return null
        return Country(code = code, name = name.trim())
    }
}
