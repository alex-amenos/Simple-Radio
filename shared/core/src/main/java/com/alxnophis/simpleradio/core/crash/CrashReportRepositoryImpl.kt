package com.alxnophis.simpleradio.core.crash

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Owns the pending report: it is read from disk once, on the first observation, and the mutex makes sure a discard that
 * arrives before (or while) the report loads can never be overwritten by that load.
 */
internal class CrashReportRepositoryImpl(
    private val store: CrashReportStore,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : CrashReportRepository {
    private val mutex = Mutex()
    private val report = MutableStateFlow<String?>(null)
    private var isLoaded = false

    override val pendingReport: Flow<String?> = report.onStart { load() }

    override suspend fun discardPendingReport() {
        mutex.withLock {
            // State first, so the dialog closes at once; the file delete follows.
            report.value = null
            isLoaded = true
            withContext(ioDispatcher) { store.clear() }
        }
    }

    private suspend fun load() {
        mutex.withLock {
            if (!isLoaded) {
                report.value = withContext(ioDispatcher) { store.read() }
                isLoaded = true
            }
        }
    }
}
