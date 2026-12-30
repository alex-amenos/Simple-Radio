package com.alxnophis.simpleradio.radioplayer.playback

import android.content.Context
import android.os.Bundle
import android.os.Process
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.test.core.app.ApplicationProvider
import com.alxnophis.simpleradio.api.radiobrowser.RadioBrowserSearchService
import com.alxnophis.simpleradio.radioplayer.R
import com.alxnophis.simpleradio.radioplayer.data.model.RadioStationMother
import com.alxnophis.simpleradio.radioplayer.playback.car.CarLogos
import com.alxnophis.simpleradio.radioplayer.playback.car.FAVORITES_ID
import com.alxnophis.simpleradio.radioplayer.playback.car.LogoDownloader
import com.alxnophis.simpleradio.radioplayer.playback.car.ROOT_ID
import com.alxnophis.simpleradio.radioplayer.playback.car.RadioLibrary
import com.alxnophis.simpleradio.radioplayer.playback.car.logoFile
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStation
import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStationMother
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortPreference
import com.alxnophis.simpleradio.storage.favorites.repository.FavoriteStationsRepository
import com.alxnophis.simpleradio.storage.favorites.repository.FavoritesSortPreferencesRepository
import java.io.IOException
import java.util.concurrent.ExecutionException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import org.amshove.kluent.shouldBeEqualTo
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@UnstableApi
internal class RadioLibrarySessionCallbackTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val player = ExoPlayer.Builder(context).build()
    private var session: MediaLibrarySession? = null

    private val car = controller("com.google.android.projection.gearhead", trusted = true)
    private val stranger = controller("com.example.stranger", trusted = false)
    private val phoneApp = controller(context.packageName, trusted = true)

    @After
    fun tearDown() {
        session?.release()
        player.release()
        scope.cancel()
    }

    @Test
    fun `GIVEN favorites WHEN the car browses THEN it sees one tab with the stations`() {
        listOf("1", "2").forEach { id ->
            logoFile(context, favorite(id).faviconUrl.orEmpty()).apply { parentFile?.mkdirs() }.writeText("logo")
        }
        val (callback, session) = create(favorite("1"), favorite("2"))

        val tabs = callback.onGetChildren(session, car, ROOT_ID, 0, Int.MAX_VALUE, null).get().value
        val stations = callback.onGetChildren(session, car, FAVORITES_ID, 0, Int.MAX_VALUE, null).get().value

        tabs?.map { it.mediaId } shouldBeEqualTo listOf(FAVORITES_ID)
        stations?.map { it.mediaId } shouldBeEqualTo listOf("1", "2")
        stations?.map { it.mediaMetadata.artworkUri?.toString() } shouldBeEqualTo
            listOf("content://${context.packageName}.stationart/1", "content://${context.packageName}.stationart/2")
    }

    @Test
    fun `GIVEN no favorites WHEN the car browses THEN it is told to add them on the phone`() {
        val (callback, session) = create()

        val result = callback.onGetChildren(session, car, FAVORITES_ID, 0, Int.MAX_VALUE, null).get()

        result.resultCode shouldBeEqualTo SessionError.ERROR_SESSION_AUTHENTICATION_EXPIRED
        result.sessionError?.message shouldBeEqualTo context.getString(R.string.radioplayer_car_no_favorites)
    }

    @Test
    fun `GIVEN no favorites and a station loaded WHEN the car browses THEN the list is empty without an error`() {
        val (callback, session) = create()
        player.setMediaItem(MediaItem.fromUri("https://example.com/1/stream"))
        player.prepare()

        val result = callback.onGetChildren(session, car, FAVORITES_ID, 0, Int.MAX_VALUE, null).get()

        result.resultCode shouldBeEqualTo LibraryResult.RESULT_SUCCESS
        result.value?.size shouldBeEqualTo 0
    }

    @Test
    fun `GIVEN the car picks a station WHEN set THEN the favorites are queued with their streams`() {
        val (callback, session) = create(favorite("1"), favorite("2"))
        val picked = MediaItem.Builder().setMediaId("2").build()

        val result = callback.onSetMediaItems(session, car, listOf(picked), C.INDEX_UNSET, C.TIME_UNSET).get()

        result.startIndex shouldBeEqualTo 1
        result.mediaItems.map { it.localConfiguration?.uri.toString() } shouldBeEqualTo
            listOf("https://example.com/1/stream", "https://example.com/2/stream")
    }

    @Test
    fun `GIVEN a voice request WHEN set THEN the named favorite plays`() {
        val (callback, session) = create(favorite("1"), favorite("2"))
        val spoken =
            MediaItem
                .Builder()
                .setRequestMetadata(
                    MediaItem.RequestMetadata
                        .Builder()
                        .setSearchQuery("station 2")
                        .build(),
                ).build()

        val result = callback.onSetMediaItems(session, car, listOf(spoken), C.INDEX_UNSET, C.TIME_UNSET).get()

        result.mediaItems[result.startIndex].mediaId shouldBeEqualTo "2"
    }

    @Test
    fun `GIVEN another app sends its own url WHEN added THEN the stored stream is played instead`() {
        val (callback, session) = create(favorite("1"))
        val forged =
            MediaItem
                .Builder()
                .setMediaId("1")
                .setUri("https://evil.example.com/a.mp3")
                .build()

        val result = callback.onAddMediaItems(session, stranger, listOf(forged)).get()

        result.map { it.localConfiguration?.uri.toString() } shouldBeEqualTo listOf("https://example.com/1/stream")
    }

    @Test
    fun `GIVEN each kind of controller WHEN connecting THEN only allowed ones browse and set the sleep timer`() {
        val (callback, session) = create()

        fun canBrowse(controller: MediaSession.ControllerInfo) =
            callback.onConnect(session, controller).availableSessionCommands.contains(SessionCommand.COMMAND_CODE_LIBRARY_GET_CHILDREN)

        fun canSetTimer(controller: MediaSession.ControllerInfo) =
            callback.onConnect(session, controller).availableSessionCommands.contains(RadioSessionCommands.SET_SLEEP_TIMER)

        listOf(phoneApp, car, stranger).map(::canBrowse) shouldBeEqualTo listOf(true, true, false)
        listOf(phoneApp, car, stranger).map(::canSetTimer) shouldBeEqualTo listOf(true, false, false)
    }

    @Test
    fun `GIVEN an untrusted app WHEN connecting THEN it is rejected`() {
        val (callback, session) = create()

        listOf(phoneApp, car, stranger).map { callback.onConnect(session, it).isAccepted } shouldBeEqualTo listOf(true, true, false)
    }

    // Before Android 9 the system cannot name who sends a media button, so rejecting it would break headsets and the notification.
    @Test
    @Config(sdk = [27])
    fun `GIVEN an unidentified controller before Android 9 WHEN connecting THEN it keeps the player commands only`() {
        val (callback, session) = create()

        val result = callback.onConnect(session, controller("android.media.session.MediaController", trusted = false))

        result.isAccepted shouldBeEqualTo true
        result.availableSessionCommands.contains(SessionCommand.COMMAND_CODE_LIBRARY_GET_CHILDREN) shouldBeEqualTo false
    }

    @Test
    fun `GIVEN an unknown station WHEN set THEN the request fails`() {
        val (callback, session) = create(favorite("1"))
        val unknown = MediaItem.Builder().setMediaId("9").build()

        val result = callback.onSetMediaItems(session, car, listOf(unknown), C.INDEX_UNSET, C.TIME_UNSET)

        assertThrows(ExecutionException::class.java) { result.get() }
    }

    @Test
    fun `GIVEN a broken database WHEN the car browses THEN the request fails without crashing`() {
        val (callback, session) = create(favorites = flow { error("database is broken") })

        val result = callback.onGetChildren(session, car, FAVORITES_ID, 0, Int.MAX_VALUE, null)

        assertThrows(ExecutionException::class.java) { result.get() }
    }

    @Test
    fun `GIVEN a page size WHEN the car browses THEN it gets that page`() {
        val (callback, session) = create(favorite("1"), favorite("2"), favorite("3"))

        val page = callback.onGetChildren(session, car, FAVORITES_ID, 1, 2, null).get().value

        page?.map { it.mediaId } shouldBeEqualTo listOf("3")
    }

    @Test
    fun `GIVEN an SVG logo WHEN the car browses THEN the station has the generic icon`() {
        val (callback, session) = create(FavoriteStationMother.create(id = "1", faviconUrl = "https://example.com/logo.svg"))

        val stations = callback.onGetChildren(session, car, FAVORITES_ID, 0, Int.MAX_VALUE, null).get().value

        stations?.map { it.mediaMetadata.artworkUri?.scheme } shouldBeEqualTo listOf("android.resource")
    }

    @Test
    fun `GIVEN an SVG logo WHEN this app or the car plays it THEN the playing item has the generic icon`() {
        val station = favorite("1").copy(faviconUrl = "https://example.com/logo.svg")
        val (callback, session) = create(station)
        val fromPhone = RadioStationMother.create(id = "1", faviconUrl = station.faviconUrl).toMediaItem()
        val fromCar = MediaItem.Builder().setMediaId("1").build()

        val phone = callback.onAddMediaItems(session, phoneApp, listOf(fromPhone)).get()
        val inCar = callback.onSetMediaItems(session, car, listOf(fromCar), C.INDEX_UNSET, C.TIME_UNSET).get().mediaItems

        (phone + inCar).map { it.mediaMetadata.artworkUri?.scheme } shouldBeEqualTo listOf("android.resource", "android.resource")
    }

    private fun create(
        vararg stations: FavoriteStation,
        favorites: Flow<List<FavoriteStation>> = flowOf(stations.toList()),
    ): Pair<RadioLibrarySessionCallback, MediaLibrarySession> {
        val repository: FavoriteStationsRepository = mock { on { observeFavorites() } doReturn favorites }
        val sort: FavoritesSortPreferencesRepository =
            mock { on { observeSortPreference() } doReturn flowOf(FavoritesSortPreference.default) }
        val service: RadioBrowserSearchService = mock()
        val callback =
            RadioLibrarySessionCallback(
                context = context,
                library = RadioLibrary(repository, sort, service),
                scope = scope,
                sleepTimer = RadioSleepTimer(scope) {},
                logos = CarLogos(context, scope, dispatcher = Dispatchers.Unconfined, downloader = LogoDownloader(open = { throw IOException() })) {},
            )
        val created = MediaLibrarySession.Builder(context, player, callback).build()
        session = created
        return callback to created
    }

    private fun favorite(id: String) = FavoriteStationMother.create(id = id, addedAt = 100L - id.toLong())

    private fun controller(
        packageName: String,
        trusted: Boolean,
    ) = MediaSession.ControllerInfo.createTestOnlyControllerInfo(packageName, Process.myPid(), Process.myUid(), 1, 1, trusted, Bundle.EMPTY, true)
}
