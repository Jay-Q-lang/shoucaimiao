package com.shoucaimiao.app.data.backup

import com.shoucaimiao.app.data.vault.AttachmentTooLargeException
import com.shoucaimiao.app.data.vault.VaultBlobStore
import com.shoucaimiao.app.data.vault.VaultFileShredder
import com.shoucaimiao.app.data.vault.crypto.VaultCryptoEngine
import com.shoucaimiao.app.domain.model.AttachmentKind
import com.shoucaimiao.app.domain.model.CycleType
import com.shoucaimiao.app.domain.model.MemoAttachmentMeta
import com.shoucaimiao.app.domain.model.MemoCategory
import com.shoucaimiao.app.domain.model.MemoPublicZone
import com.shoucaimiao.app.domain.model.MemoSecretZone
import com.shoucaimiao.app.domain.model.SecretField
import com.shoucaimiao.app.domain.model.Subscription
import com.shoucaimiao.app.domain.model.SubscriptionSource
import com.shoucaimiao.app.domain.model.SubscriptionStatus
import com.shoucaimiao.app.domain.model.VaultMemo
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.GeneralSecurityException
import java.time.Instant
import java.time.LocalDate

class VaultBlobAndScmBackupTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `VaultFileShredder and VaultBlobStore encrypt blobs bind attachmentId AAD enforce size cap and classify MIME types`() {
        val filesDir = tempFolder.newFolder("files")
        val cacheDir = tempFolder.newFolder("cache")
        val store = VaultBlobStore(filesDir = filesDir, cacheDir = cacheDir, maxAttachmentBytes = 1024L)
        val dek = VaultCryptoEngine.generateDek()

        assertEquals(AttachmentKind.IMAGE, store.classifyKind("image/jpeg", "photo.bin"))
        assertEquals(AttachmentKind.IMAGE, store.classifyKind("application/octet-stream", "esim_qr.PNG"))
        assertEquals(AttachmentKind.PDF, store.classifyKind("application/pdf", "bill.pdf"))
        assertEquals(AttachmentKind.TEXT, store.classifyKind("application/octet-stream", "wireguard.ovpn"))
        assertEquals(AttachmentKind.OTHER, store.classifyKind("application/vnd.openxmlformats-officedocument.wordprocessingml.document", "contract.docx"))

        val plainBytes = "SENSITIVE_ESIM_LPA:1\$rsp.truphone.com\$SECRET123".encodeToByteArray()
        val encFile = store.importPlainBytes(plainBytes, dek, attachmentId = "att-001")
        assertTrue(encFile.exists())
        assertFalse("Encrypted blob on disk must never contain plaintext", encFile.readBytes().decodeToString().contains("truphone"))

        assertArrayEquals(plainBytes, store.readDecryptedBytes("att-001", dek))

        // Swapping filename breaks attachmentId-bound AAD
        val swapped = File(encFile.parentFile, "att-swapped.enc")
        encFile.copyTo(swapped, overwrite = true)
        try {
            store.readDecryptedBytes("att-swapped", dek)
            fail("Expected GeneralSecurityException when attachmentId AAD does not match")
        } catch (_: GeneralSecurityException) {
            // expected
        }

        // Size cap enforcement
        try {
            store.importPlainBytes(ByteArray(1025), dek, attachmentId = "too-big")
            fail("Expected AttachmentTooLargeException")
        } catch (_: AttachmentTooLargeException) {
            // expected
        }

        // Orphan cleanup keeps referenced att-001 and removes att-swapped
        store.deleteOrphanBlobs(setOf("att-001"))
        assertTrue(encFile.exists())
        assertFalse(swapped.exists())

        // Temp file decrypt + shredAllTempDirs
        val tmpPdf = store.decryptToPrivateTempFile("att-001", "receipt.pdf", VaultBlobStore.TEMP_PDF_SUBDIR, dek)
        val camTmp = store.newPrivateCameraTempFile().also { it.writeBytes(ByteArray(64) { 0x5A }) }
        assertTrue(tmpPdf.exists())
        assertTrue(camTmp.exists())
        store.shredAllTempDirs()
        assertFalse(tmpPdf.exists())
        assertFalse(camTmp.exists())

