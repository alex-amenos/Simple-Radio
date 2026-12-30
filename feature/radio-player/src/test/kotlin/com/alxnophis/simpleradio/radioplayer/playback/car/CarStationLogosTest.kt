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
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.UnknownHostException

private const val URL = "https://example.com/logo.png"

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
internal class CarStationLogosTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val station = RadioStationMother.create(id = "1", faviconUrl = URL)
    private var now = 0L
    private var requests = 0
    private var downloaded = 0

    @Before
    fun setUp() {
        File(context.cacheDir, "station_art").deleteRecursively()
    }

    @Test
    fun `GIVEN a logo not downloaded yet WHEN asked THEN there is none until it arrives`() {
        val logos = logos { respond(body = "logo".byteInputStream()) }

        logos.ready(station).shouldBeNull()

        downloaded shouldBeEqualTo 1
        logoFile(context, URL).readText() shouldBeEqualTo "logo"
        logos.ready(station) shouldBeEqualTo StationArtProvider.uriFor(context, "1")
    }

    @Test
    fun `GIVEN a download that fails WHEN asked again THEN it is only retried after a minute`() {
        val logos = logos { throw UnknownHostException() }

        logos.ready(station).shouldBeNull()
        now = 59_000L
        logos.ready(station).shouldBeNull()

        requests shouldBeEqualTo 1
        downloaded shouldBeEqualTo 0
        logos.canLoad(URL) shouldBeEqualTo false

        now = 60_000L
        logos.ready(station)

        requests shouldBeEqualTo 2
    }

    @Test
    fun `GIVEN a server error WHEN asked THEN nothing is stored`() {
        logos { respond(code = HttpURLConnection.HTTP_NOT_FOUND) }.ready(station)

        logoFile(context, URL).exists() shouldBeEqualTo false
    }

    @Test
    fun `GIVEN a logo over the size limit WHEN asked THEN nothing is stored`() {
        logos { respond(body = ByteArrayInputStream(ByteArray(2 * 1024 * 1024 + 1))) }.ready(station)

        logoFile(context, URL).exists() shouldBeEqualTo false
    }

    @Test
    fun `GIVEN a server that trickles bytes WHEN asked THEN it gives up at the deadline`() {
        val trickle =
            object : InputStream() {
                override fun read(): Int = 1

                override fun read(
                    buffer: ByteArray,
                    offset: Int,
                    length: Int,
                ): Int {
                    now += 1_000
                    return 1
                }
            }

        logos { respond(body = trickle) }.ready(station)

        now shouldBeEqualTo 11_000L
        logoFile(context, URL).exists() shouldBeEqualTo false
    }

    @Test
    fun `GIVEN an SVG logo WHEN asked THEN it is not even downloaded`() {
        val logos = logos { throw UnknownHostException() }

        logos.ready(station.copy(faviconUrl = "https://example.com/logo.svg")).shouldBeNull()

        requests shouldBeEqualTo 0
    }

    private fun logos(connection: () -> HttpURLConnection) =
        CarStationLogos(
            context = context,
            scope = CoroutineScope(Dispatchers.Unconfined),
            dispatcher = Dispatchers.Unconfined,
            open = {
                requests++
                connection()
            },
            now = { now },
            onDownloaded = { downloaded++ },
        )

    private fun respond(
        code: Int = HttpURLConnection.HTTP_OK,
        body: InputStream = "".byteInputStream(),
    ): HttpURLConnection =
        mock {
            on { responseCode } doReturn code
            on { inputStream } doReturn body
        }
}
