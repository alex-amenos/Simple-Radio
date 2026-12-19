package com.alxnophis.simpleradio.testing.crypto

import com.alxnophis.simpleradio.core.base.crypto.DataCipher
import java.security.GeneralSecurityException

/**
 * Reversible stand-in for the Keystore-backed cipher, which unit tests on the JVM cannot reach.
 *
 * It scrambles the bytes, stores the key version and the associated data next to them and refuses anything it did not produce, so tests
 * still see the failures a real authenticated cipher has: tampered data, data bound to other associated data, and data from a replaced key.
 */
class FakeDataCipher : DataCipher {
    private var keyVersion: Byte = 0

    /** Simulates a lost Keystore key that was recreated: what was encrypted before can no longer be read, new data works. */
    fun replaceKey() {
        keyVersion++
    }

    override fun encrypt(
        plainBytes: ByteArray,
        associatedData: ByteArray,
    ): ByteArray =
        MAGIC + keyVersion + associatedData.size.toByte() + associatedData + plainBytes.map { (it.toInt() xor MASK).toByte() }.toByteArray()

    override fun decrypt(
        encryptedBytes: ByteArray,
        associatedData: ByteArray,
    ): ByteArray {
        val headerSize = MAGIC.size + 2
        if (encryptedBytes.size < headerSize || !encryptedBytes.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)) {
            throw GeneralSecurityException("Not produced by this cipher")
        }
        if (encryptedBytes[MAGIC.size] != keyVersion) throw GeneralSecurityException("Encrypted with another key")
        val associatedSize = encryptedBytes[MAGIC.size + 1].toInt()
        val payloadStart = headerSize + associatedSize
        if (encryptedBytes.size < payloadStart ||
            !encryptedBytes.copyOfRange(headerSize, payloadStart).contentEquals(associatedData)
        ) {
            throw GeneralSecurityException("Wrong associated data")
        }
        return encryptedBytes.copyOfRange(payloadStart, encryptedBytes.size).map { (it.toInt() xor MASK).toByte() }.toByteArray()
    }

    private companion object {
        val MAGIC = byteArrayOf(0x46, 0x41, 0x4B, 0x45)
        const val MASK = 0x5A
    }
}
