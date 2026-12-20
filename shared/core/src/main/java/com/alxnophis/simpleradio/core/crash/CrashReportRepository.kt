package com.alxnophis.simpleradio.core.crash

import kotlinx.coroutines.flow.Flow

interface CrashReportRepository {
    /** Emits the report left by the last crash, or null when there is none or it was discarded. */
    val pendingReport: Flow<String?>

    suspend fun discardPendingReport()
}
