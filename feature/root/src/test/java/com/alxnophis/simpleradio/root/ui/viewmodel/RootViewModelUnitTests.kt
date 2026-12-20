package com.alxnophis.simpleradio.root.ui.viewmodel

import app.cash.turbine.test
import com.alxnophis.simpleradio.core.connectivity.NetworkMonitor
import com.alxnophis.simpleradio.core.crash.CrashReportRepository
import com.alxnophis.simpleradio.root.ui.contract.RootUiState
import com.alxnophis.simpleradio.settings.data.model.SettingsPreferences
import com.alxnophis.simpleradio.settings.data.model.SettingsPreferences.ThemeOptions
import com.alxnophis.simpleradio.settings.data.repository.SettingsRepository
import com.alxnophis.simpleradio.testing.base.BaseUnitTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeNull
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.kotlin.reset
import org.mockito.kotlin.whenever
import kotlin.time.Duration.Companion.seconds

@ExperimentalCoroutinesApi
private class RootViewModelUnitTests : BaseUnitTest() {
    private val settingsRepositoryMock: SettingsRepository = mock()
    private val networkMonitorMock: NetworkMonitor = mock()
    private val crashReports = FakeCrashReportRepository()

    private fun createViewModel(): RootViewModel =
        RootViewModel(
            settingsRepository = settingsRepositoryMock,
            networkMonitor = networkMonitorMock,
            crashReportRepository = crashReports,
        )

    override fun beforeEachCompleted() {
        reset(settingsRepositoryMock, networkMonitorMock)
        whenever(settingsRepositoryMock.getSettingsFlow()).thenReturn(flowOf(SettingsPreferences.default))
        whenever(networkMonitorMock.isOnline).thenReturn(flowOf(true))
    }

