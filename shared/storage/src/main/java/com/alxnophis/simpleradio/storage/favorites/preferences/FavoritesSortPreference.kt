package com.alxnophis.simpleradio.storage.favorites.preferences

data class FavoritesSortPreference(
    val criterion: FavoritesSortCriterion,
    val direction: FavoritesSortDirection,
) {
    companion object {
        val default = FavoritesSortPreference(FavoritesSortCriterion.ADDED_AT, FavoritesSortDirection.DESCENDING)
    }
}
