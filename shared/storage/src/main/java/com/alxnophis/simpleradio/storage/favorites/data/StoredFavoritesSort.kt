package com.alxnophis.simpleradio.storage.favorites.data

import kotlinx.serialization.Serializable

/** What the favorites sort file holds. The enum names stay strings, so a value this build does not know falls back to the default. */
@Serializable
internal data class StoredFavoritesSort(
    val criterion: String? = null,
    val direction: String? = null,
)
