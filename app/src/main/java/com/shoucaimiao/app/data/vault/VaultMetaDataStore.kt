package com.shoucaimiao.app.data.vault

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shoucaimiao.app.data.vault.crypto.AndroidKeystoreKekProvider
import com.shoucaimiao.app.data.vault.crypto.PasswordWrappedDek
import com.shoucaimiao.app.data.vault.crypto.RecoveryCodeCodec
import com.shoucaimiao.app.data.vault.crypto.VaultCryptoEngine
import com.shoucaimiao.app.data.vault.crypto.VaultKeyEnvelope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.GeneralSecurityException

private val Context.vaultMetaStore: DataStore<Preferences> by preferencesDataStore(name = "vault_meta")

enum class VaultAuthMode {
    SYSTEM_CREDENTIAL,
    APP_PIN
}

data class VaultMetaState(
    val isInitialized: Boolean = false,
    val authMode: VaultAuthMode = VaultAuthMode.SYSTEM_CREDENTIAL,
    val keystoreWrappedDekBase64: String = "",
    val recoveryWrappedDekJson: String = "",
    val pinWrappedDekJson: String = "",
    val pinFailedAttempts: Int = 0,
    val pinLastFailedAtMs: Long = 0L
)

class VaultMetaDataStore(
    private val context: Context,
    private val keystoreProvider: AndroidKeystoreKekProvider = AndroidKeystoreKekProvider()
) {
    private object Keys {
        val IS_INITIALIZED = booleanPreferencesKey("is_initialized")
        val AUTH_MODE = stringPreferencesKey("auth_mode")
        val KEYSTORE_WRAPPED_DEK = stringPreferencesKey("keystore_wrapped_dek")
        val RECOVERY_WRAPPED_DEK = stringPreferencesKey("recovery_wrapped_dek")
        val PIN_WRAPPED_DEK = stringPreferencesKey("pin_wrapped_dek")
        val PIN_FAILED_ATTEMPTS = intPreferencesKey("pin_failed_attempts")
        val PIN_LAST_FAILED_AT_MS = longPreferencesKey("pin_last_failed_at_ms")
    }

    private val json = Json { ignoreUnknownKeys = true }

    val metaFlow: Flow<VaultMetaState> = context.vaultMetaStore.data.map { prefs ->
        val modeStr = prefs[Keys.AUTH_MODE] ?: VaultAuthMode.SYSTEM_CREDENTIAL.name
        val mode = runCatching { VaultAuthMode.valueOf(modeStr) }.getOrDefault(VaultAuthMode.SYSTEM_CREDENTIAL)
        VaultMetaState(
            isInitialized = prefs[Keys.IS_INITIALIZED] ?: false,
            authMode = mode,
            keystoreWrappedDekBase64 = prefs[Keys.KEYSTORE_WRAPPED_DEK] ?: "",
            recoveryWrappedDekJson = prefs[Keys.RECOVERY_WRAPPED_DEK] ?: "",
            pinWrappedDekJson = prefs[Keys.PIN_WRAPPED_DEK] ?: "",
            pinFailedAttempts = prefs[Keys.PIN_FAILED_ATTEMPTS] ?: 0,
            pinLastFailedAtMs = prefs[Keys.PIN_LAST_FAILED_AT_MS] ?: 0L
        )
    }

    suspend fun getMetaOnce(): VaultMetaState = metaFlow.first()

    /**
     * Generates a fresh 256-bit DEK + 24-char recovery code, persists dual-envelope keys,
     * and returns Pair(dek, formattedRecoveryCode). Caller must unlock session or zero dek.
     */
    suspend fun initializeNewVault(
        authMode: VaultAuthMode,
        appPin: String? = null
    ): Pair<ByteArray, String> {
        val dek = VaultCryptoEngine.generateDek()
        val recoveryCode = RecoveryCodeCodec.generate()
        val recoveryWrapped = VaultKeyEnvelope.wrapDekWithSecret(dek, recoveryCode.toCharArray())
        val recoveryJson = json.encodeToString(recoveryWrapped)

        val keystoreWrapped = if (authMode == VaultAuthMode.SYSTEM_CREDENTIAL) {
            keystoreProvider.rotateAndWrapDek(dek)
        } else {
            ""
        }
        val pinJson = if (authMode == VaultAuthMode.APP_PIN) {
            require(!appPin.isNullOrBlank() && appPin.length == 6 && appPin.all { it.isDigit() }) {
                "PIN must be 6 digits"
            }
            json.encodeToString(VaultKeyEnvelope.wrapDekWithSecret(dek, appPin.toCharArray()))
        } else {
            ""
        }

        context.vaultMetaStore.edit { prefs ->
            prefs[Keys.IS_INITIALIZED] = true
            prefs[Keys.AUTH_MODE] = authMode.name
            prefs[Keys.KEYSTORE_WRAPPED_DEK] = keystoreWrapped
            prefs[Keys.RECOVERY_WRAPPED_DEK] = recoveryJson
            prefs[Keys.PIN_WRAPPED_DEK] = pinJson
            prefs[Keys.PIN_FAILED_ATTEMPTS] = 0
            prefs[Keys.PIN_LAST_FAILED_AT_MS] = 0L
        }
        return dek to recoveryCode
    }

    suspend fun unwrapDekWithSystemKeystore(): ByteArray {
        val meta = getMetaOnce()
        if (!meta.isInitialized || meta.keystoreWrappedDekBase64.isBlank()) {
            throw GeneralSecurityException("System credential slot not configured")
        }
        return keystoreProvider.unwrapDek(meta.keystoreWrappedDekBase64)
    }

    suspend fun unwrapDekWithPin(pin: String, nowMs: Long = System.currentTimeMillis()): ByteArray {
        val meta = getMetaOnce()
        val remainingLockout = VaultKeyEnvelope.evaluatePinLockout(
            failedAttempts = meta.pinFailedAttempts,
            lastFailedAtMs = meta.pinLastFailedAtMs,
            nowMs = nowMs
        )
        if (remainingLockout > 0L) {
            throw PinLockoutException(remainingLockout)
        }
        if (meta.pinWrappedDekJson.isBlank()) {
            throw GeneralSecurityException("PIN slot not configured")
        }
        val wrapped = json.decodeFromString<PasswordWrappedDek>(meta.pinWrappedDekJson)
        return try {
            val dek = VaultKeyEnvelope.unwrapDekWithSecret(wrapped, pin.toCharArray())
            context.vaultMetaStore.edit { prefs ->
                prefs[Keys.PIN_FAILED_ATTEMPTS] = 0
                prefs[Keys.PIN_LAST_FAILED_AT_MS] = 0L
            }
            dek
        } catch (e: GeneralSecurityException) {
            context.vaultMetaStore.edit { prefs ->
                prefs[Keys.PIN_FAILED_ATTEMPTS] = meta.pinFailedAttempts + 1
                prefs[Keys.PIN_LAST_FAILED_AT_MS] = nowMs
            }
            throw e
        }
    }

    suspend fun recoverWithRecoveryCode(
        rawRecoveryCode: String,
        newAuthMode: VaultAuthMode,
        newAppPin: String? = null
    ): ByteArray {
        val normalized = RecoveryCodeCodec.normalize(rawRecoveryCode)
            ?: throw GeneralSecurityException("Invalid recovery code format")
        val meta = getMetaOnce()
        if (!meta.isInitialized || meta.recoveryWrappedDekJson.isBlank()) {
            throw GeneralSecurityException("Recovery envelope missing")
        }
        val wrapped = json.decodeFromString<PasswordWrappedDek>(meta.recoveryWrappedDekJson)
        val dek = VaultKeyEnvelope.unwrapDekWithSecret(wrapped, normalized.toCharArray())

        val keystoreWrapped = if (newAuthMode == VaultAuthMode.SYSTEM_CREDENTIAL) {
            keystoreProvider.rotateAndWrapDek(dek)
        } else {
            keystoreProvider.deleteKek()
            ""
        }
        val pinJson = if (newAuthMode == VaultAuthMode.APP_PIN) {
            require(!newAppPin.isNullOrBlank() && newAppPin.length == 6 && newAppPin.all { it.isDigit() }) {
                "PIN must be 6 digits"
            }
            json.encodeToString(VaultKeyEnvelope.wrapDekWithSecret(dek, newAppPin.toCharArray()))
        } else {
            ""
        }

        context.vaultMetaStore.edit { prefs ->
            prefs[Keys.AUTH_MODE] = newAuthMode.name
            prefs[Keys.KEYSTORE_WRAPPED_DEK] = keystoreWrapped
            prefs[Keys.PIN_WRAPPED_DEK] = pinJson
            prefs[Keys.PIN_FAILED_ATTEMPTS] = 0
            prefs[Keys.PIN_LAST_FAILED_AT_MS] = 0L
        }
        return dek
    }

    suspend fun regenerateRecoveryCode(activeDek: ByteArray): String {
        val newCode = RecoveryCodeCodec.generate()
        val wrapped = VaultKeyEnvelope.wrapDekWithSecret(activeDek, newCode.toCharArray())
        val encoded = json.encodeToString(wrapped)
        context.vaultMetaStore.edit { prefs ->
            prefs[Keys.RECOVERY_WRAPPED_DEK] = encoded
        }
        return newCode
    }

    suspend fun switchToSystemCredential(activeDek: ByteArray) {
        val keystoreWrapped = keystoreProvider.rotateAndWrapDek(activeDek)
        context.vaultMetaStore.edit { prefs ->
            prefs[Keys.AUTH_MODE] = VaultAuthMode.SYSTEM_CREDENTIAL.name
            prefs[Keys.KEYSTORE_WRAPPED_DEK] = keystoreWrapped
            prefs[Keys.PIN_WRAPPED_DEK] = ""
            prefs[Keys.PIN_FAILED_ATTEMPTS] = 0
            prefs[Keys.PIN_LAST_FAILED_AT_MS] = 0L
        }
    }

    suspend fun wipeAll() {
        keystoreProvider.deleteKek()
        context.vaultMetaStore.edit { it.clear() }
    }
}

class PinLockoutException(val remainingMs: Long) : GeneralSecurityException("PIN locked for ${remainingMs}ms")
