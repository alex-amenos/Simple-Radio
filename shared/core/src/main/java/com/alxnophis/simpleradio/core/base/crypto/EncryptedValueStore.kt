package com.alxnophis.simpleradio.core.base.crypto

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import timber.log.Timber
import java.security.GeneralSecurityException
import java.util.Base64

/**
 * Small key/value store over [SharedPreferences] that keeps every value encrypted.
 *
 * Keys stay readable, values are Base64 of [DataCipher] output bound to `<name>/<key>`. A value that cannot be decrypted reads as missing,
 * so callers fall back to their defaults instead of failing.
 */
class EncryptedValueStore(
    private val preferences: SharedPreferences,
    private val cipher: DataCipher,
    private val name: String,
) {
    fun getString(key: String): String? {
        val stored = preferences.getString(key, null) ?: return null
        return try {
            cipher.decrypt(Base64.getDecoder().decode(stored), associatedData(key)).decodeToString()
        } catch (exception: GeneralSecurityException) {
            Timber.w(exception, "Cannot decrypt %s/%s, using the default", name, key)
            null
        } catch (exception: IllegalArgumentException) {
            Timber.w(exception, "Cannot decode %s/%s, using the default", name, key)
            null
        }
    }

    fun putString(
        key: String,
        value: String,
    ) {
        try {
            val encrypted = cipher.encrypt(value.toByteArray(Charsets.UTF_8), associatedData(key))
            preferences.edit { putString(key, Base64.getEncoder().encodeToString(encrypted)) }
        } catch (exception: GeneralSecurityException) {
            Timber.e(exception, "Cannot encrypt %s/%s, the value was not saved", name, key)
        }
    }

    fun getBoolean(
        key: String,
        defaultValue: Boolean,
    ): Boolean = getString(key)?.toBooleanStrictOrNull() ?: defaultValue

    fun putBoolean(
        key: String,
        value: Boolean,
    ) = putString(key, value.toString())

    private fun associatedData(key: String): ByteArray = "$name/$key".toByteArray(Charsets.UTF_8)

    companion object {
        fun create(
            context: Context,
            name: String,
        ): EncryptedValueStore =
            EncryptedValueStore(
                preferences = context.getSharedPreferences(name, Context.MODE_PRIVATE),
                cipher = DataCipherProvider.get(context),
                name = name,
            )
    }
}
