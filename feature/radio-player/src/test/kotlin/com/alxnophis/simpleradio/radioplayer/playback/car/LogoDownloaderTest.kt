package com.alxnophis.simpleradio.radioplayer.playback.car

import org.amshove.kluent.shouldBeEqualTo
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.UnknownHostException

private const val URL = "https://example.com/logo.png"

internal class LogoDownloaderTest {
    @get:Rule
    val folder = TemporaryFolder()

    private var now = 0L
    private var requests = 0

    @Test
    fun `GIVEN a logo WHEN fetched THEN it is stored`() {
        val target = target()

        downloader { respond(body = "logo".byteInputStream()) }.fetch(URL, target)

        target.readText() shouldBeEqualTo "logo"
    }

    @Test
    fun `GIVEN a server that trickles bytes WHEN fetched THEN it gives up at the deadline`() {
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
        val target = target()

        assertThrows(FileNotFoundException::class.java) { downloader { respond(body = trickle) }.fetch(URL, target) }

        now shouldBeEqualTo 11_000L
        target.exists() shouldBeEqualTo false
    }

    @Test
    fun `GIVEN a logo over the size limit WHEN fetched THEN nothing is stored`() {
        val target = target()

        assertThrows(FileNotFoundException::class.java) {
            downloader { respond(body = ByteArrayInputStream(ByteArray(2 * 1024 * 1024 + 1))) }.fetch(URL, target)
        }

        target.exists() shouldBeEqualTo false
    }

    @Test
    fun `GIVEN no network WHEN fetched again THEN it is retried after a short while`() {
        val downloader = downloader { throw UnknownHostException() }

        fetchAt(downloader, 0L)
        fetchAt(downloader, 29_000L)
        requests shouldBeEqualTo 1

        fetchAt(downloader, 30_000L)
        requests shouldBeEqualTo 2
    }

    @Test
    fun `GIVEN a missing logo WHEN fetched again THEN it waits several minutes`() {
        val downloader = downloader { respond(code = HttpURLConnection.HTTP_NOT_FOUND) }

        fetchAt(downloader, 0L)
        fetchAt(downloader, 299_000L)
        requests shouldBeEqualTo 1

        fetchAt(downloader, 300_000L)
        requests shouldBeEqualTo 2
    }

    private fun fetchAt(
        downloader: LogoDownloader,
        time: Long,
    ) {
        now = time
        assertThrows(FileNotFoundException::class.java) { downloader.fetch(URL, target()) }
    }

    private fun downloader(connection: () -> HttpURLConnection) =
        LogoDownloader(
            open = {
                requests++
                connection()
            },
            now = { now },
        )

    private fun respond(
        code: Int = HttpURLConnection.HTTP_OK,
        body: InputStream = "".byteInputStream(),
    ): HttpURLConnection =
        mock {
            on { responseCode } doReturn code
            on { inputStream } doReturn body
        }

    private fun target() = File(folder.root, "logo")
}
