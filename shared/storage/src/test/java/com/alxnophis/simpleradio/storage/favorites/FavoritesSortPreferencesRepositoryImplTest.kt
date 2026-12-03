package com.alxnophis.simpleradio.storage.favorites

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import app.cash.turbine.test
import com.alxnophis.simpleradio.storage.favorites.data.FavoritesSortPreferencesRepositoryImpl
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortCriterion
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortDirection
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

internal class FavoritesSortPreferencesRepositoryImplTest {
    @TempDir
    lateinit var tempDir: File

    private val dataStore: DataStore<Preferences> by lazy {
        PreferenceDataStoreFactory.create(
            produceFile = { File(tempDir, "favorites_sort.preferences_pb") },
        )
    }
    private val repository by lazy { FavoritesSortPreferencesRepositoryImpl(dataStore) }

    @Test
    fun `GIVEN nothing stored WHEN observed THEN the default preference is emitted`() =
        runTest {
            repository.observeSortPreference().test {
                awaitItem() shouldBeEqualTo FavoritesSortPreference.default
            }
        }

    @Test
    fun `GIVEN a criterion and a direction WHEN updated THEN observe emits the updated preference`() =
        runTest {
            repository.updateCriterion(FavoritesSortCriterion.VOTES)
            repository.updateDirection(FavoritesSortDirection.ASCENDING)

            repository.observeSortPreference().test {
                awaitItem() shouldBeEqualTo FavoritesSortPreference(FavoritesSortCriterion.VOTES, FavoritesSortDirection.ASCENDING)
            }
        }

    @Test
    fun `GIVEN a criterion and a direction update WHEN run concurrently THEN both are kept`() =
        runTest {
            val criteria = FavoritesSortCriterion.entries
            val directions = FavoritesSortDirection.entries

            repeat(CONCURRENT_ROUNDS) { round ->
                val criterion = criteria[round % criteria.size]
                val direction = directions[round % directions.size]

                coroutineScope {
                    launch(Dispatchers.Default) { repository.updateCriterion(criterion) }
                    launch(Dispatchers.Default) { repository.updateDirection(direction) }
                }

                repository.observeSortPreference().first() shouldBeEqualTo FavoritesSortPreference(criterion, direction)
            }
        }

    @Test
    fun `GIVEN an unknown stored criterion WHEN observed THEN the default is emitted`() =
        runTest {
            dataStore.edit { it[stringPreferencesKey("favorites_sort_criterion")] = "UNKNOWN" }

            repository.observeSortPreference().test {
                awaitItem() shouldBeEqualTo FavoritesSortPreference.default
            }
        }

    private companion object {
        const val CONCURRENT_ROUNDS = 20
    }
}
