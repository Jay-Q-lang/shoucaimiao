package com.shoucaimiao.app.data.vault.crypto

import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object VaultCryptoEngine {

    const val ENVELOPE_VERSION_1: Byte = 0x01
    const val DEK_BYTES: Int = 32
    const val IV_BYTES: Int = 12
    const val GCM_TAG_BYTES: Int = 16
    const val GCM_TAG_BITS: Int = 128
    const val DEFAULT_PBKDF2_ITERATIONS: Int = 210_000

    private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"

    private val secureRandom = SecureRandom()

    fun generateDek(): ByteArray = randomBytes(DEK_BYTES)

    fun randomBytes(size: Int): ByteArray {
        require(size > 0) { "Byte size must be positive" }
        return ByteArray(size).also { secureRandom.nextBytes(it) }
    }

    fun encrypt(
        plaintext: ByteArray,
        key: ByteArray,
        aad: ByteArray? = null
    ): ByteArray {
        require(key.size == DEK_BYTES) { "AES-256 key must be $DEK_BYTES bytes" }
        val iv = randomBytes(IV_BYTES)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(key, "AES"),
            GCMParameterSpec(GCM_TAG_BITS, iv)
        )
        if (aad != null && aad.isNotEmpty()) {
            cipher.updateAAD(aad)
        }
        val cipherBytes = cipher.doFinal(plaintext)
        val out = ByteArray(1 + IV_BYTES + cipherBytes.size)
        out[0] = ENVELOPE_VERSION_1
        System.arraycopy(iv, 0, out, 1, IV_BYTES)
        System.arraycopy(cipherBytes, 0, out, 1 + IV_BYTES, cipherBytes.size)
        return out
    }

    fun decrypt(
        envelope: ByteArray,
        key: ByteArray,
        aad: ByteArray? = null
    ): ByteArray {
        require(key.size == DEK_BYTES) { "AES-256 key must be $DEK_BYTES bytes" }
        if (envelope.isEmpty()) {
            throw GeneralSecurityException("Empty encrypted envelope")
        }
        val version = envelope[0]
        if (version != ENVELOPE_VERSION_1) {
            throw IllegalArgumentException("Unsupported vault cipher version: $version")
        }
        if (envelope.size < 1 + IV_BYTES + GCM_TAG_BYTES) {
            throw GeneralSecurityException("Truncated encrypted envelope (${envelope.size} bytes)")
        }
        val iv = envelope.copyOfRange(1, 1 + IV_BYTES)
        val cipherBytes = envelope.copyOfRange(1 + IV_BYTES, envelope.size)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            SecretKeySpec(key, "AES"),
            GCMParameterSpec(GCM_TAG_BITS, iv)
        )
        if (aad != null && aad.isNotEmpty()) {
            cipher.updateAAD(aad)
        }
        return cipher.doFinal(cipherBytes)
    }

    fun deriveKeyPbkdf2(
        secret: CharArray,
        salt: ByteArray,
        iterations: Int = DEFAULT_PBKDF2_ITERATIONS
    ): ByteArray {
        require(salt.size >= 16) { "PBKDF2 salt must be at least 16 bytes" }
        require(iterations >= 10_000) { "PBKDF2 iterations must be >= 10000" }
        val spec = PBEKeySpec(secret, salt, iterations, DEK_BYTES * 8)
        return try {
            val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
