package com.alxnophis.simpleradio.countryselector.ui.composable

import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import com.alxnophis.simpleradio.core.model.Country
import com.alxnophis.simpleradio.core.ui.composable.CoreEmptyState
import com.alxnophis.simpleradio.core.ui.preview.FormFactorPreviews
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.alxnophis.simpleradio.core.ui.theme.mediumPadding
import com.alxnophis.simpleradio.core.ui.theme.smallPadding
import com.alxnophis.simpleradio.countryselector.R
import com.alxnophis.simpleradio.countryselector.ui.composable.provider.CountrySelectorPreviewProvider
import com.alxnophis.simpleradio.countryselector.ui.contract.CountrySelectorEvent
import com.alxnophis.simpleradio.countryselector.ui.contract.CountrySelectorStatus
import com.alxnophis.simpleradio.countryselector.ui.contract.CountrySelectorUiState

private val MAX_CONTENT_WIDTH = 600.dp
private val SHORT_WINDOW_MAX_HEIGHT = 480.dp
private const val ALL_COUNTRIES_KEY = "all_countries"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CountrySelectorScreen(
    uiState: CountrySelectorUiState,
    onCountrySelected: (Country?) -> Unit,
    onBack: () -> Unit,
    handleEvent: (CountrySelectorEvent) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val windowHeight =
        with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.height
                .toDp()
        }
    val isShortWindow = windowHeight < SHORT_WINDOW_MAX_HEIGHT
    val isKeyboardOpen = rememberIsKeyboardOpen()
    Scaffold(
        modifier =
            Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            // In a short window the keyboard leaves no room for both the bar and the results. Back still closes the screen.
            if (!(isShortWindow && isKeyboardOpen)) {
                TopAppBar(
                    title = { Text(text = stringResource(R.string.country_selector_title)) },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag(CountrySelectorTags.TAG_BACK_BUTTON),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.country_selector_cd_back),
                            )
                        }
                    },
                    scrollBehavior = scrollBehavior,
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier =
                Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier =
                    Modifier
                        .widthIn(max = MAX_CONTENT_WIDTH)
                        .fillMaxSize()
                        .testTag(CountrySelectorTags.TAG_CONTENT)
                        .selectableGroup(),
            ) {
                val listState = rememberLazyListState()
                if (isShortWindow && isKeyboardOpen) {
                    ClearFocusOnDrag(listState)
                }
                SearchField(
                    initialQuery = uiState.query,
                    onQueryChanged = { handleEvent(CountrySelectorEvent.QueryChanged(it)) },
                    onQueryEdited = { listState.requestScrollToItem(0) },
                )

                val allCountries: @Composable () -> Unit = {
                    if (uiState.query.isBlank()) {
                        CountryRow(
                            name = stringResource(R.string.country_selector_all_countries),
                            code = null,
                            isSelected = uiState.selectedCountryCode == null,
                            onClick = { onCountrySelected(null) },
                            modifier = Modifier.testTag(CountrySelectorTags.TAG_ALL_COUNTRIES),
                        )
                        HorizontalDivider()
                    }
                }

                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                ) {
                    if (uiState.status == CountrySelectorStatus.Content) {
                        LazyColumn(
                            state = listState,
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .testTag(CountrySelectorTags.TAG_LIST),
                        ) {
                            if (uiState.query.isBlank()) {
                                item(key = ALL_COUNTRIES_KEY, contentType = "all_countries") {
                                    allCountries()
                                }
                            }
                            items(
                                items = uiState.countries,
                                key = { it.code },
                                contentType = { "country" },
                            ) { country ->
                                CountryRow(
                                    name = country.name,
                                    code = country.code,
                                    isSelected = uiState.selectedCountryCode == country.code,
                                    onClick = { onCountrySelected(country) },
                                    modifier = Modifier.testTag(CountrySelectorTags.TAG_COUNTRY_ITEM_PREFIX + country.code),
                                )
                                HorizontalDivider()
                            }
                        }
                    } else {
                        ScrollableState(header = allCountries) {
                            when (uiState.status) {
                                CountrySelectorStatus.Loading -> {
                                    CircularProgressIndicator()
                                }

                                CountrySelectorStatus.Empty -> {
                                    CoreEmptyState(
                                        icon = Icons.Filled.SearchOff,
                                        message = stringResource(R.string.country_selector_empty),
                                    )
                                }

                                CountrySelectorStatus.Error -> {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        CoreEmptyState(
                                            icon = Icons.Filled.CloudOff,
                                            message = stringResource(R.string.country_selector_error),
                                            modifier = Modifier.weight(1f),
                                        )
                                        Button(onClick = { handleEvent(CountrySelectorEvent.Retry) }) {
                                            Text(text = stringResource(R.string.country_selector_retry))
                                        }
                                        Spacer(modifier = Modifier.height(mediumPadding))
                                    }
                                }

                                CountrySelectorStatus.Content -> {
                                    Unit
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberIsKeyboardOpen(): Boolean {
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    val isKeyboardOpen by remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }
    return isKeyboardOpen
}

/** Clearing the focus closes the keyboard, so the results get the whole window while the user browses them. */
@Composable
private fun ClearFocusOnDrag(listState: LazyListState) {
    val focusManager = LocalFocusManager.current
    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(isDragged) {
        if (isDragged) focusManager.clearFocus()
    }
}

/** The field owns its text: a value that round-trips through the ViewModel can move the cursor or drop characters. */
@Composable
private fun SearchField(
    initialQuery: String,
    onQueryChanged: (String) -> Unit,
    onQueryEdited: () -> Unit,
) {
    val textFieldState = rememberTextFieldState(initialQuery)
    val currentOnQueryChanged by rememberUpdatedState(onQueryChanged)
    val currentOnQueryEdited by rememberUpdatedState(onQueryEdited)
    LaunchedEffect(textFieldState) {
        var previous = textFieldState.text.toString()
        snapshotFlow { textFieldState.text.toString() }.collect { query ->
            if (query != previous) currentOnQueryEdited()
            previous = query
            currentOnQueryChanged(query)
        }
    }
    OutlinedTextField(
        state = textFieldState,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = mediumPadding, vertical = smallPadding)
                .testTag(CountrySelectorTags.TAG_SEARCH_FIELD),
        label = { Text(text = stringResource(R.string.country_selector_search_hint)) },
        shape = RoundedCornerShape(16.dp),
        leadingIcon = { Icon(imageVector = Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (textFieldState.text.isNotEmpty()) {
                IconButton(
                    onClick = { textFieldState.clearText() },
                    modifier = Modifier.testTag(CountrySelectorTags.TAG_CLEAR_BUTTON),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Clear,
                        contentDescription = stringResource(R.string.country_selector_cd_clear),
                    )
                }
            }
        },
        lineLimits = TextFieldLineLimits.SingleLine,
    )
}

/** Centers [content] in the space left below [header], and scrolls when the window is too short for both. */
@Composable
private fun ScrollableState(
    header: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier =
                Modifier
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .height(IntrinsicSize.Max),
        ) {
            header()
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                content()
            }
        }
    }
}

@Composable
private fun CountryRow(
    name: String,
    code: String?,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
                .padding(horizontal = mediumPadding, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (code != null) {
                Text(
                    text = code,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (isSelected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@FormFactorPreviews
@PreviewLightDark
@Composable
private fun CountrySelectorScreenPreview(
    @PreviewParameter(CountrySelectorPreviewProvider::class) uiState: CountrySelectorUiState,
) {
    AppTheme {
        CountrySelectorScreen(
            uiState = uiState,
            onCountrySelected = {},
            onBack = {},
            handleEvent = {},
        )
    }
}
