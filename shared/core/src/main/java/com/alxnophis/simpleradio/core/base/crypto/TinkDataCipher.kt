package com.alxnophis.simpleradio.core.base.crypto

import com.google.crypto.tink.Aead

/** [DataCipher] backed by a Tink AES-256-GCM [Aead]. Its ciphertext starts with the key id, so keys can be rotated without a new format. */
internal class TinkDataCipher(
    private val aead: Aead,
) : DataCipher {
    override fun encrypt(
        plainBytes: ByteArray,
        associatedData: ByteArray,
    ): ByteArray = aead.encrypt(plainBytes, associatedData)

    override fun decrypt(
        encryptedBytes: ByteArray,
        associatedData: ByteArray,
    ): ByteArray = aead.decrypt(encryptedBytes, associatedData)
}
