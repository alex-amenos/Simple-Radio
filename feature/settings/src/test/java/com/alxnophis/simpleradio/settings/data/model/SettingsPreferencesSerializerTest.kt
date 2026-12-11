package com.alxnophis.simpleradio.settings.data.model

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStoreFactory
import com.alxnophis.simpleradio.settings.data.repository.settingsCorruptionHandler
import com.alxnophis.simpleradio.testing.base.BaseUnitTest
import com.alxnophis.simpleradio.testing.crypto.FakeDataCipher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldNotContain
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

internal class SettingsPreferencesSerializerTest : BaseUnitTest() {
    @TempDir
    lateinit var tempDir: File

    private val cipher = FakeDataCipher()
    private val serializer = settingsPreferencesSerializer(cipher, ioDispatcher = testDispatcher)

    @Test
    fun `GIVEN settings preferences WHEN writeTo and readFrom THEN preferences are preserved`() =
        runTest {
            val original = SettingsPreferencesMother.create(themeOption = SettingsPreferences.ThemeOptions.DARK)
            val output = ByteArrayOutputStream()

            serializer.writeTo(original, output)
            val result = serializer.readFrom(ByteArrayInputStream(output.toByteArray()))

            result shouldBeEqualTo original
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
            val result = serializer.readFrom(ByteArrayInputStream(output.toByteArray()))

            result shouldBeEqualTo original
            result.defaultCountryCode shouldBeEqualTo "ES"
        }

    @Test
    fun `GIVEN settings preferences WHEN written THEN the bytes are encrypted`() =
        runTest {
            val output = ByteArrayOutputStream()

            serializer.writeTo(SettingsPreferencesMother.create(themeOption = SettingsPreferences.ThemeOptions.DARK), output)

            output.toString(Charsets.ISO_8859_1) shouldNotContain "themeOption"
        }

    @Test
    fun `GIVEN empty input stream WHEN readFrom THEN return default value`() =
        runTest {
            val result = serializer.readFrom(ByteArrayInputStream(ByteArray(0)))

            result shouldBeEqualTo SettingsPreferences.default
        }

    @Test
    fun `GIVEN an encrypted payload with removed preferences WHEN readFrom THEN unknown keys are ignored`() =
        runTest {
            val json = """{"notificationsEnabled":true,"hintsEnabled":true,"marketingOption":false,"themeOption":"DARK"}"""
            val encrypted = cipher.encrypt(json.toByteArray(Charsets.UTF_8), SETTINGS_PREFERENCES_FILE_NAME.toByteArray(Charsets.UTF_8))

            val result = serializer.readFrom(ByteArrayInputStream(encrypted))

            result shouldBeEqualTo SettingsPreferencesMother.create(themeOption = SettingsPreferences.ThemeOptions.DARK)
        }

    @Test
    fun `GIVEN a plaintext payload WHEN readFrom THEN throws CorruptionException`() =
        runTest {
            val plaintext = """{"themeOption":"DARK"}""".toByteArray(Charsets.UTF_8)

            assertThrows<CorruptionException> {
                serializer.readFrom(ByteArrayInputStream(plaintext))
            }
        }

    @Test
    fun `GIVEN a payload encrypted for another file WHEN readFrom THEN throws CorruptionException`() =
        runTest {
            val encrypted = cipher.encrypt("""{"themeOption":"DARK"}""".toByteArray(Charsets.UTF_8), "other_file".toByteArray(Charsets.UTF_8))

            assertThrows<CorruptionException> {
                serializer.readFrom(ByteArrayInputStream(encrypted))
            }
        }

    @Test
    fun `GIVEN a replaced key WHEN readFrom THEN throws CorruptionException`() =
        runTest {
            val output = ByteArrayOutputStream()
            serializer.writeTo(SettingsPreferences.default, output)
            cipher.replaceKey()

            assertThrows<CorruptionException> {
                serializer.readFrom(ByteArrayInputStream(output.toByteArray()))
            }
        }

    @Test
    fun `GIVEN an encrypted payload that is not valid JSON WHEN readFrom THEN throws CorruptionException`() =
        runTest {
            val encrypted =
                cipher.encrypt(
                    "not-valid-json!!!".toByteArray(Charsets.UTF_8),
                    SETTINGS_PREFERENCES_FILE_NAME.toByteArray(Charsets.UTF_8),
                )

            assertThrows<CorruptionException> {
                serializer.readFrom(ByteArrayInputStream(encrypted))
            }
        }

    @Test
    fun `GIVEN a corrupt settings file WHEN the data store is read THEN defaults are restored instead of failing`() =
        runTest {
            val settingsFile = File(tempDir, "settings_preferences")
            settingsFile.writeText("""{"themeOption":"DARK"}""")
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
