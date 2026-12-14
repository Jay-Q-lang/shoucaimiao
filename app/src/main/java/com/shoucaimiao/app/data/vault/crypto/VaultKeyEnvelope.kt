package com.shoucaimiao.app.data.vault.crypto

import kotlinx.serialization.Serializable
import java.util.Base64

@Serializable
data class PasswordWrappedDek(
    val saltBase64: String,
    val iterations: Int,
    val cipherBase64: String
)

object VaultKeyEnvelope {

    private const val SALT_BYTES = 16
    private val WRAP_AAD = "SCMV1-DEK-WRAP".encodeToByteArray()

    fun wrapDekWithSecret(
        dek: ByteArray,
        secret: CharArray,
        iterations: Int = VaultCryptoEngine.DEFAULT_PBKDF2_ITERATIONS
    ): PasswordWrappedDek {
        require(dek.size == VaultCryptoEngine.DEK_BYTES) { "Invalid DEK length" }
        val salt = VaultCryptoEngine.randomBytes(SALT_BYTES)
        val kek = VaultCryptoEngine.deriveKeyPbkdf2(secret, salt, iterations)
        return try {
            val cipher = VaultCryptoEngine.encrypt(dek, kek, WRAP_AAD)
            val encoder = Base64.getEncoder()
            PasswordWrappedDek(
                saltBase64 = encoder.encodeToString(salt),
                iterations = iterations,
                cipherBase64 = encoder.encodeToString(cipher)
            )
        } finally {
            kek.fill(0)
        }
    }

    fun unwrapDekWithSecret(
        wrapped: PasswordWrappedDek,
        secret: CharArray
    ): ByteArray {
        val decoder = Base64.getDecoder()
        val salt = decoder.decode(wrapped.saltBase64)
        val cipher = decoder.decode(wrapped.cipherBase64)
        val kek = VaultCryptoEngine.deriveKeyPbkdf2(secret, salt, wrapped.iterations)
        return try {
            VaultCryptoEngine.decrypt(cipher, kek, WRAP_AAD)
        } finally {
            kek.fill(0)
        }
    }

    fun evaluatePinLockout(
        failedAttempts: Int,
        lastFailedAtMs: Long,
        nowMs: Long
    ): Long {
        val cooldownMs = when {
            failedAttempts >= 10 -> 120_000L
            failedAttempts >= 5 -> 30_000L
            else -> 0L
        }
        if (cooldownMs == 0L) return 0L
        val elapsed = (nowMs - lastFailedAtMs).coerceAtLeast(0L)
        return (cooldownMs - elapsed).coerceAtLeast(0L)
    }
}
