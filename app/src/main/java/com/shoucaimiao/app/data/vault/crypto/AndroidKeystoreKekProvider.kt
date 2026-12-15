package com.shoucaimiao.app.data.vault.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class AndroidKeystoreKekProvider(
    private val keyAlias: String = DEFAULT_KEY_ALIAS
) {
    companion object {
        const val DEFAULT_KEY_ALIAS = "shoucaimiao_vault_kek_v1"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_BYTES = 12
        private const val TAG_BITS = 128
        private val KEYSTORE_AAD = "SCMV1-KEYSTORE-DEK".encodeToByteArray()
    }

    fun wrapDek(dek: ByteArray): String {
        val secretKey = getOrCreateSecretKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        cipher.updateAAD(KEYSTORE_AAD)
        val iv = cipher.iv ?: throw GeneralSecurityException("Keystore cipher missing IV")
        if (iv.size != IV_BYTES) {
            throw GeneralSecurityException("Unexpected Keystore GCM IV length: ${iv.size}")
        }
        val encrypted = cipher.doFinal(dek)
        val combined = ByteArray(IV_BYTES + encrypted.size)
        System.arraycopy(iv, 0, combined, 0, IV_BYTES)
        System.arraycopy(encrypted, 0, combined, IV_BYTES, encrypted.size)
        return Base64.getEncoder().encodeToString(combined)
    }

    fun unwrapDek(wrappedBase64: String): ByteArray {
        if (wrappedBase64.isBlank()) {
            throw GeneralSecurityException("Keystore wrapped DEK is empty")
        }
        val combined = Base64.getDecoder().decode(wrappedBase64)
        if (combined.size < IV_BYTES + 16) {
            throw GeneralSecurityException("Truncated Keystore wrapped DEK")
        }
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val secretKey = (keyStore.getKey(keyAlias, null) as? SecretKey)
            ?: throw GeneralSecurityException("Keystore KEK missing for alias $keyAlias")
        val iv = combined.copyOfRange(0, IV_BYTES)
        val cipherBytes = combined.copyOfRange(IV_BYTES, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(TAG_BITS, iv))
        cipher.updateAAD(KEYSTORE_AAD)
        return cipher.doFinal(cipherBytes)
    }

    fun rotateAndWrapDek(dek: ByteArray): String {
        deleteKek()
        return wrapDek(dek)
    }

    fun deleteKek() {
        runCatching {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (ks.containsAlias(keyAlias)) {
                ks.deleteEntry(keyAlias)
            }
        }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(keyAlias, null) as? SecretKey)?.let { return it }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            // Keep hardware KEK immune to HyperOS/OEM biometric enrollment invalidation bugs;
            // session unlock gating is enforced by VaultAuthenticator before unwrapping.
            .setUserAuthenticationRequired(false)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }
}