    @Test
    fun `GIVEN default settings and online network WHEN initialize viewmodel THEN assert default UiState`() {
        runTest {
            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem() shouldBeEqualTo RootUiState.initialState
                runCurrent()
                awaitItem() shouldBeEqualTo RootUiState.initialState.copy(themeOption = ThemeOptions.SYSTEM, isOnline = true, isReady = true)
                expectNoEvents()
            }
        }
    }

    @Test
    fun `GIVEN dark theme preferences WHEN initialize viewmodel THEN assert UiState emits dark theme`() {
        runTest {
            val darkSettings = SettingsPreferences.default.copy(themeOption = ThemeOptions.DARK)
            whenever(settingsRepositoryMock.getSettingsFlow()).thenReturn(flowOf(darkSettings))

            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem() shouldBeEqualTo RootUiState.initialState
                runCurrent()
                awaitItem() shouldBeEqualTo RootUiState.initialState.copy(themeOption = ThemeOptions.DARK, isOnline = true, isReady = true)
                expectNoEvents()
            }
        }
    }

    @Test
    fun `GIVEN offline network WHEN initialize viewmodel THEN assert UiState emits offline`() {
        runTest {
            whenever(networkMonitorMock.isOnline).thenReturn(flowOf(false))

            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem() shouldBeEqualTo RootUiState.initialState
                runCurrent()
                awaitItem() shouldBeEqualTo RootUiState.initialState.copy(themeOption = ThemeOptions.SYSTEM, isOnline = false, isReady = true)
                expectNoEvents()
            }
        }
    }

    @Test
    fun `GIVEN dynamic theme and network updates WHEN observing flows THEN assert UiState emits each change`() {
        runTest {
            val settingsFlow = MutableSharedFlow<SettingsPreferences>()
            val networkFlow = MutableSharedFlow<Boolean>()
            whenever(settingsRepositoryMock.getSettingsFlow()).thenReturn(settingsFlow)
            whenever(networkMonitorMock.isOnline).thenReturn(networkFlow)

            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem() shouldBeEqualTo RootUiState.initialState

                runCurrent()
                settingsFlow.emit(SettingsPreferences.default.copy(themeOption = ThemeOptions.LIGHT))
                networkFlow.emit(true)
                runCurrent()
                awaitItem() shouldBeEqualTo RootUiState.initialState.copy(themeOption = ThemeOptions.LIGHT, isOnline = true, isReady = true)

                networkFlow.emit(false)
                runCurrent()
                awaitItem() shouldBeEqualTo RootUiState.initialState.copy(themeOption = ThemeOptions.LIGHT, isOnline = false, isReady = true)

                networkFlow.emit(true)
                runCurrent()
                awaitItem() shouldBeEqualTo RootUiState.initialState.copy(themeOption = ThemeOptions.LIGHT, isOnline = true, isReady = true)

                expectNoEvents()
            }
        }
    }

    @Test
    fun `GIVEN updated state WHEN unsubscribed for longer than 10 seconds and resubscribing THEN assert last state is retained`() {
        runTest {
            val settingsFlow = MutableSharedFlow<SettingsPreferences>()
            val networkFlow = MutableSharedFlow<Boolean>()
            whenever(settingsRepositoryMock.getSettingsFlow()).thenReturn(settingsFlow)
            whenever(networkMonitorMock.isOnline).thenReturn(networkFlow)

            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem() shouldBeEqualTo RootUiState.initialState

                runCurrent()
                settingsFlow.emit(SettingsPreferences.default.copy(themeOption = ThemeOptions.DARK))
                networkFlow.emit(false)
                runCurrent()
                awaitItem() shouldBeEqualTo RootUiState.initialState.copy(themeOption = ThemeOptions.DARK, isOnline = false, isReady = true)
            }

            advanceTimeBy(15.seconds)
            runCurrent()

            viewModel.uiState.test {
                awaitItem() shouldBeEqualTo RootUiState.initialState.copy(themeOption = ThemeOptions.DARK, isOnline = false, isReady = true)
                expectNoEvents()
            }
        }
    }

    @Test
    fun `GIVEN a saved crash report WHEN initialize viewmodel THEN UiState emits the report as pendingCrashReport`() {
        runTest {
            crashReports.report.value = "boom"

            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem() shouldBeEqualTo RootUiState.initialState
                runCurrent()
                expectMostRecentItem().pendingCrashReport shouldBeEqualTo "boom"
            }
        }
    }

    @Test
    fun `GIVEN no saved report WHEN initialize viewmodel THEN pendingCrashReport stays null`() {
        runTest {
            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem() shouldBeEqualTo RootUiState.initialState
                runCurrent()
                expectMostRecentItem().pendingCrashReport.shouldBeNull()
            }
        }
    }

    @Test
    fun `GIVEN a pending report WHEN onCrashReportHandled THEN UiState emits null and the store is empty`() {
        runTest {
            crashReports.report.value = "boom"
            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem() shouldBeEqualTo RootUiState.initialState
                runCurrent()
                expectMostRecentItem().pendingCrashReport shouldBeEqualTo "boom"

                viewModel.onCrashReportHandled()
                runCurrent()

                expectMostRecentItem().pendingCrashReport.shouldBeNull()
                crashReports.discardCount shouldBeEqualTo 1
            }
        }
    }

    @Test
    fun `GIVEN a pending report WHEN the settings or network flows emit THEN the report is still pending`() {
        runTest {
            crashReports.report.value = "boom"
            val settingsFlow = MutableSharedFlow<SettingsPreferences>()
            val networkFlow = MutableSharedFlow<Boolean>()
            whenever(settingsRepositoryMock.getSettingsFlow()).thenReturn(settingsFlow)
            whenever(networkMonitorMock.isOnline).thenReturn(networkFlow)
            val viewModel = createViewModel()

            viewModel.uiState.test {
                awaitItem() shouldBeEqualTo RootUiState.initialState
                runCurrent()
                settingsFlow.emit(SettingsPreferences.default.copy(themeOption = ThemeOptions.DARK))
                networkFlow.emit(true)
                runCurrent()
                expectMostRecentItem().pendingCrashReport shouldBeEqualTo "boom"

                networkFlow.emit(false)
                runCurrent()
                expectMostRecentItem().pendingCrashReport shouldBeEqualTo "boom"
            }
        }
    }
}

private class FakeCrashReportRepository : CrashReportRepository {
    val report = MutableStateFlow<String?>(null)
    var discardCount = 0
        private set

    override val pendingReport: Flow<String?> = report

    override suspend fun discardPendingReport() {
        discardCount++
        report.value = null
    }
}
