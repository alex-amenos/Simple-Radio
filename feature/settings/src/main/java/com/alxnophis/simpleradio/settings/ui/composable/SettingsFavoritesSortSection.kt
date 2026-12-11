package com.alxnophis.simpleradio.settings.ui.composable

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.alxnophis.simpleradio.core.ui.theme.AppTheme
import com.alxnophis.simpleradio.core.ui.theme.mediumPadding
import com.alxnophis.simpleradio.settings.R
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortCriterion
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortDirection
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortPreference

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsFavoritesSortSection(
    preference: FavoritesSortPreference,
    onCriterionSelected: (FavoritesSortCriterion) -> Unit,
    onDirectionSelected: (FavoritesSortDirection) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SettingsSectionTitle(title = stringResource(R.string.settings_favorites_sorting_title))
        FavoritesSortCriterion.entries.forEach { criterion ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = criterion == preference.criterion,
                            onClick = { onCriterionSelected(criterion) },
                            role = Role.RadioButton,
                        ).padding(horizontal = mediumPadding, vertical = mediumPadding / 2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = criterion == preference.criterion,
                    onClick = null,
                )
                Text(
                    modifier = Modifier.padding(start = mediumPadding),
                    text = stringResource(criterion.label()),
                )
            }
        }
        Text(
            modifier = Modifier.padding(top = mediumPadding, bottom = mediumPadding / 2, start = mediumPadding, end = mediumPadding),
            text = stringResource(R.string.settings_favorites_direction_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        SingleChoiceSegmentedButtonRow(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = mediumPadding, vertical = mediumPadding / 2),
        ) {
            SegmentedButton(
                selected = preference.direction == FavoritesSortDirection.ASCENDING,
                onClick = { onDirectionSelected(FavoritesSortDirection.ASCENDING) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            ) {
                Text(text = stringResource(favoritesSortDirectionLabel(preference.criterion, FavoritesSortDirection.ASCENDING)))
            }
            SegmentedButton(
                selected = preference.direction == FavoritesSortDirection.DESCENDING,
                onClick = { onDirectionSelected(FavoritesSortDirection.DESCENDING) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            ) {
                Text(text = stringResource(favoritesSortDirectionLabel(preference.criterion, FavoritesSortDirection.DESCENDING)))
            }
        }
    }
}

@StringRes
private fun FavoritesSortCriterion.label(): Int =
    when (this) {
        FavoritesSortCriterion.NAME -> R.string.settings_favorites_sort_name
        FavoritesSortCriterion.VOTES -> R.string.settings_favorites_sort_votes
        FavoritesSortCriterion.ADDED_AT -> R.string.settings_favorites_sort_added
    }

@StringRes
internal fun favoritesSortDirectionLabel(
    criterion: FavoritesSortCriterion,
    direction: FavoritesSortDirection,
): Int =
    when (criterion) {
        FavoritesSortCriterion.NAME -> {
            when (direction) {
                FavoritesSortDirection.ASCENDING -> R.string.settings_favorites_direction_name_asc
                FavoritesSortDirection.DESCENDING -> R.string.settings_favorites_direction_name_desc
            }
        }

        FavoritesSortCriterion.VOTES -> {
            when (direction) {
                FavoritesSortDirection.ASCENDING -> R.string.settings_favorites_direction_votes_asc
                FavoritesSortDirection.DESCENDING -> R.string.settings_favorites_direction_votes_desc
            }
        }

        FavoritesSortCriterion.ADDED_AT -> {
            when (direction) {
                FavoritesSortDirection.ASCENDING -> R.string.settings_favorites_direction_added_asc
                FavoritesSortDirection.DESCENDING -> R.string.settings_favorites_direction_added_desc
            }
        }
    }

@PreviewLightDark
@Composable
private fun SettingsFavoritesSortSectionPreview() {
    AppTheme {
        SettingsFavoritesSortSection(
            preference = FavoritesSortPreference.default,
            onCriterionSelected = {},
            onDirectionSelected = {},
        )
    }
}
