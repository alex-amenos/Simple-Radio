package com.alxnophis.simpleradio.settings.viewmodel

import app.cash.turbine.test
import arrow.core.right
import com.alxnophis.simpleradio.settings.data.model.SettingsPreferences
import com.alxnophis.simpleradio.settings.data.model.SettingsPreferencesMother
import com.alxnophis.simpleradio.settings.data.repository.SettingsRepository
import com.alxnophis.simpleradio.settings.ui.contract.SettingsUiEvent
import com.alxnophis.simpleradio.settings.ui.contract.SettingsUiState
import com.alxnophis.simpleradio.settings.ui.contract.Theme
import com.alxnophis.simpleradio.settings.ui.viewmodel.SettingsViewModel
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortCriterion
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortDirection
import com.alxnophis.simpleradio.storage.favorites.preferences.FavoritesSortPreference
import com.alxnophis.simpleradio.storage.favorites.repository.FavoritesSortPreferencesRepository
import com.alxnophis.simpleradio.testing.base.BaseUnitTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import kotlin.time.Duration.Companion.seconds

@ExperimentalCoroutinesApi
private class SettingsViewModelUnitTests : BaseUnitTest() {
    private val settingsRepositoryMock: SettingsRepository = mock()
    private val favoritesSortRepositoryMock: FavoritesSortPreferencesRepository = mock()

    init {
        whenever(favoritesSortRepositoryMock.observeSortPreference()).thenReturn(flowOf(FavoritesSortPreference.default))
    }

    @Test
    fun `GIVEN a user requests settings WHEN initialize viewmodel THEN assert UiState updates`() {
        runTest {
            val settingsPreferencesFlow =
                flowOf(
                    SettingsPreferencesMother.create(
                        themeOption = SettingsPreferences.ThemeOptions.DARK,
                        defaultCountryCode = "ES",
                    ),
                )
            whenever(settingsRepositoryMock.getSettingsFlow()).thenReturn(settingsPreferencesFlow)

            val viewModel = settingsViewModelMother()

            viewModel.uiState.test {
                awaitItem() shouldBeEqualTo SettingsUiState.initialState
                awaitItem() shouldBeEqualTo
                    SettingsUiState(
                        themeOption = Theme.DARK,
                        defaultCountryCode = "ES",
                    )
            }

            verify(settingsRepositoryMock).getSettingsFlow()
        }
    }

    @Test
    fun `GIVEN a user updates theme option WHEN SetTheme event THEN assert state change`() {
        runTest {
            val viewModel = settingsViewModelMother()
            val settingsPreferencesFlow = flowOf(SettingsPreferencesMother.create())
            whenever(settingsRepositoryMock.getSettingsFlow()).thenReturn(settingsPreferencesFlow)
            whenever(settingsRepositoryMock.updateThemeOption(SettingsPreferences.ThemeOptions.DARK)).thenReturn(Unit.right())

            viewModel.handleEvent(SettingsUiEvent.SetTheme(Theme.DARK))
            runCurrent()

            verify(settingsRepositoryMock).updateThemeOption(SettingsPreferences.ThemeOptions.DARK)
        }
    }

    @Test
    fun `GIVEN a user updates default country WHEN SetDefaultCountry event THEN assert repository updated`() {
        runTest {
            val viewModel = settingsViewModelMother()
            whenever(settingsRepositoryMock.updateDefaultCountry("ES", "Spain")).thenReturn(Unit.right())

            viewModel.handleEvent(SettingsUiEvent.SetDefaultCountry("ES", "Spain"))
            runCurrent()

            verify(settingsRepositoryMock).updateDefaultCountry("ES", "Spain")
        }
    }

    @Test
    fun `GIVEN dynamic theme updates WHEN observing flows THEN assert UiState emits each change`() {
        runTest {
            val settingsFlow = MutableSharedFlow<SettingsPreferences>()
            whenever(settingsRepositoryMock.getSettingsFlow()).thenReturn(settingsFlow)

            val viewModel = settingsViewModelMother()

            viewModel.uiState.test {
                awaitItem() shouldBeEqualTo SettingsUiState.initialState

                runCurrent()
                val updatedPrefs =
                    SettingsPreferencesMother.create(
                        themeOption = SettingsPreferences.ThemeOptions.DARK,
                    )
                settingsFlow.emit(updatedPrefs)
                runCurrent()
                awaitItem() shouldBeEqualTo
                    SettingsUiState(
                        themeOption = Theme.DARK,
                    )
            }

            advanceTimeBy(15.seconds)
            runCurrent()

            viewModel.uiState.test {
                awaitItem() shouldBeEqualTo
                    SettingsUiState(
                        themeOption = Theme.DARK,
                    )
                expectNoEvents()
            }
        }
    }

