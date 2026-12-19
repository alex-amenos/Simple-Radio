package com.alxnophis.simpleradio.countryselector.data.repository

import arrow.core.Either
import com.alxnophis.simpleradio.core.model.Country
import com.alxnophis.simpleradio.countryselector.data.model.CountrySelectorError

interface CountrySelectorRepository {
    suspend fun getCountries(): Either<CountrySelectorError, List<Country>>
}
