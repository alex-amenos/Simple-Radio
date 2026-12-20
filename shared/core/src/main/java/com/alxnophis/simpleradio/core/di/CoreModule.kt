package com.alxnophis.simpleradio.core.di

import com.alxnophis.simpleradio.core.base.crypto.DataCipher
import com.alxnophis.simpleradio.core.base.crypto.DataCipherProvider
import com.alxnophis.simpleradio.core.connectivity.ConnectivityNetworkMonitor
import com.alxnophis.simpleradio.core.connectivity.NetworkMonitor
import com.alxnophis.simpleradio.core.crash.CrashReportSender
import com.alxnophis.simpleradio.core.crash.CrashReportStore
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

val coreModule: Module =
    module {
        single<DataCipher> { DataCipherProvider.get(androidContext()) }
        single<NetworkMonitor> { ConnectivityNetworkMonitor(androidContext()) }
        single { CrashReportStore.from(androidContext()) }
        factory { CrashReportSender(androidContext()) }
    }