        // Explicit file shredder test
        val standalone = File(cacheDir, "secret.tmp").apply { writeBytes(ByteArray(128) { 0x7F }) }
        VaultFileShredder.shredAndDelete(standalone)
        assertFalse(standalone.exists())
    }

    @Test
    fun `ScmBackupManager streams multi-chunk encrypted archive preserves subscription links rejects tampering and remaps merge UUIDs`() {
        val sub1 = Subscription(
            id = 101L,
            name = "Club Sim 保号",
            category = "手机号/通信",
            priceCents = 1500L,
            currency = "HKD",
            cycleType = CycleType.YEARLY,
            startDate = LocalDate.of(2026, 1, 15),
            nextDueDate = LocalDate.of(2027, 1, 15),
            anchorDay = 15,
            autoRenew = false,
            isTrial = false,
            payMethod = "Octopus",
            cancelPath = "App 内停用",
            note = "每年发短信或买15港币包",
            status = SubscriptionStatus.ACTIVE,
            pendingConfirm = false,
            source = SubscriptionSource.MANUAL,
            createdAt = Instant.ofEpochMilli(1_700_000_000_000L),
            updatedAt = Instant.ofEpochMilli(1_700_000_000_000L)
        )
        val blob1 = ByteArray(9_500) { (it * 31 + 7).toByte() } // spans 3 chunks at chunkSize=4096
        val blob2 = "PDF-DUMMY-CONTENT-2026".encodeToByteArray()

        val memoLinked = VaultMemo(
            id = 55L,
            linkedSubscriptionId = 101L,
            isPinned = true,
            createdAtEpochMs = 1_700_000_111_000L,
            updatedAtEpochMs = 1_700_000_222_000L,
            publicZone = MemoPublicZone(
                title = "Club Sim 港号档案",
                category = MemoCategory.SIM,
                tags = listOf("eSIM", "HK"),
                body = "保号攻略正文"
            ),
            secretZone = MemoSecretZone(
                secretFields = listOf(SecretField("sf-1", "PUK", "88990011", true))
            ),
            attachments = listOf(
                MemoAttachmentMeta("blob-id-1", "esim.png", "image/png", AttachmentKind.IMAGE, blob1.size.toLong(), 1_700_000_111_000L, "二维码", true),
                MemoAttachmentMeta("blob-id-2", "bill.pdf", "application/pdf", AttachmentKind.PDF, blob2.size.toLong(), 1_700_000_112_000L, "账单", false)
            )
        )
        val memoStandalone = VaultMemo(
            id = 56L,
            linkedSubscriptionId = null,
            isPinned = false,
            createdAtEpochMs = 1_700_000_333_000L,
            updatedAtEpochMs = 1_700_000_444_000L,
            publicZone = MemoPublicZone(title = "独立主密码备忘", category = MemoCategory.ACCOUNT, body = "不绑定任何订阅"),
            secretZone = MemoSecretZone(listOf(SecretField("sf-2", "Master", "Pass!1234", true)))
        )

        val blobsMap = mapOf("blob-id-1" to blob1, "blob-id-2" to blob2)
        val out = ByteArrayOutputStream()
        ScmBackupManager.exportScm(
            output = out,
            passphrase = "Correct-Horse-Battery-99".toCharArray(),
            subscriptions = listOf(sub1),
            memos = listOf(memoLinked, memoStandalone),
            blobReader = { id -> blobsMap.getValue(id) },
            appVersion = "0.1.4",
            iterations = 12_000,
            chunkSize = 4_096 // forces multi-chunk AEAD framing
        )

        val scmBytes = out.toByteArray()
        assertEquals("SCM1", scmBytes.copyOfRange(0, 4).decodeToString())
        assertFalse("Ciphertext must not leak memo title", scmBytes.decodeToString().contains("Club Sim"))

        // 1. Successful round-trip import
        val imported = ScmBackupManager.importScm(
            input = ByteArrayInputStream(scmBytes),
            passphrase = "Correct-Horse-Battery-99".toCharArray()
        ).getOrThrow()

        assertEquals(1, imported.subscriptions.size)
        assertEquals("Club Sim 保号", imported.subscriptions[0].subscription.name)
        assertEquals(2, imported.memos.size)
        val impLinked = imported.memos[0]
        assertEquals(imported.subscriptions[0].exportKey, impLinked.linkedSubscriptionExportKey)
        assertEquals("88990011", impLinked.memo.secretZone.secretFields[0].value)
        assertArrayEquals(blob1, imported.blobs.getValue("blob-id-1"))
        assertArrayEquals(blob2, imported.blobs.getValue("blob-id-2"))
        assertEquals(null, imported.memos[1].linkedSubscriptionExportKey)

        // 2. Wrong passphrase rejected
        val wrongPass = ScmBackupManager.importScm(
            input = ByteArrayInputStream(scmBytes),
            passphrase = "Wrong-Passphrase-99".toCharArray()
        )
        assertTrue(wrongPass.isFailure)

        // 3. Truncated stream (missing final chunk) rejected
        val truncated = scmBytes.copyOfRange(0, scmBytes.size - 120)
        val truncRes = ScmBackupManager.importScm(
            input = ByteArrayInputStream(truncated),
            passphrase = "Correct-Horse-Battery-99".toCharArray()
        )
        assertTrue(truncRes.isFailure)

        // 4. Flipped byte in middle ciphertext rejected
        val tampered = scmBytes.copyOf().also { it[scmBytes.size / 2] = (it[scmBytes.size / 2].toInt() xor 0xFF).toByte() }
        val tamperRes = ScmBackupManager.importScm(
            input = ByteArrayInputStream(tampered),
            passphrase = "Correct-Horse-Battery-99".toCharArray()
        )
        assertTrue(tamperRes.isFailure)

        // 5. Merge UUID remapping prevents two merged imports from sharing blob IDs on disk
        val remapped1 = ScmBackupManager.remapAttachmentIdsForMerge(imported)
        val remapped2 = ScmBackupManager.remapAttachmentIdsForMerge(imported)
        val newIdA = remapped1.memos[0].memo.attachments[0].id
        val newIdB = remapped2.memos[0].memo.attachments[0].id
        assertNotEquals("blob-id-1", newIdA)
        assertNotEquals(newIdA, newIdB)
        assertArrayEquals(blob1, remapped1.blobs.getValue(newIdA))
        assertArrayEquals(blob1, remapped2.blobs.getValue(newIdB))

        // 6. Constant-memory summary verification & atomic staged blob import (rolls back staged blobs on failure without touching existing blobs)
        val summary = ScmBackupManager.verifyAndSummarizeScm(
            input = ByteArrayInputStream(scmBytes),
            passphrase = "Correct-Horse-Battery-99".toCharArray()
        ).getOrThrow()
        assertEquals(1, summary.subscriptionCount)
        assertEquals(2, summary.memoCount)
        assertEquals(2, summary.blobCount)

        val tamperedSummary = ScmBackupManager.verifyAndSummarizeScm(
            input = ByteArrayInputStream(tampered),
            passphrase = "Correct-Horse-Battery-99".toCharArray()
        )
        assertTrue("Summary verification must authenticate every chunk through EOF", tamperedSummary.isFailure)

        val filesDir = tempFolder.newFolder("atomic_files")
        val cacheDir = tempFolder.newFolder("atomic_cache")
        val blobStore = VaultBlobStore(filesDir, cacheDir)
        val dek = VaultCryptoEngine.generateDek()
        val existingPreImportBlob = blobStore.importPlainBytes("EXISTING_USER_PHOTO".encodeToByteArray(), dek, "existing-keep-1")

        // Attempting staged import from corrupted stream fails AND preserves existing user blob untouched with zero leaked staged files
        val failedStage = ScmBackupManager.stageImportIntoBlobStore(
            input = ByteArrayInputStream(tampered),
            passphrase = "Correct-Horse-Battery-99".toCharArray(),
            blobStore = blobStore,
            dek = dek
        )
        assertTrue(failedStage.isFailure)
        assertTrue("Existing user blob must survive failed overwrite import", existingPreImportBlob.exists())
        assertEquals(
            "Failed staged import must clean up any partially written new blobs",
            setOf("existing-keep-1.enc"),
            File(filesDir, VaultBlobStore.BLOBS_SUBDIR).listFiles()?.map { it.name }?.toSet()
        )

        // Successful staged import writes fresh attachment UUIDs directly to disk with zero heap map retention
        val stagedOk = ScmBackupManager.stageImportIntoBlobStore(
            input = ByteArrayInputStream(scmBytes),
            passphrase = "Correct-Horse-Battery-99".toCharArray(),
            blobStore = blobStore,
            dek = dek
        ).getOrThrow()
        assertTrue("Staged import must not retain plaintext blobs in memory map", stagedOk.blobs.isEmpty())
        val stagedAtt1 = stagedOk.memos[0].memo.attachments[0].id
        assertNotEquals("blob-id-1", stagedAtt1)
        assertArrayEquals(blob1, blobStore.readDecryptedBytes(stagedAtt1, dek))
    }
}
