package com.alxnophis.simpleradio.root.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alxnophis.simpleradio.core.connectivity.NetworkMonitor
import com.alxnophis.simpleradio.core.crash.CrashReportStore
import com.alxnophis.simpleradio.root.ui.contract.RootUiState
import com.alxnophis.simpleradio.settings.data.repository.SettingsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal class RootViewModel(
    settingsRepository: SettingsRepository,
    networkMonitor: NetworkMonitor,
    private val crashReportStore: CrashReportStore,
    initialState: RootUiState = RootUiState.initialState,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val pendingCrashReport = MutableStateFlow<String?>(null)

    val uiState: StateFlow<RootUiState> =
        combine(
            settingsRepository.getSettingsFlow(),
            networkMonitor.isOnline,
            pendingCrashReport,
        ) { settings, isOnline, crashReport ->
            RootUiState(
                themeOption = settings.themeOption,
                isOnline = isOnline,
                isReady = true,
                pendingCrashReport = crashReport,
            )
        }.stateIn(
            scope = viewModelScope,
            initialValue = initialState,
            started = SharingStarted.Eagerly,
        )

    init {
        viewModelScope.launch(ioDispatcher) { pendingCrashReport.value = crashReportStore.read() }
    }

    fun onCrashReportHandled() {
        pendingCrashReport.value = null
        viewModelScope.launch(ioDispatcher) { crashReportStore.clear() }
    }
}
