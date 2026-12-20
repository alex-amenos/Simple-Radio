package com.alxnophis.simpleradio.core.crash

import java.util.concurrent.atomic.AtomicBoolean

/**
 * Writes the crash to the [CrashReportStore] and then hands it to the handler that was installed before, so the system
 * still logs it, shows its dialog and kills the process as usual.
 *
 * Nothing is sent from here: the report only leaves the device when the user chooses to send it.
 */
internal class CrashReportingExceptionHandler(
    private val store: CrashReportStore,
    private val environment: CrashEnvironment,
    private val previous: Thread.UncaughtExceptionHandler?,
    private val clock: () -> Long = System::currentTimeMillis,
) : Thread.UncaughtExceptionHandler {
    private val handling = AtomicBoolean(false)

    override fun uncaughtException(
        thread: Thread,
        throwable: Throwable,
    ) {
        // If saving the report crashes too, the second crash goes straight to the previous handler.
        if (handling.compareAndSet(false, true)) {
            try {
                val timestamp = clock()
                store.save(CrashReportFormatter.format(environment, thread.name, throwable, timestamp), timestamp)
            } catch (_: Throwable) {
                // Nothing to do: the original crash is the one that matters.
            }
        }
        previous?.uncaughtException(thread, throwable)
    }
}
