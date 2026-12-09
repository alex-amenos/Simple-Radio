package com.alxnophis.simpleradio.search.ui.composable

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.alxnophis.simpleradio.core.ui.adaptive.LocalBottomOverlayPadding
import com.alxnophis.simpleradio.core.ui.adaptive.rememberShouldUseSideLayout
import com.alxnophis.simpleradio.core.ui.composable.CoreEmptyState
import com.alxnophis.simpleradio.core.ui.composable.CoreStationIcon
import com.alxnophis.simpleradio.core.ui.preview.FormFactorPreviews
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.alxnophis.simpleradio.core.ui.theme.mediumPadding
import com.alxnophis.simpleradio.core.ui.theme.smallPadding
import com.alxnophis.simpleradio.search.R
import com.alxnophis.simpleradio.core.model.Country
import com.alxnophis.simpleradio.search.ui.composable.provider.SearchPreviewProvider
import com.alxnophis.simpleradio.search.ui.contract.SearchEvent
import com.alxnophis.simpleradio.search.ui.contract.SearchStatus
import com.alxnophis.simpleradio.search.ui.contract.SearchUiState
import com.alxnophis.simpleradio.search.ui.model.SearchStationUiModel
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStation
import java.text.NumberFormat

@Composable
internal fun SearchScreen(
    uiState: SearchUiState,
    onStationSelected: (stations: List<FavoriteStation>, index: Int) -> Unit,
    onSelectCountry: () -> Unit = {},
    handleEvent: (SearchEvent) -> Unit,
) {
    val useSideLayout = rememberShouldUseSideLayout()
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        val contentModifier =
            Modifier
                .padding(innerPadding)
                .fillMaxSize()
        val listState = rememberLazyListState()
        if (useSideLayout) {
            SearchSideBySideLayout(
                uiState = uiState,
                listState = listState,
                onStationSelected = onStationSelected,
                onSelectCountry = onSelectCountry,
                handleEvent = handleEvent,
                modifier = contentModifier,
            )
        } else {
            SearchStackedLayout(
                uiState = uiState,
                listState = listState,
                onStationSelected = onStationSelected,
                onSelectCountry = onSelectCountry,
                handleEvent = handleEvent,
                modifier = contentModifier,
            )
        }
    }
}

@Composable
private fun SearchStackedLayout(
    uiState: SearchUiState,
    listState: LazyListState,
    onStationSelected: (stations: List<FavoriteStation>, index: Int) -> Unit,
    onSelectCountry: () -> Unit,
    handleEvent: (SearchEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        SearchFilters(
            query = uiState.query,
            selectedCountry = uiState.selectedCountry,
            onSelectCountry = onSelectCountry,
            handleEvent = handleEvent,
            modifier = Modifier.testTag(SearchTags.FILTERS),
        )
        Box(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag(SearchTags.RESULTS),
        ) {
            SearchResults(uiState = uiState, listState = listState, onStationSelected = onStationSelected, handleEvent = handleEvent)
        }
    }
}

@Composable
private fun SearchSideBySideLayout(
    uiState: SearchUiState,
    listState: LazyListState,
    onStationSelected: (stations: List<FavoriteStation>, index: Int) -> Unit,
    onSelectCountry: () -> Unit,
    handleEvent: (SearchEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filtersScrollState = rememberScrollState()
    BoxWithConstraints(modifier = modifier) {
        val filtersWidth = (maxWidth * SEARCH_FILTERS_WIDTH_FRACTION).coerceIn(SearchFiltersMinWidth, SearchFiltersMaxWidth)
        Row(modifier = Modifier.fillMaxSize()) {
            SearchFilters(
                query = uiState.query,
                selectedCountry = uiState.selectedCountry,
                onSelectCountry = onSelectCountry,
                handleEvent = handleEvent,
                modifier =
                    Modifier
                        .width(filtersWidth)
                        .fillMaxHeight()
                        .verticalScroll(filtersScrollState)
                        .testTag(SearchTags.FILTERS),
                bottomPadding = LocalBottomOverlayPadding.current,
            )
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag(SearchTags.RESULTS),
            ) {
                SearchResults(uiState = uiState, listState = listState, onStationSelected = onStationSelected, handleEvent = handleEvent)
            }
        }
    }
}

