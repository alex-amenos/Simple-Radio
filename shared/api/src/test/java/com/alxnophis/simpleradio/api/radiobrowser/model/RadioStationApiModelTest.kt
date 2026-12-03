package com.alxnophis.simpleradio.api.radiobrowser.model

import kotlinx.serialization.json.Json
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeNull
import org.junit.jupiter.api.Test

internal class RadioStationApiModelTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `GIVEN zero or one flags WHEN decoded THEN one maps to true and zero maps to false`() {
        val station = json.decodeFromString<RadioStationApiModel>(stationJson("\"hls\": 1, \"lastcheckok\": 0, \"ssl_error\": 1"))

        station.hls shouldBeEqualTo true
        station.lastCheckOk shouldBeEqualTo false
        station.sslError shouldBeEqualTo true
    }

    @Test
    fun `GIVEN missing flags WHEN decoded THEN they are null`() {
        val station = json.decodeFromString<RadioStationApiModel>(stationJson())

        station.hls.shouldBeNull()
        station.lastCheckOk.shouldBeNull()
        station.sslError.shouldBeNull()
    }

    private fun stationJson(extra: String = "") = """{"stationuuid": "1", "name": "Station"${if (extra.isEmpty()) "" else ", $extra"}}"""
}
