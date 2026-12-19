package com.alxnophis.simpleradio.favorites.domain.sort

import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStation
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortCriterion
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortDirection
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortPreference
import java.text.CollationKey
import java.text.Collator
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

private val collators = ConcurrentHashMap<Locale, Collator>()

internal fun List<FavoriteStation>.sortedFor(preference: FavoritesSortPreference): List<FavoriteStation> {
    val collator = collators.computeIfAbsent(Locale.getDefault()) { locale -> Collator.getInstance(locale).apply { strength = Collator.PRIMARY } }
    // The collation key is computed once per station, not on every comparison. PRIMARY strength already ignores case.
    val keyed = map { station -> KeyedStation(station, collator.getCollationKey(station.name)) }
    val byName = Comparator<KeyedStation> { first, second -> first.nameKey.compareTo(second.nameKey) }
    val ascending = preference.direction == FavoritesSortDirection.ASCENDING
    val comparator: Comparator<KeyedStation> =
        when (preference.criterion) {
            FavoritesSortCriterion.NAME -> if (ascending) byName else byName.reversed()
            FavoritesSortCriterion.VOTES -> votesComparator(ascending).thenComparing(byName)
            FavoritesSortCriterion.ADDED_AT -> addedAtComparator(ascending).thenComparing(byName)
        }
    return keyed.sortedWith(comparator).map { it.station }
}

private class KeyedStation(
    val station: FavoriteStation,
    val nameKey: CollationKey,
)

private fun votesComparator(ascending: Boolean): Comparator<KeyedStation> {
    val order = if (ascending) naturalOrder<Int>() else reverseOrder<Int>()
    return Comparator.comparing<KeyedStation, Int?>({ it.station.votes }, nullsLast(order))
}

private fun addedAtComparator(ascending: Boolean): Comparator<KeyedStation> {
    val byAddedAt = Comparator.comparingLong<KeyedStation> { it.station.addedAt }
    return if (ascending) byAddedAt else byAddedAt.reversed()
}