@Composable
private fun SearchFilters(
    query: String,
    selectedCountry: Country?,
    onSelectCountry: () -> Unit,
    handleEvent: (SearchEvent) -> Unit,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp,
) {
    Column(
        modifier =
            modifier
                .padding(horizontal = mediumPadding)
                .padding(top = smallPadding, bottom = smallPadding + bottomPadding),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { handleEvent(SearchEvent.QueryChanged(it)) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(text = stringResource(R.string.search_name_label)) },
            shape = SearchFieldShape,
            leadingIcon = { Icon(imageVector = Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { handleEvent(SearchEvent.QueryChanged("")) }) {
                        Icon(imageVector = Icons.Filled.Clear, contentDescription = stringResource(R.string.search_cd_clear))
                    }
                }
            },
            singleLine = true,
        )
        Spacer(modifier = Modifier.height(smallPadding))
        val countryLabel = stringResource(R.string.search_country_label)
        val countryValue = selectedCountry?.name ?: stringResource(R.string.search_country_all)
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(
                        onClickLabel = stringResource(R.string.search_cd_select_country),
                        role = Role.Button,
                        onClick = onSelectCountry,
                    ),
        ) {
            OutlinedTextField(
                value = countryValue,
                onValueChange = {},
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clearAndSetSemantics {
                            // The Box merges its children into one button node ("Country, Spain, button"), not a disabled edit field.
                            contentDescription = countryLabel
                            text = AnnotatedString(countryValue)
                        },
                enabled = false,
                readOnly = true,
                singleLine = true,
                shape = SearchFieldShape,
                label = { Text(text = countryLabel) },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Filled.ArrowDropDown,
                        contentDescription = null,
                    )
                },
                colors =
                    OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
            )
        }
    }
}

@Composable
private fun SearchErrorState(
    message: String,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CoreEmptyState(
            icon = Icons.Filled.CloudOff,
            message = message,
            modifier = Modifier.weight(1f),
        )
        Button(onClick = onRetry) {
            Text(text = stringResource(R.string.search_retry))
        }
        Spacer(modifier = Modifier.height(mediumPadding + LocalBottomOverlayPadding.current))
    }
}

@Composable
private fun SearchResults(
    uiState: SearchUiState,
    listState: LazyListState,
    onStationSelected: (stations: List<FavoriteStation>, index: Int) -> Unit,
    handleEvent: (SearchEvent) -> Unit,
) {
    when (uiState.status) {
        SearchStatus.Loading -> {
            // The list state is hoisted to survive orientation changes, so it outlives the LazyColumn.
            // A new search goes through Loading, which means its results must start at the top.
            LaunchedEffect(listState) { listState.scrollToItem(0) }
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        SearchStatus.Empty -> {
            CoreEmptyState(
                icon = Icons.Filled.SearchOff,
                message = stringResource(R.string.search_empty),
            )
        }

        SearchStatus.Offline -> {
            SearchErrorState(message = stringResource(R.string.search_error), onRetry = { handleEvent(SearchEvent.Retry) })
        }

        SearchStatus.Error -> {
            SearchErrorState(message = stringResource(R.string.search_error_server), onRetry = { handleEvent(SearchEvent.Retry) })
        }

        SearchStatus.Content -> {
            val currentStations by rememberUpdatedState(uiState.stations)
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding =
                    PaddingValues(
                        start = mediumPadding,
                        top = mediumPadding,
                        end = mediumPadding,
                        bottom = mediumPadding + LocalBottomOverlayPadding.current,
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(
                    items = uiState.stations,
                    key = { _, item -> item.station.id },
                    contentType = { _, _ -> "station" },
                ) { index, item ->
                    SearchStationItem(
                        item = item,
                        onClick = { onStationSelected(currentStations.map { it.station }, index) },
                        onToggleFavorite = { handleEvent(SearchEvent.ToggleFavorite(item.station)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchStationItem(
    item: SearchStationUiModel,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoreStationIcon(faviconUrl = item.station.faviconUrl, size = 48.dp)
            Spacer(modifier = Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.station.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val technicalInfo = rememberTechnicalInfo(item.station.codec, item.station.bitrate, item.station.votes)
                if (technicalInfo.isNotEmpty()) {
                    Text(
                        text = technicalInfo,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!item.country.isNullOrEmpty()) {
                    Text(
                        text = item.country,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f),
                    )
                }
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (item.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription =
                        stringResource(
                            if (item.isFavorite) R.string.search_cd_remove_favorite else R.string.search_cd_add_favorite,
                            item.station.name,
                        ),
                    tint = if (item.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Builds `codec · bitrate · votes` once per station, instead of on every recomposition of the row. */
@Composable
private fun rememberTechnicalInfo(
    codec: String?,
    bitrate: Int?,
    votes: Int?,
): String {
    val locale = LocalConfiguration.current.locales[0]
    val resources = LocalContext.current.resources
    return remember(codec, bitrate, votes, locale, resources) {
        val bitrateText = bitrate?.let { resources.getString(R.string.search_bitrate_kbps, it) }
        val votesText =
            votes?.let { count ->
                resources.getQuantityString(R.plurals.search_votes, count, NumberFormat.getIntegerInstance(locale).format(count))
            }
        listOfNotNull(codec, bitrateText, votesText).joinToString(" · ")
    }
}

@FormFactorPreviews
@Composable
private fun SearchScreenPreview(
    @PreviewParameter(SearchPreviewProvider::class) uiState: SearchUiState,
) {
    AppTheme {
        SearchScreen(
            uiState = uiState,
            onStationSelected = { _, _ -> },
            onSelectCountry = {},
            handleEvent = {},
        )
    }
}

private val SearchFieldShape = RoundedCornerShape(16.dp)
private const val SEARCH_FILTERS_WIDTH_FRACTION = 0.36f
private val SearchFiltersMinWidth = 200.dp
private val SearchFiltersMaxWidth = 340.dp
