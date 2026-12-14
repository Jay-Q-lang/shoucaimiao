package com.shoucaimiao.app.domain.vault

import com.shoucaimiao.app.data.vault.VaultPayloadCodec
import com.shoucaimiao.app.data.vault.crypto.VaultCryptoEngine
import com.shoucaimiao.app.domain.model.AttachmentKind
import com.shoucaimiao.app.domain.model.MemoAttachmentMeta
import com.shoucaimiao.app.domain.model.MemoCategory
import com.shoucaimiao.app.domain.model.MemoPublicZone
import com.shoucaimiao.app.domain.model.MemoSecretZone
import com.shoucaimiao.app.domain.model.MemoTemplate
import com.shoucaimiao.app.domain.model.ResolvedLanguage
import com.shoucaimiao.app.domain.model.SecretField
import com.shoucaimiao.app.domain.model.VaultMemo
import com.shoucaimiao.app.domain.model.VaultMemoPayloadV1
import com.shoucaimiao.app.domain.model.VaultSortOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiRedactionAndOrganizerTest {

    private val cjkRegex = Regex("[\\u4e00-\\u9fff]")

    @Test
    fun `LocalRedactor redacts PII in publicZone restores cleanly and completely blocks secretZone and sensitive attachments`() {
        val secretPass = "UltraSecret#998877"
        val secretPuk = "PUK-76543210"
        val memo = VaultMemo(
            id = 42L,
            linkedSubscriptionId = 7L,
            isPinned = true,
            createdAtEpochMs = 1_700_000_000_000L,
            updatedAtEpochMs = 1_700_000_500_000L,
            publicZone = MemoPublicZone(
                title = "Club Sim +852 9123 4567 保号笔记",
                category = MemoCategory.SIM,
                tags = listOf("港卡", "保号"),
                body = "绑定邮箱 jay.test@example.com，扣费卡号 4111 2222 3333 4444，备用接口密钥 sk-live-9f8e7d6c5b4a3210fedcba987654，内地联络 13812345678。"
            ),
            secretZone = MemoSecretZone(
                secretFields = listOf(
                    SecretField(id = "s1", label = "登录密码", value = secretPass, isMasked = true),
                    SecretField(id = "s2", label = "PUK 码", value = secretPuk, isMasked = true)
                )
            ),
            attachments = listOf(
                MemoAttachmentMeta(
                    id = "att-secret-qr",
                    displayName = "clubsim_esim_secret_qr.png",
                    mimeType = "image/png",
                    kind = AttachmentKind.IMAGE,
                    sizeBytes = 128_000L,
                    addedAtEpochMs = 1_700_000_100_000L,
                    note = "绝密二维码",
                    isSensitive = true
                ),
                MemoAttachmentMeta(
                    id = "att-public-bill",
                    displayName = "2026_annual_receipt.pdf",
                    mimeType = "application/pdf",
                    kind = AttachmentKind.PDF,
                    sizeBytes = 256_000L,
                    addedAtEpochMs = 1_700_000_200_000L,
                    note = "年度账单",
                    isSensitive = false
                )
            )
        )

        val result = LocalRedactor.sanitize(memo)
        val sanitized = result.sanitized
        val dump = sanitized.toString()

        // 1. Zero secretZone or sensitive attachment leak
        assertFalse(dump.contains(secretPass))
        assertFalse(dump.contains(secretPuk))
        assertFalse(dump.contains("clubsim_esim_secret_qr.png"))
        assertTrue(sanitized.nonSensitiveAttachmentNames.contains("2026_annual_receipt.pdf"))

        // 2. Public PII replaced by placeholders
        assertFalse(sanitized.redactedTitle.contains("9123"))
        assertFalse(sanitized.redactedBody.contains("jay.test@example.com"))
        assertFalse(sanitized.redactedBody.contains("4111"))
        assertFalse(sanitized.redactedBody.contains("sk-live-9f8e7d6c5b4a3210fedcba987654"))
        assertFalse(sanitized.redactedBody.contains("13812345678"))
        assertTrue(sanitized.redactedTitle.contains("[PHONE_"))
        assertTrue(sanitized.redactedBody.contains("[EMAIL_"))
        assertTrue(sanitized.redactedBody.contains("[ID_"))
        assertTrue(sanitized.redactedBody.contains("[TOKEN_"))

        // 3. Round-trip local restoration after AI re-orders text
        val aiReformatted = "号码：${sanitized.redactedTitle} | 详情：${sanitized.redactedBody}"
        val restored = LocalRedactor.restore(aiReformatted, result.placeholderMap)
        assertTrue(restored.contains("+852 9123 4567"))
        assertTrue(restored.contains("jay.test@example.com"))
        assertTrue(restored.contains("4111 2222 3333 4444"))
        assertTrue(restored.contains("sk-live-9f8e7d6c5b4a3210fedcba987654"))
        assertTrue(restored.contains("13812345678"))
    }

    @Test
    fun `LocalRedactor preserves newlines between adjacent phone numbers and redacts US UK JP formats`() {
        val multilineBody = """
            港号：+852 9123 4567
            13812345678
            美区客服：+1 800-555-0199
            英区客服：+44 20 7946 0958
            日区客服：+81 3 1234 5678
        """.trimIndent()
        val memo = VaultMemo(
            id = 99L,
            createdAtEpochMs = 1_000L,
            updatedAtEpochMs = 1_000L,
            publicZone = MemoPublicZone(title = "多国号码测试", body = multilineBody)
        )

        val res = LocalRedactor.sanitize(memo)
        val redacted = res.sanitized.redactedBody

        // Must preserve exact line count (5 lines) and leak zero trailing digits of line-2 mobile number
        assertEquals(5, redacted.lines().size)
        assertFalse("Must not leak partial mobile suffix across newline: $redacted", redacted.contains("2345678"))
        assertFalse("Must redact US toll-free: $redacted", redacted.contains("555-0199"))
        assertFalse("Must redact UK phone: $redacted", redacted.contains("7946"))
        assertFalse("Must redact JP phone: $redacted", redacted.contains("1234 5678"))
        assertEquals(multilineBody, LocalRedactor.restore(redacted, res.placeholderMap))
    }

    @Test
    fun `VaultPayloadCodec encrypts memo payload leaving zero plaintext title or secret in SQLite blob`() {
        val dek = VaultCryptoEngine.generateDek()
        val payload = VaultMemoPayloadV1(
            publicZone = MemoPublicZone(
                title = "Netflix 土区家庭车",
                category = MemoCategory.ACCOUNT,
                tags = listOf("影音"),
                body = "每年12月续费"
            ),
            secretZone = MemoSecretZone(
                secretFields = listOf(SecretField("1", "Password", "MyNetflixPass!2026", true))
            ),
            attachments = emptyList()
        )

        val encryptedBlob = VaultPayloadCodec.encodeAndEncrypt(payload, dek)
        val rawAsUtf8 = encryptedBlob.decodeToString()
        assertFalse("SQLite blob must never leak title", rawAsUtf8.contains("Netflix"))
        assertFalse("SQLite blob must never leak secret", rawAsUtf8.contains("MyNetflixPass"))

        val decoded = VaultPayloadCodec.decryptAndDecode(encryptedBlob, dek)
        assertEquals(payload, decoded)
    }

    @Test
    fun `VaultMemoOrganizer creates bilingual templates filters sorts and never leaks secrets in preview`() {
        for (tpl in MemoTemplate.entries) {
            val enDraft = VaultMemoOrganizer.createFromTemplate(tpl, ResolvedLanguage.EN, linkedSubscriptionId = 9L)
            assertEquals(9L, enDraft.linkedSubscriptionId)
            for (field in enDraft.secretFields) {
                assertFalse("EN template leaked CJK in ${field.label}", cjkRegex.containsMatchIn(field.label))
            }
            val zhDraft = VaultMemoOrganizer.createFromTemplate(tpl, ResolvedLanguage.ZH, linkedSubscriptionId = null)
            if (tpl == MemoTemplate.ACCOUNT) {
                assertTrue(zhDraft.secretFields.size >= 2)
                assertEquals(MemoCategory.ACCOUNT, zhDraft.category)
            }
            if (tpl == MemoTemplate.SIM) {
                assertEquals(MemoCategory.SIM, zhDraft.category)
            }
        }

        val m1 = VaultMemo(
            id = 1L,
            linkedSubscriptionId = null,
            isPinned = false,
            createdAtEpochMs = 1_000L,
            updatedAtEpochMs = 5_000L,
            publicZone = MemoPublicZone(title = "Apple ID 美区", category = MemoCategory.ACCOUNT, body = ""),
            secretZone = MemoSecretZone(listOf(SecretField("f1", "Password", "HiddenAppleSecret99", true)))
        )
        val m2 = VaultMemo(
            id = 2L,
            linkedSubscriptionId = 10L,
            isPinned = true,
            createdAtEpochMs = 2_000L,
            updatedAtEpochMs = 3_000L,
            publicZone = MemoPublicZone(title = "Club Sim", category = MemoCategory.SIM, tags = listOf("HK"), body = "每年 15 HKD 保号"),
            secretZone = MemoSecretZone()
        )
        val m3 = VaultMemo(
            id = 3L,
            linkedSubscriptionId = 11L,
            isPinned = false,
            createdAtEpochMs = 4_000L,
            updatedAtEpochMs = 4_000L,
            publicZone = MemoPublicZone(title = "宽带合同", category = MemoCategory.DOCUMENT, body = "电信千兆"),
            attachments = listOf(
                MemoAttachmentMeta("a1", "contract_2026.pdf", "application/pdf", AttachmentKind.PDF, 1024L, 4_000L)
            )
        )

        // Safe preview never leaks m1's secret value even though body is blank
        assertFalse(VaultMemoOrganizer.safePreviewText(m1).contains("HiddenAppleSecret99"))

        // Pinned always first, then sort order
        val byUpdated = VaultMemoOrganizer.filterAndSort(
            memos = listOf(m1, m2, m3),
            categoryFilter = null,
            onlyLinked = false,
            linkedSubId = null,
            query = "",
            sortOrder = VaultSortOrder.UPDATED_DESC
        )
        assertEquals(listOf(2L, 1L, 3L), byUpdated.map { it.id })

        val byCreated = VaultMemoOrganizer.filterAndSort(
            memos = listOf(m1, m2, m3),
            categoryFilter = null,
            onlyLinked = false,
            linkedSubId = null,
            query = "",
            sortOrder = VaultSortOrder.CREATED_DESC
        )
        assertEquals(listOf(2L, 3L, 1L), byCreated.map { it.id })

        // Filter only linked
        val linkedOnly = VaultMemoOrganizer.filterAndSort(
            memos = listOf(m1, m2, m3),
            categoryFilter = null,
            onlyLinked = true,
            linkedSubId = null,
            query = "",
            sortOrder = VaultSortOrder.UPDATED_DESC
        )
        assertEquals(listOf(2L, 3L), linkedOnly.map { it.id })

        // Search by attachment filename matches m3, search by raw secret value does NOT match m1!
        val searchPdf = VaultMemoOrganizer.filterAndSort(
            memos = listOf(m1, m2, m3),
            categoryFilter = null,
            onlyLinked = false,
            linkedSubId = null,
            query = "contract_2026",
            sortOrder = VaultSortOrder.UPDATED_DESC
        )
        assertEquals(listOf(3L), searchPdf.map { it.id })

        val searchSecretValue = VaultMemoOrganizer.filterAndSort(
            memos = listOf(m1, m2, m3),
            categoryFilter = null,
            onlyLinked = false,
            linkedSubId = null,
            query = "HiddenAppleSecret99",
            sortOrder = VaultSortOrder.UPDATED_DESC
        )
        assertTrue("Search must not match raw secret values", searchSecretValue.isEmpty())

        val pwd = VaultMemoOrganizer.generateStrongPassword(16)
        assertEquals(16, pwd.length)
        assertTrue(pwd.any { it.isUpperCase() })
        assertTrue(pwd.any { it.isLowerCase() })
        assertTrue(pwd.any { it.isDigit() })
        assertTrue(pwd.any { !it.isLetterOrDigit() })
    }
}
