package com.alxnophis.simpleradio.search.ui.composable

import com.alxnophis.simpleradio.search.ui.composable.provider.SearchPreviewProvider
import com.alxnophis.simpleradio.search.ui.contract.SearchStatus
import com.alxnophis.simpleradio.search.ui.contract.SearchUiState
import com.alxnophis.simpleradio.search.ui.model.SearchStationUiModel
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStation
import kotlinx.collections.immutable.toImmutableList

internal fun contentState(): SearchUiState = SearchPreviewProvider().values.first()

internal fun manyStationsState(count: Int = 40): SearchUiState =
    contentState().copy(
        stations =
            List(count) { index ->
                SearchStationUiModel(
                    station = FavoriteStation("$index", "Station $index", "https://example.com/$index", null, "MP3", 128, "Spain", votes = index),
                    country = "Spain",
                    isFavorite = false,
                )
            }.toImmutableList(),
    )

internal fun stateWithStatus(status: SearchStatus): SearchUiState = SearchUiState.initialState.copy(status = status)
