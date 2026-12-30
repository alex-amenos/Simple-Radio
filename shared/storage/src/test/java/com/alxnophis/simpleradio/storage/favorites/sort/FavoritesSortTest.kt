package com.alxnophis.simpleradio.storage.favorites.sort

import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStation
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortCriterion
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortDirection
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortPreference
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStationMother
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.Test

internal class FavoritesSortTest {
    private val bravo = station("1", name = "Radio Bravo", votes = 10, addedAt = 200L)
    private val alpha = station("2", name = "Alpha FM", votes = 300, addedAt = 100L)
    private val charlie = station("3", name = "Charlie", votes = 50, addedAt = 300L)
    private val stations = listOf(bravo, alpha, charlie)

    @Test
    fun `GIVEN stations WHEN sorted by name ascending THEN ordered A to Z`() {
        stations.sortedFor(preference(FavoritesSortCriterion.NAME, FavoritesSortDirection.ASCENDING)) shouldBeEqualTo
            listOf(alpha, charlie, bravo)
    }

    @Test
    fun `GIVEN stations WHEN sorted by name descending THEN ordered Z to A`() {
        stations.sortedFor(preference(FavoritesSortCriterion.NAME, FavoritesSortDirection.DESCENDING)) shouldBeEqualTo
            listOf(bravo, charlie, alpha)
    }

    @Test
    fun `GIVEN stations WHEN sorted by votes ascending THEN fewest votes first`() {
        stations.sortedFor(preference(FavoritesSortCriterion.VOTES, FavoritesSortDirection.ASCENDING)) shouldBeEqualTo
            listOf(bravo, charlie, alpha)
    }

    @Test
    fun `GIVEN stations WHEN sorted by votes descending THEN most votes first`() {
        stations.sortedFor(preference(FavoritesSortCriterion.VOTES, FavoritesSortDirection.DESCENDING)) shouldBeEqualTo
            listOf(alpha, charlie, bravo)
    }

    @Test
    fun `GIVEN stations WHEN sorted by added at ascending THEN oldest first`() {
        stations.sortedFor(preference(FavoritesSortCriterion.ADDED_AT, FavoritesSortDirection.ASCENDING)) shouldBeEqualTo
            listOf(alpha, bravo, charlie)
    }

    @Test
    fun `GIVEN stations WHEN sorted by added at descending THEN newest first`() {
        stations.sortedFor(preference(FavoritesSortCriterion.ADDED_AT, FavoritesSortDirection.DESCENDING)) shouldBeEqualTo
            listOf(charlie, bravo, alpha)
    }

    @Test
    fun `GIVEN stations with null votes WHEN sorted by votes in both directions THEN null votes are last`() {
        val noVotes = station("1", name = "A", votes = null)
        val fewVotes = station("2", name = "B", votes = 5)
        val manyVotes = station("3", name = "C", votes = 20)
        val withNulls = listOf(noVotes, fewVotes, manyVotes)

        withNulls.sortedFor(preference(FavoritesSortCriterion.VOTES, FavoritesSortDirection.ASCENDING)) shouldBeEqualTo
            listOf(fewVotes, manyVotes, noVotes)
        withNulls.sortedFor(preference(FavoritesSortCriterion.VOTES, FavoritesSortDirection.DESCENDING)) shouldBeEqualTo
            listOf(manyVotes, fewVotes, noVotes)
    }

    @Test
    fun `GIVEN stations with equal votes WHEN sorted by votes in both directions THEN ties are ordered by name A to Z`() {
        val zeta = station("1", name = "Zeta", votes = 7)
        val alphaTied = station("2", name = "Alpha", votes = 7)
        val mike = station("3", name = "Mike", votes = 7)
        val tied = listOf(zeta, alphaTied, mike)

        tied.sortedFor(preference(FavoritesSortCriterion.VOTES, FavoritesSortDirection.ASCENDING)) shouldBeEqualTo
            listOf(alphaTied, mike, zeta)
        tied.sortedFor(preference(FavoritesSortCriterion.VOTES, FavoritesSortDirection.DESCENDING)) shouldBeEqualTo
            listOf(alphaTied, mike, zeta)
    }

    @Test
    fun `GIVEN names differing in case and accents WHEN sorted by name THEN they sort by letter`() {
        val fuego = station("1", name = "Fuego")
        val eco = station("2", name = "eco")
        val elite = station("3", name = "élite")
        val mixed = listOf(fuego, eco, elite)

        mixed.sortedFor(preference(FavoritesSortCriterion.NAME, FavoritesSortDirection.ASCENDING)) shouldBeEqualTo
            listOf(eco, elite, fuego)
    }

    @Test
    fun `GIVEN names differing only in case WHEN sorted by name THEN they stay together`() {
        val upperRadio = station("1", name = "Radio Uno")
        val lowerAlpha = station("2", name = "alpha")
        val lowerRadio = station("3", name = "radio uno")
        val zeta = station("4", name = "Zeta")
        val cased = listOf(upperRadio, lowerAlpha, lowerRadio, zeta)

        cased.sortedFor(preference(FavoritesSortCriterion.NAME, FavoritesSortDirection.ASCENDING)) shouldBeEqualTo
            listOf(lowerAlpha, upperRadio, lowerRadio, zeta)
        cased.sortedFor(preference(FavoritesSortCriterion.NAME, FavoritesSortDirection.DESCENDING)) shouldBeEqualTo
            listOf(zeta, upperRadio, lowerRadio, lowerAlpha)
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

    private fun station(
        id: String,
        name: String = "Station $id",
        votes: Int? = null,
        addedAt: Long = 0L,
    ) = FavoriteStationMother.create(id = id, name = name, votes = votes, addedAt = addedAt)
}
