package com.alxnophis.simpleradio.root.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alxnophis.simpleradio.core.crash.CrashReport
import com.alxnophis.simpleradio.core.crash.CrashReportStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Holds the crash saved by the previous run, if any, until the user sends it, discards it or leaves it for later. */
internal class CrashReportViewModel(
    private val store: CrashReportStore,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val _report = MutableStateFlow<CrashReport?>(null)
    val report: StateFlow<CrashReport?> = _report.asStateFlow()

    init {
        viewModelScope.launch {
            _report.value = withContext(ioDispatcher) { store.latest() }
        }
    }

    /** Hides the dialog now and keeps the report, so it is offered again the next time the app opens. */
    fun postpone() {
        _report.value = null
    }

    /** Removes the report: the user threw it away, or it is already in their email or issue draft. */
    fun remove() {
        val current = _report.value ?: return
        _report.value = null
        viewModelScope.launch {
            withContext(ioDispatcher) { store.delete(current.id) }
        }
    }
}
