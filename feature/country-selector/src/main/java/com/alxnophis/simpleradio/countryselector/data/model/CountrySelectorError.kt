package com.alxnophis.simpleradio.countryselector.data.model

sealed interface CountrySelectorError {
    data object NetworkUnavailable : CountrySelectorError

    data object ServerError : CountrySelectorError
}
