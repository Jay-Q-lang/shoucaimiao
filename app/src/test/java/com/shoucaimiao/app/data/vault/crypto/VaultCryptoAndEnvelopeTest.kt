package com.shoucaimiao.app.data.vault.crypto

import com.shoucaimiao.app.data.vault.VaultSessionManager
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.security.GeneralSecurityException

class VaultCryptoAndEnvelopeTest {

    @Test
    fun `encrypt and decrypt round-trip arbitrary and empty payloads with random IV`() {
        val dek = VaultCryptoEngine.generateDek()
        assertEquals(32, dek.size)

        val plain = "Club Sim +852 9123 4567 保号密钥".encodeToByteArray()
        val aad = "memo-v1".encodeToByteArray()
        val c1 = VaultCryptoEngine.encrypt(plain, dek, aad)
        val c2 = VaultCryptoEngine.encrypt(plain, dek, aad)

        assertEquals(0x01.toByte(), c1[0])
        assertFalse("Identical plaintexts must use distinct random IVs", c1.contentEquals(c2))
        assertArrayEquals(plain, VaultCryptoEngine.decrypt(c1, dek, aad))
        assertArrayEquals(plain, VaultCryptoEngine.decrypt(c2, dek, aad))

        val emptyCipher = VaultCryptoEngine.encrypt(ByteArray(0), dek)
        assertArrayEquals(ByteArray(0), VaultCryptoEngine.decrypt(emptyCipher, dek))
    }

    @Test
    fun `decrypt rejects tampered ciphertext tampered AAD wrong key and unknown version`() {
        val dek = VaultCryptoEngine.generateDek()
        val wrongDek = VaultCryptoEngine.generateDek()
        val aad = "aad-ok".encodeToByteArray()
        val cipher = VaultCryptoEngine.encrypt("top-secret".encodeToByteArray(), dek, aad)

        // 1. Tamper last byte (GCM tag)
        val tampered = cipher.copyOf().also { it[it.lastIndex] = (it.last().toInt() xor 0x01).toByte() }
        expectSecurityFailure { VaultCryptoEngine.decrypt(tampered, dek, aad) }

        // 2. Wrong AAD
        expectSecurityFailure { VaultCryptoEngine.decrypt(cipher, dek, "aad-bad".encodeToByteArray()) }

        // 3. Wrong DEK
        expectSecurityFailure { VaultCryptoEngine.decrypt(cipher, wrongDek, aad) }

        // 4. Unknown version byte
        val badVer = cipher.copyOf().also { it[0] = 0x7F }
        try {
            VaultCryptoEngine.decrypt(badVer, dek, aad)
            fail("Expected IllegalArgumentException for unsupported envelope version")
        } catch (_: IllegalArgumentException) {
            // expected
        }
    }

    @Test
    fun `RecoveryCodeCodec generates unambiguous 24-char code and normalizes flexible input`() {
        val forbidden = setOf('0', 'O', '1', 'I', 'L')
        repeat(20) {
            val code = RecoveryCodeCodec.generate()
            assertTrue("Unexpected format: $code", code.matches(Regex("^PCAT(-[2-9A-HJ-KM-NP-Z]{4}){6}$")))
            val body = code.removePrefix("PCAT-").replace("-", "")
            assertEquals(24, body.length)
            assertTrue(body.none { it in forbidden })
            assertEquals(code, RecoveryCodeCodec.normalize(code.lowercase().replace("-", " ")))
            assertEquals(code, RecoveryCodeCodec.normalize("  " + code.lowercase().replace("-", "") + " "))
        }

        assertNull(RecoveryCodeCodec.normalize("PCAT-0000-1111-OOOO-IIII-LLLL-2345"))
        assertNull(RecoveryCodeCodec.normalize("PCAT-ABCD-EFGH"))
        assertNull(RecoveryCodeCodec.normalize("WRONG-2345-6789-ABCD-EFGH-JKMN-PQRS"))
    }

