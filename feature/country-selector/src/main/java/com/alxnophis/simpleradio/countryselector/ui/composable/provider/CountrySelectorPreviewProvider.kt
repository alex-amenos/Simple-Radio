package com.alxnophis.simpleradio.countryselector.ui.composable.provider

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.alxnophis.simpleradio.core.model.Country
import com.alxnophis.simpleradio.countryselector.ui.contract.CountrySelectorStatus
import com.alxnophis.simpleradio.countryselector.ui.contract.CountrySelectorUiState
import kotlinx.collections.immutable.persistentListOf

internal class CountrySelectorPreviewProvider : PreviewParameterProvider<CountrySelectorUiState> {
    private val content =
        CountrySelectorUiState(
            status = CountrySelectorStatus.Content,
            query = "",
            selectedCountryCode = "ES",
            countries =
                persistentListOf(
                    Country("AD", "Andorra"),
                    Country("FR", "France"),
                    Country("ES", "Spain"),
                ),
        )

    override val values: Sequence<CountrySelectorUiState>
        get() =
            sequenceOf(
                content,
                CountrySelectorUiState.initialState,
                content.copy(status = CountrySelectorStatus.Empty, query = "xyz", countries = persistentListOf()),
                content.copy(status = CountrySelectorStatus.Error, countries = persistentListOf()),
            )
}
