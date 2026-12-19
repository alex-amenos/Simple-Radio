package com.alxnophis.simpleradio.api.interceptor

import com.alxnophis.simpleradio.api.exception.NoConnectivityException
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/**
 * Retries a failed request against the other Radio Browser mirrors.
 *
 * The project lists several mirrors and says any of them may go down, so one hardcoded host would make Search and the country list fail
 * for everybody during an outage. The request host is tried first, then each of [fallbackHosts]. A missing connection is not retried
 * (the next mirror would fail the same way), and neither are client errors.
 */
internal class MirrorFallbackInterceptor(
    private val fallbackHosts: List<String>,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val hosts = listOf(original.url.host) + fallbackHosts.filter { it != original.url.host }
        var lastFailure: IOException? = null
        hosts.forEachIndexed { index, host ->
            val isLast = index == hosts.lastIndex
            val request =
                original
                    .newBuilder()
                    .url(
                        original.url
                            .newBuilder()
                            .host(host)
                            .build(),
                    ).build()
            try {
                val response = chain.proceed(request)
                if (response.code < SERVER_ERROR_MIN || isLast) return response
                response.close()
            } catch (exception: NoConnectivityException) {
                throw exception
            } catch (exception: IOException) {
                lastFailure = exception
                if (isLast) throw exception
            }
        }
        throw lastFailure ?: IOException("No Radio Browser mirror answered")
    }

    private companion object {
        const val SERVER_ERROR_MIN = 500
    }
}
