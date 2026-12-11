package com.alxnophis.simpleradio.core.base.crypto

import android.content.Context
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import timber.log.Timber
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore

/**
 * Process-wide [DataCipher]. It is built lazily and behind a lock, because `AppNightModeManager` needs it before Koin starts and two first
 * builds racing each other would each generate a keyset, losing the data encrypted with the one that is overwritten.
 *
 * The AES-256-GCM keyset lives in a private preferences file, wrapped by a master key that never leaves the Android Keystore.
 */
object DataCipherProvider {
    private const val KEYSET_NAME = "app_data_keyset"
    private const val KEYSET_PREFERENCES_NAME = "app_data_keyset_store"
    private const val MASTER_KEY_ALIAS = "app_data_master_key"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"

    @Volatile
    private var instance: DataCipher? = null

    fun get(context: Context): DataCipher =
        instance ?: synchronized(this) {
            instance ?: TinkDataCipher(createAead(context.applicationContext)).also { instance = it }
        }

    private fun createAead(context: Context): Aead =
        try {
            buildAead(context)
        } catch (exception: GeneralSecurityException) {
            recreateAead(context, exception)
        } catch (exception: IOException) {
            recreateAead(context, exception)
        }

    /**
     * The keyset cannot be unwrapped (the Keystore master key was lost or invalidated). Everything encrypted with it is unreadable anyway,
     * so starting over with a fresh key is better than leaving every preference permanently unwritable.
     */
    private fun recreateAead(
        context: Context,
        cause: Exception,
    ): Aead {
        Timber.e(cause, "The data keyset cannot be opened, creating a new one")
        context.deleteSharedPreferences(KEYSET_PREFERENCES_NAME)
        KeyStore
            .getInstance(ANDROID_KEYSTORE)
            .apply { load(null) }
            .deleteEntry(MASTER_KEY_ALIAS)
        return buildAead(context)
    }

    private fun buildAead(context: Context): Aead {
        AeadConfig.register()
        return AndroidKeysetManager
            .Builder()
            .withSharedPref(context, KEYSET_NAME, KEYSET_PREFERENCES_NAME)
            .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
            .withMasterKeyUri("android-keystore://$MASTER_KEY_ALIAS")
            .build()
            .keysetHandle
            .getPrimitive(RegistryConfiguration.get(), Aead::class.java)
    }
}
