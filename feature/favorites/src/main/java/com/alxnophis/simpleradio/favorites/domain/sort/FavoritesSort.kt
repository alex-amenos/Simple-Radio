package com.alxnophis.simpleradio.favorites.domain.sort

import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStation
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortCriterion
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortDirection
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortPreference
import java.text.Collator
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

private val collators = ConcurrentHashMap<Locale, Collator>()

internal fun List<FavoriteStation>.sortedFor(preference: FavoritesSortPreference): List<FavoriteStation> {
    val collator = collators.computeIfAbsent(Locale.getDefault()) { locale -> Collator.getInstance(locale).apply { strength = Collator.PRIMARY } }
    val byName = Comparator<FavoriteStation> { first, second -> collator.compare(first.name.lowercase(), second.name.lowercase()) }
    val ascending = preference.direction == FavoritesSortDirection.ASCENDING
    val comparator: Comparator<FavoriteStation> =
        when (preference.criterion) {
            FavoritesSortCriterion.NAME -> if (ascending) byName else byName.reversed()
            FavoritesSortCriterion.VOTES -> votesComparator(ascending).thenComparing(byName)
            FavoritesSortCriterion.ADDED_AT -> addedAtComparator(ascending).thenComparing(byName)
        }
    return sortedWith(comparator)
}

private fun votesComparator(ascending: Boolean): Comparator<FavoriteStation> {
    val order = if (ascending) naturalOrder<Int>() else reverseOrder<Int>()
    return Comparator.comparing<FavoriteStation, Int?>({ it.votes }, nullsLast(order))
}

private fun addedAtComparator(ascending: Boolean): Comparator<FavoriteStation> {
    val byAddedAt = Comparator.comparingLong<FavoriteStation> { it.addedAt }
    return if (ascending) byAddedAt else byAddedAt.reversed()
}
