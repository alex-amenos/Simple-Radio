package com.alxnophis.simpleradio.favorites.domain.sort

import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStation
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortCriterion
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortDirection
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortPreference
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.Test

internal class FavoritesSortTest {
    private val stations =
        listOf(
            station("1", name = "Radio Bravo", votes = 10, addedAt = 200L),
            station("2", name = "Alpha FM", votes = 300, addedAt = 100L),
            station("3", name = "Charlie", votes = 50, addedAt = 300L),
        )

    @Test
    fun `GIVEN stations WHEN sorted by name ascending THEN ordered A to Z`() {
        stations.sortedFor(preference(FavoritesSortCriterion.NAME, FavoritesSortDirection.ASCENDING)).ids() shouldBeEqualTo
            listOf("2", "3", "1")
    }

    @Test
    fun `GIVEN stations WHEN sorted by name descending THEN ordered Z to A`() {
        stations.sortedFor(preference(FavoritesSortCriterion.NAME, FavoritesSortDirection.DESCENDING)).ids() shouldBeEqualTo
            listOf("1", "3", "2")
    }

    @Test
    fun `GIVEN stations WHEN sorted by votes ascending THEN fewest votes first`() {
        stations.sortedFor(preference(FavoritesSortCriterion.VOTES, FavoritesSortDirection.ASCENDING)).ids() shouldBeEqualTo
            listOf("1", "3", "2")
    }

    @Test
    fun `GIVEN stations WHEN sorted by votes descending THEN most votes first`() {
        stations.sortedFor(preference(FavoritesSortCriterion.VOTES, FavoritesSortDirection.DESCENDING)).ids() shouldBeEqualTo
            listOf("2", "3", "1")
    }

    @Test
    fun `GIVEN stations WHEN sorted by added at ascending THEN oldest first`() {
        stations.sortedFor(preference(FavoritesSortCriterion.ADDED_AT, FavoritesSortDirection.ASCENDING)).ids() shouldBeEqualTo
            listOf("2", "1", "3")
    }

    @Test
    fun `GIVEN stations WHEN sorted by added at descending THEN newest first`() {
        stations.sortedFor(preference(FavoritesSortCriterion.ADDED_AT, FavoritesSortDirection.DESCENDING)).ids() shouldBeEqualTo
            listOf("3", "1", "2")
    }

    @Test
    fun `GIVEN stations with null votes WHEN sorted by votes in both directions THEN null votes are last`() {
        val withNulls =
            listOf(
                station("1", name = "A", votes = null),
                station("2", name = "B", votes = 5),
                station("3", name = "C", votes = 20),
            )

        withNulls.sortedFor(preference(FavoritesSortCriterion.VOTES, FavoritesSortDirection.ASCENDING)).ids() shouldBeEqualTo
            listOf("2", "3", "1")
        withNulls.sortedFor(preference(FavoritesSortCriterion.VOTES, FavoritesSortDirection.DESCENDING)).ids() shouldBeEqualTo
            listOf("3", "2", "1")
    }

    @Test
    fun `GIVEN stations with equal votes WHEN sorted by votes in both directions THEN ties are ordered by name A to Z`() {
        val tied =
            listOf(
                station("1", name = "Zeta", votes = 7),
                station("2", name = "Alpha", votes = 7),
                station("3", name = "Mike", votes = 7),
            )

        tied.sortedFor(preference(FavoritesSortCriterion.VOTES, FavoritesSortDirection.ASCENDING)).ids() shouldBeEqualTo
            listOf("2", "3", "1")
        tied.sortedFor(preference(FavoritesSortCriterion.VOTES, FavoritesSortDirection.DESCENDING)).ids() shouldBeEqualTo
            listOf("2", "3", "1")
    }

    @Test
    fun `GIVEN names differing in case and accents WHEN sorted by name THEN they sort by letter`() {
        val mixed =
            listOf(
                station("1", name = "Fuego"),
                station("2", name = "eco"),
                station("3", name = "élite"),
            )

        mixed.sortedFor(preference(FavoritesSortCriterion.NAME, FavoritesSortDirection.ASCENDING)).ids() shouldBeEqualTo
            listOf("2", "3", "1")
    }

    @Test
    fun `GIVEN names differing only in case WHEN sorted by name THEN they stay together`() {
        val cased =
            listOf(
                station("1", name = "Radio Uno"),
                station("2", name = "alpha"),
                station("3", name = "radio uno"),
                station("4", name = "Zeta"),
            )

        cased.sortedFor(preference(FavoritesSortCriterion.NAME, FavoritesSortDirection.ASCENDING)).ids() shouldBeEqualTo
            listOf("2", "1", "3", "4")
        cased.sortedFor(preference(FavoritesSortCriterion.NAME, FavoritesSortDirection.DESCENDING)).ids() shouldBeEqualTo
            listOf("4", "1", "3", "2")
    }

    @Test
    fun `GIVEN no favorites WHEN sorted by any preference THEN the result is empty`() {
        val empty = emptyList<FavoriteStation>()

        FavoritesSortCriterion.entries.forEach { criterion ->
            FavoritesSortDirection.entries.forEach { direction ->
                empty.sortedFor(preference(criterion, direction)) shouldBeEqualTo emptyList()
            }
        }
    }

    private fun preference(
        criterion: FavoritesSortCriterion,
        direction: FavoritesSortDirection,
    ) = FavoritesSortPreference(criterion, direction)

    private fun List<FavoriteStation>.ids() = map { it.id }

    private fun station(
        id: String,
        name: String = "Station $id",
        votes: Int? = null,
        addedAt: Long = 0L,
    ) = FavoriteStation(
        id = id,
        name = name,
        streamUrl = "https://example.com/$id",
        faviconUrl = null,
        codec = "MP3",
        bitrate = 128,
        country = "Spain",
        votes = votes,
        addedAt = addedAt,
    )
}
