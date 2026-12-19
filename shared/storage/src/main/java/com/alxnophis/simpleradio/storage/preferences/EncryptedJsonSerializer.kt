package com.alxnophis.simpleradio.storage.preferences

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import com.alxnophis.simpleradio.core.base.crypto.DataCipher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.GeneralSecurityException

/**
 * DataStore serializer that stores [T] as JSON encrypted with [cipher].
 *
 * Anything that cannot be read back (a tampered or truncated file, a lost key, a plaintext file from an older build) is reported as a
 * [CorruptionException], so the DataStore corruption handler restores the defaults instead of crashing. Unknown JSON keys are ignored.
 *
 * A write that cannot be encrypted fails with an [IOException], which the repositories already handle like any disk error.
 *
 * @param associatedData identifies the file, so one file's content cannot be copied over another and still decrypt.
 */
class EncryptedJsonSerializer<T>(
    private val serializer: KSerializer<T>,
    override val defaultValue: T,
    private val cipher: DataCipher,
    private val associatedData: String,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : Serializer<T> {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun readFrom(input: InputStream): T {
        val bytes = withContext(ioDispatcher) { input.readBytes() }
        if (bytes.isEmpty()) return defaultValue
        return try {
            val plainBytes = cipher.decrypt(bytes, associatedData.toByteArray(Charsets.UTF_8))
            json.decodeFromString(serializer, plainBytes.decodeToString())
        } catch (exception: GeneralSecurityException) {
            throw CorruptionException("Cannot decrypt the $associatedData payload", exception)
        } catch (exception: SerializationException) {
            throw CorruptionException("Cannot parse the $associatedData payload", exception)
        }
    }

    override suspend fun writeTo(
        t: T,
        output: OutputStream,
    ) {
        val plainBytes = json.encodeToString(serializer, t).toByteArray(Charsets.UTF_8)
        val encryptedBytes =
            try {
                cipher.encrypt(plainBytes, associatedData.toByteArray(Charsets.UTF_8))
            } catch (exception: GeneralSecurityException) {
                throw IOException("Cannot encrypt the $associatedData payload", exception)
            }
        withContext(ioDispatcher) {
            output.write(encryptedBytes)
            output.flush()
        }
    }
}
