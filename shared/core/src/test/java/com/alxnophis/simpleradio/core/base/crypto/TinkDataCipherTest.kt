package com.alxnophis.simpleradio.core.base.crypto

import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldNotBeEqualTo
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.security.GeneralSecurityException

internal class TinkDataCipherTest {
    private val cipher = inMemoryTinkCipher()
    private val plain = """{"themeOption":"DARK"}""".toByteArray()
    private val associatedData = "settings".toByteArray()

    @Test
    fun `GIVEN plain bytes WHEN encrypted and decrypted THEN the original bytes come back`() {
        val encrypted = cipher.encrypt(plain, associatedData)

        cipher.decrypt(encrypted, associatedData) shouldBeEqualTo plain
    }

    @Test
    fun `GIVEN plain bytes WHEN encrypted THEN the ciphertext does not contain them`() {
        val encrypted = cipher.encrypt(plain, associatedData)

        String(encrypted, Charsets.ISO_8859_1).contains("DARK") shouldBeEqualTo false
    }

    @Test
    fun `GIVEN the same bytes WHEN encrypted twice THEN the ciphertexts differ`() {
        cipher.encrypt(plain, associatedData).toList() shouldNotBeEqualTo cipher.encrypt(plain, associatedData).toList()
    }

    @Test
    fun `GIVEN a ciphertext with a flipped byte WHEN decrypted THEN it is rejected`() {
        val tampered = cipher.encrypt(plain, associatedData).also { it[it.lastIndex] = (it.last().toInt() xor 1).toByte() }

        assertThrows<GeneralSecurityException> { cipher.decrypt(tampered, associatedData) }
    }

    @Test
    fun `GIVEN a ciphertext bound to other associated data WHEN decrypted THEN it is rejected`() {
        val encrypted = cipher.encrypt(plain, associatedData)

        assertThrows<GeneralSecurityException> { cipher.decrypt(encrypted, "favorites".toByteArray()) }
    }

    @Test
    fun `GIVEN a ciphertext from another key WHEN decrypted THEN it is rejected`() {
        val encrypted = inMemoryTinkCipher().encrypt(plain, associatedData)

        assertThrows<GeneralSecurityException> { cipher.decrypt(encrypted, associatedData) }
    }
}

internal fun inMemoryTinkCipher(): DataCipher {
    AeadConfig.register()
    val aead =
        KeysetHandle
            .generateNew(KeyTemplates.get("AES256_GCM"))
            .getPrimitive(RegistryConfiguration.get(), Aead::class.java)
    return TinkDataCipher(aead)
}
