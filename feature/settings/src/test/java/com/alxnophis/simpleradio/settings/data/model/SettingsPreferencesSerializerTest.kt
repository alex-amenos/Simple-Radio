package com.alxnophis.simpleradio.settings.data.model

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStoreFactory
import com.alxnophis.simpleradio.core.base.crypto.Crypto
import com.alxnophis.simpleradio.settings.data.repository.settingsCorruptionHandler
import com.alxnophis.simpleradio.testing.base.BaseUnitTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64

internal class SettingsPreferencesSerializerTest : BaseUnitTest() {
    @TempDir
    lateinit var tempDir: File

    private val serializer = SettingsPreferencesSerializer(ioDispatcher = testDispatcher)

    @AfterEach
    fun tearDown() {
        serializer.hasLegacyEncryptedData.set(false)
        serializer.decryptPayload = { Crypto.decrypt(it) }
    }

    @Test
    fun `GIVEN settings preferences WHEN writeTo and readFrom THEN preferences are preserved`() =
        runTest {
            val original =
                SettingsPreferencesMother.create(
                    themeOption = SettingsPreferences.ThemeOptions.DARK,
                )
            val output = ByteArrayOutputStream()

            serializer.writeTo(original, output)
            val input = ByteArrayInputStream(output.toByteArray())
            val result = serializer.readFrom(input)

            result shouldBeEqualTo original
            serializer.hasLegacyEncryptedData.get() shouldBeEqualTo false
        }

    @Test
    fun `GIVEN settings preferences with default country WHEN writeTo and readFrom THEN country is preserved`() =
        runTest {
            val original =
                SettingsPreferences(
                    themeOption = SettingsPreferences.ThemeOptions.DARK,
                    defaultCountryCode = "ES",
                )
            val output = ByteArrayOutputStream()

            serializer.writeTo(original, output)
            val input = ByteArrayInputStream(output.toByteArray())
            val result = serializer.readFrom(input)

            result shouldBeEqualTo original
            result.defaultCountryCode shouldBeEqualTo "ES"
        }

    @Test
    fun `GIVEN empty input stream WHEN readFrom THEN return default value`() =
        runTest {
            val input = ByteArrayInputStream(ByteArray(0))
            val result = serializer.readFrom(input)

            result shouldBeEqualTo SettingsPreferences.default
            serializer.hasLegacyEncryptedData.get() shouldBeEqualTo false
        }

    @Test
    fun `GIVEN legacy encrypted payload WHEN readFrom THEN decrypts successfully and marks migration needed`() =
        runTest {
            val expected =
                SettingsPreferencesMother.create(
                    themeOption = SettingsPreferences.ThemeOptions.LIGHT,
                )
            val expectedJsonBytes =
                Json
                    .encodeToString(expected)
                    .toByteArray(Charsets.UTF_8)
            val fakeCipherBytes = byteArrayOf(1, 2, 3, 4, 5)
            val legacyBase64Payload =
                Base64
                    .getEncoder()
                    .encodeToString(fakeCipherBytes)

            serializer.decryptPayload = { bytes ->
                bytes shouldBeEqualTo fakeCipherBytes
                expectedJsonBytes
            }

            val input = ByteArrayInputStream(legacyBase64Payload.toByteArray(Charsets.UTF_8))
            val result = serializer.readFrom(input)

            result shouldBeEqualTo expected
            serializer.hasLegacyEncryptedData.get() shouldBeEqualTo true
        }

    @Test
    fun `GIVEN payload with removed preferences WHEN readFrom THEN unknown keys are ignored`() =
        runTest {
            val legacyJson =
                """{"notificationsEnabled":true,"hintsEnabled":true,"marketingOption":false,"themeOption":"DARK"}"""
            val input = ByteArrayInputStream(legacyJson.toByteArray(Charsets.UTF_8))
            val freshSerializer = SettingsPreferencesSerializer(ioDispatcher = testDispatcher)

            val result = freshSerializer.readFrom(input)

            result shouldBeEqualTo SettingsPreferencesMother.create(themeOption = SettingsPreferences.ThemeOptions.DARK)
            freshSerializer.hasLegacyEncryptedData.get() shouldBeEqualTo false
        }

    @Test
    fun `GIVEN corrupt input stream WHEN readFrom THEN throws CorruptionException`() =
        runTest {
            serializer.decryptPayload = {
                throw IllegalStateException("Decryption failed")
            }
            val corruptInput = ByteArrayInputStream("not-valid-json-and-not-base64-payload!!!".toByteArray(Charsets.UTF_8))

            assertThrows<CorruptionException> {
                serializer.readFrom(corruptInput)
            }
        }

    @Test
    fun `GIVEN a corrupt settings file WHEN the data store is read THEN defaults are restored instead of failing`() =
        runTest {
            val settingsFile = File(tempDir, "settings_preferences")
            settingsFile.writeText("not-valid-json-and-not-base64-payload!!!")
            serializer.decryptPayload = { throw IllegalStateException("Decryption failed") }
            val dataStore =
                DataStoreFactory.create(
                    serializer = serializer,
                    corruptionHandler = settingsCorruptionHandler,
                    scope = backgroundScope,
                    produceFile = { settingsFile },
                )

            dataStore.data.first() shouldBeEqualTo SettingsPreferences.default
        }
}
