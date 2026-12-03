package com.alxnophis.simpleradio.search.data.mapper

import com.alxnophis.simpleradio.api.radiobrowser.model.RadioStationApiModel
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeNull
import org.junit.jupiter.api.Test

internal class SearchMappersTest {
    @Test
    fun `GIVEN api url and resolved url differ WHEN mapped THEN url and streamUrl keep their own values`() {
        val station =
            apiStation(
                url = "http://example.com/station",
                urlResolved = "https://example.com/stream",
            ).toStationOrNull()

        station?.url shouldBeEqualTo "http://example.com/station"
        station?.streamUrl shouldBeEqualTo "https://example.com/stream"
    }

    @Test
    fun `GIVEN resolved url is not https WHEN mapped THEN station is dropped`() {
        apiStation(urlResolved = "http://example.com/stream").toStationOrNull().shouldBeNull()
    }

    @Test
    fun `GIVEN api fields are set WHEN mapped THEN every field is copied`() {
        val station = apiStation(url = "https://example.com/home", votes = 42, hls = true).toStationOrNull()

        station?.votes shouldBeEqualTo 42
        station?.hls shouldBeEqualTo true
        station?.homepage shouldBeEqualTo "https://example.com"
    }

    private fun apiStation(
        url: String? = null,
        urlResolved: String? = "https://example.com/stream",
        votes: Int? = null,
        hls: Boolean? = null,
    ) = RadioStationApiModel(
        stationUuid = "1",
        name = "Station",
        url = url,
        urlResolved = urlResolved,
        homepage = "https://example.com",
        votes = votes,
        hls = hls,
    )
}
