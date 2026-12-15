package com.shoucaimiao.app.ui.vault

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class VaultManifestAndAuthTest {

    @Test
    fun androidManifestDeclaresUseBiometricPermission() {
        val candidates = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml")
        )
        val manifestFile = candidates.firstOrNull { it.isFile }
            ?: error("Could not locate AndroidManifest.xml from ${File(".").absolutePath}")
        val xml = manifestFile.readText(Charsets.UTF_8)
        assertTrue(
            "AndroidManifest.xml must declare android.permission.USE_BIOMETRIC for platform BiometricPrompt",
            xml.contains("android.permission.USE_BIOMETRIC")
        )
    }

    @Test
    fun biometricCancelErrorsAreSuppressedWhileHardwareAndLockoutErrorsReport() {
        assertFalse(VaultAuthenticator.shouldReportBiometricError(5))  // BIOMETRIC_ERROR_CANCELED
        assertFalse(VaultAuthenticator.shouldReportBiometricError(10)) // BIOMETRIC_ERROR_USER_CANCELED
        assertFalse(VaultAuthenticator.shouldReportBiometricError(13)) // BIOMETRIC_ERROR_NEGATIVE_BUTTON

        assertTrue(VaultAuthenticator.shouldReportBiometricError(1))   // BIOMETRIC_ERROR_HW_UNAVAILABLE
        assertTrue(VaultAuthenticator.shouldReportBiometricError(7))   // BIOMETRIC_ERROR_LOCKOUT
        assertTrue(VaultAuthenticator.shouldReportBiometricError(11))  // BIOMETRIC_ERROR_NO_BIOMETRICS
    }
}