    @Test
    fun `GIVEN a stored preference WHEN the ViewModel is observed THEN uiState has that preference`() {
        runTest {
            val preference = FavoritesSortPreference(FavoritesSortCriterion.NAME, FavoritesSortDirection.ASCENDING)
            whenever(settingsRepositoryMock.getSettingsFlow()).thenReturn(flowOf(SettingsPreferencesMother.create()))
            whenever(favoritesSortRepositoryMock.observeSortPreference()).thenReturn(flowOf(preference))

            val viewModel = settingsViewModelMother()

            viewModel.uiState.test {
                awaitItem() shouldBeEqualTo SettingsUiState.initialState
                awaitItem().favoritesSortPreference shouldBeEqualTo preference
            }
        }
    }

    @Test
    fun `GIVEN the criterion event WHEN handled THEN only the criterion is updated`() {
        runTest {
            val stored = FavoritesSortPreference(FavoritesSortCriterion.ADDED_AT, FavoritesSortDirection.ASCENDING)
            whenever(settingsRepositoryMock.getSettingsFlow()).thenReturn(flowOf(SettingsPreferencesMother.create()))
            whenever(favoritesSortRepositoryMock.observeSortPreference()).thenReturn(flowOf(stored))
            val viewModel = settingsViewModelMother()

            viewModel.handleEvent(SettingsUiEvent.SetFavoritesSortCriterion(FavoritesSortCriterion.VOTES))
            runCurrent()

            verify(favoritesSortRepositoryMock).updateCriterion(FavoritesSortCriterion.VOTES)
            verify(favoritesSortRepositoryMock, never()).updateDirection(FavoritesSortDirection.ASCENDING)
        }
    }

    @Test
    fun `GIVEN the direction event WHEN handled THEN only the direction is updated`() {
        runTest {
            val stored = FavoritesSortPreference(FavoritesSortCriterion.NAME, FavoritesSortDirection.ASCENDING)
            whenever(settingsRepositoryMock.getSettingsFlow()).thenReturn(flowOf(SettingsPreferencesMother.create()))
            whenever(favoritesSortRepositoryMock.observeSortPreference()).thenReturn(flowOf(stored))
            val viewModel = settingsViewModelMother()

            viewModel.handleEvent(SettingsUiEvent.SetFavoritesSortDirection(FavoritesSortDirection.DESCENDING))
            runCurrent()

            verify(favoritesSortRepositoryMock).updateDirection(FavoritesSortDirection.DESCENDING)
            verify(favoritesSortRepositoryMock, never()).updateCriterion(FavoritesSortCriterion.NAME)
        }
    }

    @Test
    fun `GIVEN a criterion and a direction change WHEN both are handled THEN both changes are kept`() {
        runTest {
            val repository =
                FakeFavoritesSortPreferencesRepository(
                    FavoritesSortPreference(FavoritesSortCriterion.NAME, FavoritesSortDirection.ASCENDING),
                )
            whenever(settingsRepositoryMock.getSettingsFlow()).thenReturn(flowOf(SettingsPreferencesMother.create()))
            val viewModel = settingsViewModelMother(favoritesSortRepository = repository)

            viewModel.handleEvent(SettingsUiEvent.SetFavoritesSortCriterion(FavoritesSortCriterion.VOTES))
            viewModel.handleEvent(SettingsUiEvent.SetFavoritesSortDirection(FavoritesSortDirection.DESCENDING))
            advanceUntilIdle()

            repository.observeSortPreference().first() shouldBeEqualTo
                FavoritesSortPreference(FavoritesSortCriterion.VOTES, FavoritesSortDirection.DESCENDING)
        }
    }

    private class FakeFavoritesSortPreferencesRepository(
        initial: FavoritesSortPreference,
    ) : FavoritesSortPreferencesRepository {
        private val state = MutableStateFlow(initial)

        override fun observeSortPreference(): Flow<FavoritesSortPreference> =
            flow {
                val snapshot = state.value
                yield()
                emit(snapshot)
            }

        override suspend fun updateCriterion(criterion: FavoritesSortCriterion) {
            state.value = state.value.copy(criterion = criterion)
        }

        override suspend fun updateDirection(direction: FavoritesSortDirection) {
            state.value = state.value.copy(direction = direction)
        }
    }

    private fun settingsViewModelMother(
        settingsRepository: SettingsRepository = settingsRepositoryMock,
        favoritesSortRepository: FavoritesSortPreferencesRepository = favoritesSortRepositoryMock,
        initialState: SettingsUiState = SettingsUiState.initialState,
    ) = SettingsViewModel(
        settingsRepository = settingsRepository,
        favoritesSortRepository = favoritesSortRepository,
        initialState = initialState,
    )
}
