package com.alxnophis.simpleradio.core.model

import kotlinx.coroutines.flow.Flow

/**
 * Read-only access to the country the user chose as default in Settings.
 *
 * Lives in `:shared:core` so features that only need to read it (Search) do not depend on the feature that owns the
 * preference (`:feature:settings`).
 */
interface DefaultCountryRepository {
    /** Emits the default country, or `null` when none is set. */
    fun observeDefaultCountry(): Flow<Country?>
}
