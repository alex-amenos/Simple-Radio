package com.alxnophis.simpleradio.core.base.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.alxnophis.simpleradio.core.BuildConfig
import com.alxnophis.simpleradio.kotlin.constants.ZERO_INT
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.IvParameterSpec

/**
 * Legacy AES/CBC helper, kept only to read settings that older builds stored encrypted (see `SettingsPreferencesSerializer`).
 *
 * CBC with PKCS7 has no integrity check, so nothing new may be written with it. Plan: remove this object and the legacy branch of the
 * settings serializer in release 1.1.0, once installs from before the plaintext format are no longer expected.
 */
object Crypto {
    private const val KEY_ALIAS = BuildConfig.APP_CRYPTO_KEY_ALIAS
    private const val ALGORITHM = KeyProperties.KEY_ALGORITHM_AES
    private const val BLOCK_MODE = KeyProperties.BLOCK_MODE_CBC
    private const val PADDING = KeyProperties.ENCRYPTION_PADDING_PKCS7
    private const val TRANSFORMATION = "$ALGORITHM/$BLOCK_MODE/$PADDING"

    private val keyStore =
        KeyStore
            .getInstance("AndroidKeyStore")
            .apply { load(null) }

    private fun getKey(): SecretKey =
        if (keyStore.containsAlias(KEY_ALIAS)) {
            keyStore.getKey(KEY_ALIAS, null) as SecretKey
        } else {
            createKey()
        }

    private fun createKey(): SecretKey =
        KeyGenerator
            .getInstance(ALGORITHM)
            .apply {
                init(
                    KeyGenParameterSpec
                        .Builder(
                            KEY_ALIAS,
                            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                        ).setBlockModes(BLOCK_MODE)
                        .setEncryptionPaddings(PADDING)
                        .setRandomizedEncryptionRequired(true)
                        .setUserAuthenticationRequired(false)
                        .build(),
                )
            }.generateKey()

    fun encrypt(bytes: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getKey())
        val iv = cipher.iv
        val encryptedData = cipher.doFinal(bytes)
        return iv + encryptedData
    }

    /**
     * Decrypts legacy data with the key the old build created. It never creates a key: if the Keystore entry is gone (reinstall,
     * restored device) the data cannot be read anyway, and a fresh key would only turn that into a misleading decryption failure.
     */
    fun decrypt(bytes: ByteArray): ByteArray {
        val key = keyStore.getKey(KEY_ALIAS, null) as? SecretKey ?: error("Legacy key $KEY_ALIAS is not in the Keystore")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val iv = bytes.copyOfRange(ZERO_INT, cipher.blockSize)
        val data = bytes.copyOfRange(cipher.blockSize, bytes.size)
        cipher.init(Cipher.DECRYPT_MODE, key, IvParameterSpec(iv))
        return cipher.doFinal(data)
    }
}
