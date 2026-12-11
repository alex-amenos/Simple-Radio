package com.alxnophis.simpleradio.core.base.crypto

import java.security.GeneralSecurityException

/**
 * Authenticated encryption for everything the app persists as preferences.
 *
 * The associated data binds a ciphertext to the place it was written for (a file or a key), so it cannot be copied somewhere else and still
 * decrypt. Both calls throw [GeneralSecurityException] when the data was tampered with, belongs to other associated data, or the key is gone.
 */
interface DataCipher {
    @Throws(GeneralSecurityException::class)
    fun encrypt(
        plainBytes: ByteArray,
        associatedData: ByteArray,
    ): ByteArray

    @Throws(GeneralSecurityException::class)
    fun decrypt(
        encryptedBytes: ByteArray,
        associatedData: ByteArray,
    ): ByteArray
}
