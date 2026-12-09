package com.alxnophis.simpleradio.core.di

import com.alxnophis.simpleradio.core.connectivity.ConnectivityNetworkMonitor
import com.alxnophis.simpleradio.core.connectivity.NetworkMonitor
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

val coreModule: Module =
    module {
        single<NetworkMonitor> { ConnectivityNetworkMonitor(androidContext()) }
    }
