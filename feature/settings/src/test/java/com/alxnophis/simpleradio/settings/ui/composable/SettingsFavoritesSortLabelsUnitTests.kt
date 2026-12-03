package com.alxnophis.simpleradio.settings.ui.composable

import com.alxnophis.simpleradio.settings.R
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortCriterion
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortDirection
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.Test

internal class SettingsFavoritesSortLabelsUnitTests {
    @Test
    fun `GIVEN name criterion WHEN mapping directions THEN ascending is A-Z and descending is Z-A`() {
        favoritesSortDirectionLabel(FavoritesSortCriterion.NAME, FavoritesSortDirection.ASCENDING) shouldBeEqualTo
            R.string.settings_favorites_direction_name_asc
        favoritesSortDirectionLabel(FavoritesSortCriterion.NAME, FavoritesSortDirection.DESCENDING) shouldBeEqualTo
            R.string.settings_favorites_direction_name_desc
    }

    @Test
    fun `GIVEN votes criterion WHEN mapping directions THEN ascending is fewest votes first and descending is most votes first`() {
        favoritesSortDirectionLabel(FavoritesSortCriterion.VOTES, FavoritesSortDirection.ASCENDING) shouldBeEqualTo
            R.string.settings_favorites_direction_votes_asc
        favoritesSortDirectionLabel(FavoritesSortCriterion.VOTES, FavoritesSortDirection.DESCENDING) shouldBeEqualTo
            R.string.settings_favorites_direction_votes_desc
    }

    @Test
    fun `GIVEN added criterion WHEN mapping directions THEN ascending is oldest first and descending is newest first`() {
        favoritesSortDirectionLabel(FavoritesSortCriterion.ADDED_AT, FavoritesSortDirection.ASCENDING) shouldBeEqualTo
            R.string.settings_favorites_direction_added_asc
        favoritesSortDirectionLabel(FavoritesSortCriterion.ADDED_AT, FavoritesSortDirection.DESCENDING) shouldBeEqualTo
            R.string.settings_favorites_direction_added_desc
    }
}
