package com.alxnophis.simpleradio.api.interceptor

import com.alxnophis.simpleradio.api.exception.NoConnectivityException
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.mock
import java.io.IOException

internal class MirrorFallbackInterceptorTest {
    private val interceptor = MirrorFallbackInterceptor(fallbackHosts = listOf("nl1.example.org", "at1.example.org"))
    private val request = Request.Builder().url("https://de1.example.org/json/countries").build()

    @Test
    fun `GIVEN the first host answers WHEN intercepted THEN only that host is called`() {
        val hosts = mutableListOf<String>()

        val result = interceptor.intercept(chain(hosts) { response(it, 200) })

        result.code shouldBeEqualTo 200
        hosts shouldBeEqualTo listOf("de1.example.org")
    }

    @Test
    fun `GIVEN the first host fails with an IOException WHEN intercepted THEN the next mirror answers`() {
        val hosts = mutableListOf<String>()

        val result =
            interceptor.intercept(
                chain(hosts) { request -> if (request.url.host == "de1.example.org") throw IOException("down") else response(request, 200) },
            )

        result.code shouldBeEqualTo 200
        hosts shouldBeEqualTo listOf("de1.example.org", "nl1.example.org")
    }

    @Test
    fun `GIVEN the first host answers a server error WHEN intercepted THEN the next mirror answers`() {
        val hosts = mutableListOf<String>()

        val result =
            interceptor.intercept(
                chain(hosts) { request -> response(request, if (request.url.host == "de1.example.org") 503 else 200) },
            )

        result.code shouldBeEqualTo 200
        hosts shouldBeEqualTo listOf("de1.example.org", "nl1.example.org")
    }

    @Test
    fun `GIVEN every host fails WHEN intercepted THEN the last failure is thrown`() {
        val hosts = mutableListOf<String>()

        assertThrows<IOException> { interceptor.intercept(chain(hosts) { throw IOException("down") }) }

        hosts shouldBeEqualTo listOf("de1.example.org", "nl1.example.org", "at1.example.org")
    }

    @Test
    fun `GIVEN no connectivity WHEN intercepted THEN no other mirror is tried`() {
        val hosts = mutableListOf<String>()

        assertThrows<NoConnectivityException> { interceptor.intercept(chain(hosts) { throw NoConnectivityException() }) }

        hosts shouldBeEqualTo listOf("de1.example.org")
    }

    @Test
    fun `GIVEN a client error WHEN intercepted THEN it is returned without trying other mirrors`() {
        val hosts = mutableListOf<String>()

        val result = interceptor.intercept(chain(hosts) { response(it, 404) })

        result.code shouldBeEqualTo 404
        hosts shouldBeEqualTo listOf("de1.example.org")
    }

    private fun chain(
        hosts: MutableList<String>,
        answer: (Request) -> Response,
    ): Interceptor.Chain =
        mock {
            on { request() } doAnswer { request }
            on { proceed(any()) } doAnswer { invocation ->
                val sent = invocation.getArgument<Request>(0)
                hosts += sent.url.host
                answer(sent)
            }
        }

    private fun response(
        request: Request,
        code: Int,
    ): Response =
        Response
            .Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("test")
            .build()
}