    @Test
    fun `VaultKeyEnvelope wraps same DEK across recovery code and PIN slots and enforces PIN lockout`() {
        val dek = VaultCryptoEngine.generateDek()
        val recoveryCode = RecoveryCodeCodec.generate()
        val pin = "582941"

        val recSlot = VaultKeyEnvelope.wrapDekWithSecret(dek, recoveryCode.toCharArray(), iterations = 12_000)
        val pinSlot = VaultKeyEnvelope.wrapDekWithSecret(dek, pin.toCharArray(), iterations = 12_000)

        val normalizedInput = RecoveryCodeCodec.normalize(recoveryCode.lowercase().replace("-", ""))
        assertNotNull(normalizedInput)
        assertArrayEquals(dek, VaultKeyEnvelope.unwrapDekWithSecret(recSlot, normalizedInput!!.toCharArray()))
        assertArrayEquals(dek, VaultKeyEnvelope.unwrapDekWithSecret(pinSlot, pin.toCharArray()))

        expectSecurityFailure {
            VaultKeyEnvelope.unwrapDekWithSecret(pinSlot, "582940".toCharArray())
        }

        assertEquals(0L, VaultKeyEnvelope.evaluatePinLockout(failedAttempts = 4, lastFailedAtMs = 1_000L, nowMs = 2_000L))
        assertEquals(25_000L, VaultKeyEnvelope.evaluatePinLockout(failedAttempts = 5, lastFailedAtMs = 1_000L, nowMs = 6_000L))
        assertEquals(0L, VaultKeyEnvelope.evaluatePinLockout(failedAttempts = 5, lastFailedAtMs = 1_000L, nowMs = 31_500L))
        assertEquals(110_000L, VaultKeyEnvelope.evaluatePinLockout(failedAttempts = 10, lastFailedAtMs = 1_000L, nowMs = 11_000L))
    }

    @Test
    fun `VaultSessionManager flushes dirty draft before zeroing DEK and respects one-shot picker suppression`() = runTest {
        var shreddedCount = 0
        val session = VaultSessionManager(onShredTempFiles = { shreddedCount++ })
        assertFalse(session.isUnlocked.value)

        val rawDek = ByteArray(32) { (it + 1).toByte() }
        session.unlockWithDek(rawDek)
        assertTrue(session.isUnlocked.value)

        var flushedKeySnapshot: ByteArray? = null
        session.registerPreLockFlush { activeDek ->
            assertTrue("DEK must still be non-zero during pre-lock flush", activeDek.any { it != 0.toByte() })
            flushedKeySnapshot = activeDek.copyOf()
        }

        // System picker suppression prevents background timeout once, then clears
        session.suppressAutoLockForSystemUi(durationMs = 120_000L, nowElapsedMs = 10_000L)
        assertFalse(
            session.shouldAutoLockOnResume(backgroundedAtElapsedMs = 10_500L, nowElapsedMs = 90_000L, graceSeconds = 60)
        )
        // Second resume without suppression locks when elapsed >= graceSeconds
        assertTrue(
            session.shouldAutoLockOnResume(backgroundedAtElapsedMs = 10_000L, nowElapsedMs = 75_000L, graceSeconds = 60)
        )
        assertFalse(
            session.shouldAutoLockOnResume(backgroundedAtElapsedMs = 10_000L, nowElapsedMs = 40_000L, graceSeconds = 60)
        )
        assertTrue(
            session.shouldAutoLockOnResume(backgroundedAtElapsedMs = 10_000L, nowElapsedMs = 10_100L, graceSeconds = 0)
        )

        // Explicit lockNow (e.g. ACTION_SCREEN_OFF) flushes draft, zeros DEK, and shreds temp dirs even if suppressed
        session.suppressAutoLockForSystemUi(durationMs = 120_000L, nowElapsedMs = 100_000L)
        session.lockNow()

        assertFalse(session.isUnlocked.value)
        assertArrayEquals(rawDek, flushedKeySnapshot)
        assertEquals(1, shreddedCount)
        try {
            session.withDek { it.size }
            fail("Expected IllegalStateException after lockNow()")
        } catch (_: IllegalStateException) {
            // expected
        }
    }

    @Test
    fun `concurrent lockNow calls invoke pre-lock flush at most once preventing duplicate drafts`() = runTest {
        val session = VaultSessionManager()
        session.unlockWithDek(ByteArray(32) { 0x42 })

        var flushCount = 0
        session.registerPreLockFlush {
            delay(40)
            flushCount++
        }

        val job1 = async { session.lockNow() }
        val job2 = async { session.lockNow() }
        job1.await()
        job2.await()

        assertEquals("Concurrent lockNow() must flush dirty draft exactly once", 1, flushCount)
        assertFalse(session.isUnlocked.value)
    }

    private fun expectSecurityFailure(block: () -> Unit) {
        try {
            block()
            fail("Expected GeneralSecurityException")
        } catch (_: GeneralSecurityException) {
            // expected
        }
    }
}
