package com.alxnophis.simpleradio.settings.ui.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import com.alxnophis.simpleradio.core.extensions.getVersion
import com.alxnophis.simpleradio.core.ui.adaptive.LocalBottomOverlayPadding
import com.alxnophis.simpleradio.core.ui.preview.FormFactorPreviews
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.alxnophis.simpleradio.settings.R
import com.alxnophis.simpleradio.settings.ui.composable.provider.SettingsPreviewProvider
import com.alxnophis.simpleradio.settings.ui.contract.SettingsUiEvent
import com.alxnophis.simpleradio.settings.ui.contract.SettingsUiState

internal val SETTINGS_MAX_CONTENT_WIDTH = 600.dp

@Composable
internal fun SettingsScreen(
    state: SettingsUiState,
    onSelectCountry: () -> Unit = {},
    onEvent: (SettingsUiEvent) -> Unit = {},
    appVersion: String = LocalContext.current.getVersion(),
) {
    AppTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
        ) { paddingValues ->
            Box(
                modifier =
                    Modifier
                        .padding(paddingValues)
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier =
                        Modifier
                            .widthIn(max = SETTINGS_MAX_CONTENT_WIDTH)
                            .fillMaxSize()
                            .testTag(SettingsTags.TAG_CONTENT)
                            .verticalScroll(rememberScrollState()),
                ) {
                    SettingsSectionTitle(title = stringResource(R.string.settings_section_appearance))
                    SettingsThemeItem(
                        modifier = Modifier.fillMaxWidth(),
                        selectedTheme = state.themeOption,
                        onOptionSelected = { theme ->
                            onEvent(SettingsUiEvent.SetTheme(theme))
                        },
                    )
                    HorizontalDivider()
                    SettingsFavoritesSortSection(
                        preference = state.favoritesSortPreference,
                        onCriterionSelected = { criterion ->
                            onEvent(SettingsUiEvent.SetFavoritesSortCriterion(criterion))
                        },
                        onDirectionSelected = { direction ->
                            onEvent(SettingsUiEvent.SetFavoritesSortDirection(direction))
                        },
                    )
                    HorizontalDivider()
                    SettingsSectionTitle(title = stringResource(R.string.settings_section_search))
                    SettingsCountryItem(
                        modifier = Modifier.fillMaxWidth(),
                        selectedCountryName = state.defaultCountryName,
                        onClick = onSelectCountry,
                    )
                    HorizontalDivider()
                    SettingsSectionTitle(title = stringResource(R.string.settings_section_about))
                    SettingsAppVersion(
                        modifier = Modifier.fillMaxWidth(),
                        appVersion = appVersion,
                    )
                    Spacer(modifier = Modifier.height(LocalBottomOverlayPadding.current))
                }
            }
        }
    }
}

@FormFactorPreviews
@Composable
private fun SettingsScreenPreview(
    @PreviewParameter(SettingsPreviewProvider::class) uiState: SettingsUiState,
) {
    SettingsScreen(
        state = uiState,
    )
}
