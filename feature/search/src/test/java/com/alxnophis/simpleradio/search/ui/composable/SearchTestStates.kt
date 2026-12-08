package com.alxnophis.simpleradio.search.ui.composable

import com.alxnophis.simpleradio.search.ui.composable.provider.SearchPreviewProvider
import com.alxnophis.simpleradio.search.ui.contract.SearchStatus
import com.alxnophis.simpleradio.search.ui.contract.SearchUiState

internal fun contentState(): SearchUiState = SearchPreviewProvider().values.first()

internal fun stateWithStatus(status: SearchStatus): SearchUiState = SearchUiState.initialState.copy(status = status)
