package com.alxnophis.simpleradio.radioplayer.playback.car

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.alxnophis.simpleradio.radioplayer.data.model.RadioStationMother
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.net.HttpURLConnection
import java.net.UnknownHostException

private const val URL = "https://example.com/logo.png"

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
internal class CarLogosTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val station = RadioStationMother.create(id = "1", faviconUrl = URL)
    private var requests = 0
    private var downloaded = 0

    @Before
    fun setUp() {
        File(context.cacheDir, "station_art").deleteRecursively()
    }

    @Test
    fun `GIVEN a logo not downloaded yet WHEN asked THEN there is none until it arrives`() {
        val connection: HttpURLConnection =
            mock {
                on { responseCode } doReturn HttpURLConnection.HTTP_OK
                on { inputStream } doReturn "logo".byteInputStream()
            }
        val logos = logos { connection }

        logos.ready(station).shouldBeNull()

        downloaded shouldBeEqualTo 1
        logos.ready(station) shouldBeEqualTo StationArtProvider.uriFor(context, "1")
    }

    @Test
    fun `GIVEN a download that fails WHEN asked again THEN nothing changes and it is not retried at once`() {
        val logos = logos { throw UnknownHostException() }

        logos.ready(station).shouldBeNull()
        logos.ready(station).shouldBeNull()

        requests shouldBeEqualTo 1
        downloaded shouldBeEqualTo 0
        logos.canLoad(URL) shouldBeEqualTo false
    }

    @Test
    fun `GIVEN an SVG logo WHEN asked THEN it is not even downloaded`() {
        val logos = logos { throw UnknownHostException() }

        logos.ready(station.copy(faviconUrl = "https://example.com/logo.svg")).shouldBeNull()

        requests shouldBeEqualTo 0
    }

    private fun logos(connection: () -> HttpURLConnection) =
        CarLogos(
            context = context,
            scope = CoroutineScope(Dispatchers.Unconfined),
            downloader =
                LogoDownloader(open = {
                    requests++
                    connection()
                }),
            dispatcher = Dispatchers.Unconfined,
            onDownloaded = { downloaded++ },
        )
}
