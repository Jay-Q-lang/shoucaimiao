package com.shoucaimiao.app.ui.vault

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.provider.Settings

object VaultAuthenticator {

    private const val ERROR_CANCELED = 5
    private const val ERROR_USER_CANCELED = 10
    private const val ERROR_NEGATIVE_BUTTON = 13

    fun findActivity(context: Context): Activity? {
        var current: Context? = context
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return current as? Activity
    }

    internal fun shouldReportBiometricError(errorCode: Int): Boolean {
        return errorCode != ERROR_CANCELED &&
            errorCode != ERROR_USER_CANCELED &&
            errorCode != ERROR_NEGATIVE_BUTTON
    }

    fun isDeviceSecure(context: Context): Boolean {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        return km?.isDeviceSecure == true
    }

    fun openSystemSecuritySettings(context: Context) {
        val securityIntent = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(securityIntent) }.onFailure {
            val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }

    /**
     * Authenticates using the user's existing device lock screen (Fingerprint / Face / Pattern / PIN)
     * across Android 8.0–15 without requiring androidx.biometric or FragmentActivity.
     */
    fun authenticateSystemCredential(
        activity: Activity,
        title: String,
        subtitle: String,
        legacyLauncher: (Intent) -> Unit,
        onSuccess: () -> Unit,
        onError: (String?) -> Unit
    ) {
        if (!isDeviceSecure(activity)) {
            onError(null)
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val started = runCatching {
                val prompt = BiometricPrompt.Builder(activity)
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_STRONG or
                            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL
                    )
                    .build()
                prompt.authenticate(
                    CancellationSignal(),
                    activity.mainExecutor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            onSuccess()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                            if (shouldReportBiometricError(errorCode)) {
                                onError(errString?.toString())
                            }
                        }
                    }
                )
            }
            if (started.isFailure) {
                launchLegacyConfirmCredential(
                    activity = activity,
                    title = title,
                    subtitle = subtitle,
                    legacyLauncher = legacyLauncher,
                    onError = onError,
                    fallbackError = started.exceptionOrNull()?.message
                )
            }
        } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
            val started = runCatching {
                @Suppress("DEPRECATION")
                val prompt = BiometricPrompt.Builder(activity)
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setDeviceCredentialAllowed(true)
                    .build()
                prompt.authenticate(
                    CancellationSignal(),
                    activity.mainExecutor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            onSuccess()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                            if (shouldReportBiometricError(errorCode)) {
                                onError(errString?.toString())
                            }
                        }
                    }
                )
            }
            if (started.isFailure) {
                launchLegacyConfirmCredential(
                    activity = activity,
                    title = title,
                    subtitle = subtitle,
                    legacyLauncher = legacyLauncher,
                    onError = onError,
                    fallbackError = started.exceptionOrNull()?.message
                )
            }
        } else {
            launchLegacyConfirmCredential(
                activity = activity,
                title = title,
                subtitle = subtitle,
                legacyLauncher = legacyLauncher,
                onError = onError,
                fallbackError = null
            )
        }
    }

    private fun launchLegacyConfirmCredential(
        activity: Activity,
        title: String,
        subtitle: String,
        legacyLauncher: (Intent) -> Unit,
        onError: (String?) -> Unit,
        fallbackError: String?
    ) {
        val km = activity.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        @Suppress("DEPRECATION")
        val intent = runCatching { km?.createConfirmDeviceCredentialIntent(title, subtitle) }.getOrNull()
        if (intent != null) {
            runCatching { legacyLauncher(intent) }.onFailure { err ->
                onError(err.message ?: fallbackError)
            }
        } else {
            onError(fallbackError)
        }
    }
}
