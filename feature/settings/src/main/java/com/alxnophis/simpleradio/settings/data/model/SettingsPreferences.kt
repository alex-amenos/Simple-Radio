package com.alxnophis.simpleradio.settings.data.model

import com.alxnophis.simpleradio.core.base.crypto.DataCipher
import com.alxnophis.simpleradio.storage.preferences.EncryptedJsonSerializer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.Serializable

@Serializable
data class SettingsPreferences(
    val themeOption: ThemeOptions,
    val defaultCountryCode: String? = null,
    val defaultCountryName: String? = null,
) {
    @Serializable
    enum class ThemeOptions {
        LIGHT,
        DARK,
        SYSTEM,
    }

    companion object {
        val default =
            SettingsPreferences(
                themeOption = ThemeOptions.SYSTEM,
                defaultCountryCode = null,
                defaultCountryName = null,
            )
    }
}

internal const val SETTINGS_PREFERENCES_FILE_NAME = "settings_preferences"

/** Settings are stored as JSON encrypted with the app cipher. Unknown keys (e.g. removed preferences from older versions) are ignored. */
internal fun settingsPreferencesSerializer(
    cipher: DataCipher,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) = EncryptedJsonSerializer(
    serializer = SettingsPreferences.serializer(),
    defaultValue = SettingsPreferences.default,
    cipher = cipher,
    associatedData = SETTINGS_PREFERENCES_FILE_NAME,
    ioDispatcher = ioDispatcher,
)
