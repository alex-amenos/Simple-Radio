package com.alxnophis.simpleradio.storage.favorites

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import app.cash.turbine.test
import com.alxnophis.simpleradio.storage.favorites.data.FavoritesSortPreferencesRepositoryImpl
import com.alxnophis.simpleradio.storage.favorites.data.StoredFavoritesSort
import com.alxnophis.simpleradio.storage.favorites.di.favoritesSortCorruptionHandler
import com.alxnophis.simpleradio.storage.favorites.di.favoritesSortSerializer
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortCriterion
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortDirection
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import com.alxnophis.simpleradio.testing.crypto.FakeDataCipher
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.IOException

internal class FavoritesSortPreferencesRepositoryImplTest {
    @TempDir
    lateinit var tempDir: File

    private val preferencesFile by lazy { File(tempDir, "favorites_sort_preferences") }

    private val cipher = FakeDataCipher()

    private val dataStore: DataStore<StoredFavoritesSort> by lazy {
        DataStoreFactory.create(
            serializer = favoritesSortSerializer(cipher),
            corruptionHandler = favoritesSortCorruptionHandler,
            produceFile = { preferencesFile },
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
            dataStore.updateData { StoredFavoritesSort(criterion = "UNKNOWN") }

            repository.observeSortPreference().test {
                awaitItem() shouldBeEqualTo FavoritesSortPreference.default
            }
        }

    @Test
    fun `GIVEN a corrupted preferences file WHEN observed THEN the default is emitted and updates still persist`() =
        runTest {
            preferencesFile.writeBytes(byteArrayOf(0x0A, 0x7F, 0x13))

            repository.observeSortPreference().test {
                awaitItem() shouldBeEqualTo FavoritesSortPreference.default
            }

            repository.updateCriterion(FavoritesSortCriterion.VOTES)

            repository.observeSortPreference().first().criterion shouldBeEqualTo FavoritesSortCriterion.VOTES
        }

    @Test
    fun `GIVEN a read failure WHEN observed THEN the default is emitted`() =
        runTest {
            val failingRepository = FavoritesSortPreferencesRepositoryImpl(FailingDataStore())

            failingRepository.observeSortPreference().test {
                awaitItem() shouldBeEqualTo FavoritesSortPreference.default
                awaitComplete()
            }
        }

    @Test
    fun `GIVEN a write failure WHEN a criterion is updated THEN no exception escapes and the default is kept`() =
        runTest {
            val failingRepository = FavoritesSortPreferencesRepositoryImpl(FailingDataStore())

            failingRepository.updateCriterion(FavoritesSortCriterion.VOTES)
            failingRepository.updateDirection(FavoritesSortDirection.ASCENDING)

            failingRepository.observeSortPreference().test {
                awaitItem() shouldBeEqualTo FavoritesSortPreference.default
                awaitComplete()
            }
        }

    @Test
    fun `GIVEN a stored preference WHEN the file is read THEN its bytes are encrypted`() =
        runTest {
            repository.updateCriterion(FavoritesSortCriterion.VOTES)

            String(preferencesFile.readBytes(), Charsets.ISO_8859_1).contains("VOTES") shouldBeEqualTo false
        }

    @Test
    fun `GIVEN a file written with a key that was replaced WHEN observed THEN the default is emitted and updates persist again`() =
        runTest {
            val stored = """{"criterion":"VOTES"}""".toByteArray(Charsets.UTF_8)
            preferencesFile.writeBytes(cipher.encrypt(stored, "favorites_sort_preferences".toByteArray(Charsets.UTF_8)))
            cipher.replaceKey()

            repository.observeSortPreference().first() shouldBeEqualTo FavoritesSortPreference.default

            repository.updateCriterion(FavoritesSortCriterion.NAME)

            repository.observeSortPreference().first().criterion shouldBeEqualTo FavoritesSortCriterion.NAME
        }

    private class FailingDataStore : DataStore<StoredFavoritesSort> {
        override val data: Flow<StoredFavoritesSort> =
            flow {
                throw IOException("disk unavailable")
            }

        override suspend fun updateData(transform: suspend (t: StoredFavoritesSort) -> StoredFavoritesSort): StoredFavoritesSort =
            throw IOException("disk full")
    }

    private companion object {
        const val CONCURRENT_ROUNDS = 20
    }
}
