package com.alxnophis.simpleradio.settings.data.model

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream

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

/**
 * Serializer for [SettingsPreferences].
 *
 * Persists settings as UTF-8 plaintext JSON for cold startup performance.
 * Unknown keys (e.g. removed preferences persisted by older app versions) are ignored.
 */
internal class SettingsPreferencesSerializer(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : Serializer<SettingsPreferences> {
    override val defaultValue: SettingsPreferences
        get() = SettingsPreferences.default

    override suspend fun readFrom(input: InputStream): SettingsPreferences {
        val text =
            withContext(ioDispatcher) {
                input
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
            }
        if (text.isBlank()) return defaultValue
        return try {
            settingsJson.decodeFromString(text)
        } catch (exception: SerializationException) {
            throw CorruptionException("Failed to parse SettingsPreferences payload", exception)
        }
    }

    override suspend fun writeTo(
        t: SettingsPreferences,
        output: OutputStream,
    ) {
        val json = settingsJson.encodeToString(t)
        withContext(ioDispatcher) {
            output.use {
                it.write(json.toByteArray(Charsets.UTF_8))
            }
        }
    }
}

private val settingsJson = Json { ignoreUnknownKeys = true }
