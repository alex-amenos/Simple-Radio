package com.alxnophis.simpleradio.core.crash

import android.content.Context

/** Entry point to start saving crashes. Call [install] as early as possible in `Application.onCreate`. */
object CrashReporter {
    fun install(context: Context) {
        val application = context.applicationContext
        install(CrashReportStore.from(application), CrashEnvironment.from(application))
    }

    internal fun install(
        store: CrashReportStore,
        environment: CrashEnvironment,
    ) {
        val current = Thread.getDefaultUncaughtExceptionHandler()
        // Installing twice must not chain the handler to itself and write every crash twice.
        if (current is CrashReportingExceptionHandler) return
        Thread.setDefaultUncaughtExceptionHandler(CrashReportingExceptionHandler(store, environment, current))
    }
}
