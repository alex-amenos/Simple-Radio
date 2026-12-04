package com.alxnophis.simpleradio.search.data.mapper

import com.alxnophis.simpleradio.storage.favorites.model.FavoriteStationMother
import com.alxnophis.simpleradio.api.radiobrowser.model.RadioStationApiModelMother
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeNull
import org.junit.jupiter.api.Test

internal class SearchMappersTest {
    @Test
    fun `GIVEN api url and resolved url differ WHEN mapped THEN url and streamUrl keep their own values`() {
        val station =
            RadioStationApiModelMother
                .create(
                    url = "http://example.com/station",
                    urlResolved = "https://example.com/stream",
                ).toStationOrNull()

        station shouldBeEqualTo
            FavoriteStationMother.create(
                url = "http://example.com/station",
                streamUrl = "https://example.com/stream",
            )
    }

    @Test
    fun `GIVEN resolved url is not https WHEN mapped THEN station is dropped`() {
        RadioStationApiModelMother.create(urlResolved = "http://example.com/stream").toStationOrNull().shouldBeNull()
    }

    @Test
    fun `GIVEN an API station with every field WHEN mapped THEN every field is copied`() {
        RadioStationApiModelMother.create().toStationOrNull() shouldBeEqualTo FavoriteStationMother.create()
    }

    @Test
    fun `GIVEN an API station with surrounding spaces in the name and a non https favicon WHEN mapped THEN name is trimmed and favicon dropped`() {
        val station =
            RadioStationApiModelMother
                .create(
                    name = "  Station 1  ",
                    favicon = "http://example.com/favicon.png",
                ).toStationOrNull()

        station shouldBeEqualTo FavoriteStationMother.create(name = "Station 1", faviconUrl = null)
    }
}
