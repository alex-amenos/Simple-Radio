package com.alxnophis.simpleradio.radioplayer.playback.car

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
internal class CarErrorBannerTest {
    private val shown = mutableListOf<String?>()

    @Test
    fun `GIVEN an error WHEN shown THEN it stays for a while and then goes away`() =
        runTest {
            CarErrorBanner(this) { shown += it?.message }.show("No connection")

            advanceTimeBy(7_000)
            shown shouldBeEqualTo listOf<String?>("No connection")

            advanceTimeBy(2_000)
            shown shouldBeEqualTo listOf("No connection", null)
        }

    @Test
    fun `GIVEN an error on screen WHEN dismissed THEN it goes away once`() =
        runTest {
            val banner = CarErrorBanner(this) { shown += it?.message }
            banner.show("Station not found")

            banner.dismiss()
            advanceTimeBy(20_000)

            shown shouldBeEqualTo listOf("Station not found", null)
        }
}
