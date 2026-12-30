package com.alxnophis.simpleradio.radioplayer.playback.car

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.alxnophis.simpleradio.radioplayer.data.model.RadioStationMother
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

private const val URL = "https://example.com/logo.png"

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
internal class CarStationLogosTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val station = RadioStationMother.create(id = "1", faviconUrl = URL)
    private val cache = mutableSetOf<String>()
    private var requests = 0
    private var downloaded = 0

    @Test
    fun `GIVEN a logo not downloaded yet WHEN asked THEN there is none until it arrives`() {
        val logos = logos(arrives = true)

        logos.ready(station).shouldBeNull()

        downloaded shouldBeEqualTo 1
        logos.ready(station) shouldBeEqualTo StationArtProvider.uriFor(context, "1")
    }

    @Test
    fun `GIVEN a download that failed WHEN asked again in the same launch THEN it is not tried again`() {
        val failed = mutableSetOf<String>()
        val logos = logos(arrives = false, failed = failed)

        logos.ready(station).shouldBeNull()
        logos.ready(station).shouldBeNull()
        logos(arrives = true, failed = failed).ready(station).shouldBeNull()

        requests shouldBeEqualTo 1
        downloaded shouldBeEqualTo 0
        logos.canLoad(URL) shouldBeEqualTo false
    }

    @Test
    fun `GIVEN a logo the car cannot use WHEN asked THEN it is not even downloaded`() {
        val logos = logos(arrives = true)

        logos.ready(station.copy(faviconUrl = "https://example.com/logo.svg")).shouldBeNull()
        logos.ready(station.copy(faviconUrl = "http://example.com/logo.png")).shouldBeNull()

        requests shouldBeEqualTo 0
    }

    private fun logos(
        arrives: Boolean,
        failed: MutableSet<String> = mutableSetOf(),
    ) = CarStationLogos(
        context = context,
        scope = CoroutineScope(Dispatchers.Unconfined),
        download = { url ->
            requests++
            if (arrives) cache.add(url)
            arrives
        },
        cached = { url -> File(url).takeIf { url in cache } },
        failed = failed,
        onDownloaded = { downloaded++ },
    )
}
