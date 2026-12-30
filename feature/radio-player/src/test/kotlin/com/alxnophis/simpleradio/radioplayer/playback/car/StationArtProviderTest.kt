package com.alxnophis.simpleradio.radioplayer.playback.car

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStation
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStationMother
import com.alxnophis.simpleradio.storage.favorites.repository.FavoriteStationsRepository
import kotlinx.coroutines.flow.flowOf
import org.amshove.kluent.shouldBeEqualTo
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.robolectric.Shadows.shadowOf
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.CountDownLatch

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
internal class StationArtProviderTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val station = FavoriteStationMother.create(id = "1")

    @After
    fun tearDown() = stopKoin()

    @Test
    fun `GIVEN a cached logo WHEN a favorite is opened THEN the file is served`() {
        val cache = File(context.cacheDir, "station_art").apply { mkdirs() }
        File(cache, sha256(station.faviconUrl.orEmpty())).writeText("logo")

        val served = provider().openFile(StationArtProvider.uriFor(context, "1"), "r")

        served.use { FileInputStream(it.fileDescriptor).readBytes().decodeToString() shouldBeEqualTo "logo" }
    }

    @Test
    fun `GIVEN a station that is not a favorite WHEN opened THEN nothing is served`() {
        val provider = provider()

        assertThrows(FileNotFoundException::class.java) { provider.openFile(StationArtProvider.uriFor(context, "9"), "r") }
    }

    @Test
    fun `GIVEN a write mode WHEN opened THEN it is refused`() {
        val provider = provider()

        assertThrows(FileNotFoundException::class.java) { provider.openFile(StationArtProvider.uriFor(context, "1"), "w") }
    }

    @Test
    fun `GIVEN another app WHEN it asks for a favorite logo THEN it is refused`() {
        val provider = provider()
        shadowOf(provider).setCallingPackage("com.example.stranger")

        assertThrows(SecurityException::class.java) { provider.openFile(StationArtProvider.uriFor(context, "1"), "r") }
    }

    @Test
    fun `GIVEN the car WHEN it asks for something that is not a favorite THEN it gets past the caller check`() {
        val provider = provider()
        shadowOf(provider).setCallingPackage("com.google.android.projection.gearhead")

        assertThrows(FileNotFoundException::class.java) { provider.openFile(StationArtProvider.uriFor(context, "9"), "r") }
    }

    @Test
    fun `GIVEN a logo that is not served over https WHEN opened THEN nothing is served`() {
        val provider = provider(FavoriteStationMother.create(id = "1", faviconUrl = "http://example.com/logo.png"))

        assertThrows(FileNotFoundException::class.java) { provider.openFile(StationArtProvider.uriFor(context, "1"), "r") }
    }

    @Test
    fun `GIVEN a malformed logo address WHEN opened THEN it only reports a missing logo`() {
        val provider = provider(FavoriteStationMother.create(id = "1", faviconUrl = "https://[broken"))

        assertThrows(FileNotFoundException::class.java) { provider.openFile(StationArtProvider.uriFor(context, "1"), "r") }
    }

    @Test(timeout = 10_000)
    fun `GIVEN a logo not yet cached WHEN opened THEN it returns before the server answers`() {
        File(context.cacheDir, "station_art").deleteRecursively()
        val answer = CountDownLatch(1)
        val provider = provider()
        provider.downloader =
            LogoDownloader(open = {
                answer.await()
                throw IOException("no server")
            })

        val served = provider.openFile(StationArtProvider.uriFor(context, "1"), "r")

        answer.count shouldBeEqualTo 1L
        answer.countDown()
        served.close()
    }

    private fun sha256(text: String): String =
        MessageDigest
            .getInstance("SHA-256")
            .digest(text.toByteArray())
            .joinToString("") { "%02x".format(it) }

    private fun provider(favorite: FavoriteStation = station): StationArtProvider {
        val favorites: FavoriteStationsRepository = mock { on { observeFavorites() } doReturn flowOf(listOf(favorite)) }
        startKoin { modules(module { single<FavoriteStationsRepository> { favorites } }) }
        return Robolectric.buildContentProvider(StationArtProvider::class.java).create().get()
    }
}
