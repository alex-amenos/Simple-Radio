package com.alxnophis.simpleradio.api.interceptor

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.alxnophis.simpleradio.api.exception.NoConnectivityException
import okhttp3.CacheControl
import okhttp3.Interceptor
import okhttp3.Response

/**
 * OkHttp interceptor that checks network availability before executing requests.
 *
 * This interceptor prevents unnecessary network calls when there's no internet connection,
 * failing fast with a [NoConnectivityException] instead of waiting for a timeout.
 *
 * Benefits:
 * - Faster failure feedback to users (no timeout wait)
 * - Better error messaging (distinguish "no internet" from "server error")
 * - Reduced battery consumption (avoids doomed-to-fail connection attempts)
 * - Clearer error handling in the data layer
 *
 * Usage:
 * ```
 * val okHttpClient = OkHttpClient.Builder()
 *     .addInterceptor(NetworkStatusInterceptor(context))
 *     .build()
 * ```
 *
 * @param context Android context for accessing ConnectivityManager
 *
 * @throws NoConnectivityException when no network is available
 */
internal class NetworkStatusInterceptor(
    private val context: Context,
) : Interceptor {
    private val connectivityManager: ConnectivityManager by lazy {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (!isNetworkAvailable()) {
            if (request.url.encodedPath.trimEnd('/') == "/json/countries") {
                val offlineRequest =
                    request
                        .newBuilder()
                        .cacheControl(CacheControl.FORCE_CACHE)
                        .build()
                val response = chain.proceed(offlineRequest)
                if (response.isSuccessful) {
                    return response
                }
                response.close()
            }
            throw NoConnectivityException()
        }
        return chain.proceed(request)
    }

    /**
     * Checks if network connectivity is available.
     *
     * - Uses NetworkCapabilities to check for internet capability
     * - Supports all transport types (WIFI, CELLULAR, ETHERNET, VPN, etc.)
     * - Does not require network validation to support VPN kill-switch scenarios
     *   where the VPN may block all traffic when disconnected
     * - This is deliberately looser than the offline banner (`ConnectivityNetworkMonitor`), which requires validation; see ADR 0003
     *
     * @return true if network has internet capability and a valid transport, false otherwise
     */
    private fun isNetworkAvailable(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        val hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val hasTransport =
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)

        return hasInternet && hasTransport
    }
}
