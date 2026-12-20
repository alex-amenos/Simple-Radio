package com.alxnophis.simpleradio.root.ui.viewmodel

import android.annotation.SuppressLint
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alxnophis.simpleradio.core.connectivity.NetworkMonitor
import com.alxnophis.simpleradio.core.crash.CrashReportRepository
import com.alxnophis.simpleradio.root.ui.contract.RootUiState
import com.alxnophis.simpleradio.settings.data.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal class RootViewModel(
    settingsRepository: SettingsRepository,
    networkMonitor: NetworkMonitor,
    private val crashReportRepository: CrashReportRepository,
    initialState: RootUiState = RootUiState.initialState,
) : ViewModel() {
    @SuppressLint("StateInWithEagerlyStrategy")
    val uiState: StateFlow<RootUiState> =
        combine(
            settingsRepository.getSettingsFlow(),
            networkMonitor.isOnline,
            crashReportRepository.pendingReport,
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
        /*
         * Eagerly on purpose: RootActivity reads `uiState.value.isReady` for the splash screen before any UI collects the flow,
         * so with WhileSubscribed the value would stay at `initialState` and the splash would not know when to go away.
         */
            started = SharingStarted.Eagerly,
        )

    fun onCrashReportHandled() {
        viewModelScope.launch {
            crashReportRepository.discardPendingReport()
        }
    }
}
