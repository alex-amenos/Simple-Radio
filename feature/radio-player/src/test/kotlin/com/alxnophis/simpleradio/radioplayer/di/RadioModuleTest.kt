package com.alxnophis.simpleradio.radioplayer.di

import android.content.Context
import com.alxnophis.simpleradio.api.radiobrowser.RadioBrowserSearchService
import com.alxnophis.simpleradio.storage.favorites.repository.FavoritesSortPreferencesRepository
import com.alxnophis.simpleradio.storage.favorites.repository.FavoriteStationsRepository
import org.junit.jupiter.api.Test
import org.koin.test.verify.verify

internal class RadioModuleTest {
    @Test
    fun `GIVEN radioPlayerModule WHEN verified THEN all definitions resolve`() {
        radioPlayerModule.verify(
            extraTypes =
                listOf(
                    Context::class,
                    FavoriteStationsRepository::class,
                    FavoritesSortPreferencesRepository::class,
                    RadioBrowserSearchService::class,
                ),
        )
    }
}
