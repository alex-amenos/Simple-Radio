package com.alxnophis.simpleradio.core.base.application

import android.annotation.SuppressLint
import android.app.Application
import android.app.NotificationManager
import android.os.StrictMode
import com.alxnophis.simpleradio.core.BuildConfig
import com.alxnophis.simpleradio.core.base.provider.NotificationChannelProvider
import com.alxnophis.simpleradio.core.di.KoinLogger
import com.alxnophis.simpleradio.core.di.coreModules
import com.alxnophis.simpleradio.core.extensions.isDebugBuildType
import com.alxnophis.simpleradio.core.ui.theme.AppNightModeManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.logger.Level
import org.koin.core.module.Module
import timber.log.Timber

open class BaseApp(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : Application() {
    override fun onCreate() {
        super.onCreate()
        // StrictMode comes first so the synchronous SharedPreferences read in applySaved is visible in debug builds.
        initStrictMode()
        AppNightModeManager.applySaved(this)
        initKoin()
        initLogger()
        initNotificationChannels()
    }

    protected open fun getFeatureModules(): List<Module> = emptyList()

    protected open fun getCoreModules(): List<Module> = coreModules

    private fun initKoin() {
        startKoin {
            androidContext(this@BaseApp)
            if (BuildConfig.DEBUG) {
                logger(KoinLogger(Level.ERROR))
            }
            modules(
                getCoreModules() + getFeatureModules(),
            )
        }
    }

    private fun initLogger() {
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
    }

    // Fire-and-forget work owned by the Application, which lives as long as the process.
    @SuppressLint("InlineCoroutineScope")
    protected open fun initNotificationChannels() {
        CoroutineScope(SupervisorJob() + ioDispatcher).launch {
            createNotificationChannels()
        }
    }

    protected open fun createNotificationChannels() {
        NotificationChannelProvider(this).apply {
            createNotificationChannel(
                channelId = NotificationChannelProvider.DEFAULT_NOTIFICATION_CHANNEL_ID,
                channelName = NotificationChannelProvider.DEFAULT_NOTIFICATION_CHANNEL_NAME,
                notificationImportance = NotificationManager.IMPORTANCE_HIGH,
            )
        }
    }

    private fun initStrictMode() {
        if (isDebugBuildType()) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy
                    .Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .detectNetwork() // or .detectAll() for all detectable problems
                    .penaltyLog()
                    .build(),
            )
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy
                    .Builder()
                    .detectLeakedSqlLiteObjects()
                    .detectLeakedClosableObjects()
                    .penaltyLog()
//                .penaltyDeath()
                    .build(),
            )
        }
    }
}
