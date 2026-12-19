package com.alxnophis.simpleradio.core.data.repository

import com.alxnophis.simpleradio.core.model.Country
import kotlinx.coroutines.flow.Flow

/**
 * Read-only access to the country the user chose as default in Settings.
 *
 * Lives in `:shared:core` so features that only need to read it (Search) do not depend on the feature that owns the
 * preference (`:feature:settings`).
 */
fun interface DefaultCountryRepository {
    fun observeDefaultCountry(): Flow<Country?>
}
