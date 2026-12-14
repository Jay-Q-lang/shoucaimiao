package com.shoucaimiao.app.domain.vault

import com.shoucaimiao.app.domain.model.MemoCategory
import com.shoucaimiao.app.domain.model.MemoTemplate
import com.shoucaimiao.app.domain.model.ResolvedLanguage
import com.shoucaimiao.app.domain.model.SecretField
import com.shoucaimiao.app.domain.model.VaultMemo
import com.shoucaimiao.app.domain.model.VaultMemoDraft
import com.shoucaimiao.app.domain.model.VaultSortOrder
import java.security.SecureRandom
import java.util.UUID

object VaultMemoOrganizer {

    private const val UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    private const val LOWER = "abcdefghijkmnopqrstuvwxyz"
    private const val DIGITS = "23456789"
    private const val SYMBOLS = "!@#$%&*+-=?"
    private const val ALL_PASSWORD_CHARS = UPPER + LOWER + DIGITS + SYMBOLS
    private val secureRandom = SecureRandom()

    fun createFromTemplate(
        template: MemoTemplate,
        language: ResolvedLanguage,
        linkedSubscriptionId: Long? = null
    ): VaultMemoDraft {
        val isEn = language == ResolvedLanguage.EN
        return when (template) {
            MemoTemplate.BLANK -> VaultMemoDraft(
                category = MemoCategory.OTHER,
                linkedSubscriptionId = linkedSubscriptionId
            )

            MemoTemplate.ACCOUNT -> VaultMemoDraft(
                category = MemoCategory.ACCOUNT,
                linkedSubscriptionId = linkedSubscriptionId,
                secretFields = listOf(
                    SecretField(
                        id = UUID.randomUUID().toString(),
                        label = if (isEn) "Username / Email" else "登录账号 / 邮箱",
                        value = "",
                        isMasked = false
                    ),
                    SecretField(
                        id = UUID.randomUUID().toString(),
                        label = if (isEn) "Password" else "登录密码",
                        value = "",
                        isMasked = true
                    ),
                    SecretField(
                        id = UUID.randomUUID().toString(),
                        label = if (isEn) "2FA / Backup Code" else "2FA / 备用恢复码",
                        value = "",
                        isMasked = true
                    )
                )
            )

            MemoTemplate.SIM -> VaultMemoDraft(
                category = MemoCategory.SIM,
                linkedSubscriptionId = linkedSubscriptionId,
                secretFields = listOf(
                    SecretField(
                        id = UUID.randomUUID().toString(),
                        label = if (isEn) "Phone Number" else "手机号码",
                        value = "",
                        isMasked = false
                    ),
                    SecretField(
                        id = UUID.randomUUID().toString(),
                        label = if (isEn) "SIM PIN / PUK" else "PIN / PUK 码",
                        value = "",
                        isMasked = true
                    ),
                    SecretField(
                        id = UUID.randomUUID().toString(),
                        label = if (isEn) "Account Password" else "服务密码 / 登录密码",
                        value = "",
                        isMasked = true
                    )
                )
            )

            MemoTemplate.DOCUMENT -> VaultMemoDraft(
                category = MemoCategory.DOCUMENT,
                linkedSubscriptionId = linkedSubscriptionId,
                secretFields = emptyList()
            )
        }
    }

    /**
     * Returns a single/two-line safe card summary derived strictly from publicZone.
     * Never exposes secretZone values.
     */
    fun safePreviewText(memo: VaultMemo): String {
        val summary = memo.publicZone.aiSummary.trim()
        if (summary.isNotEmpty()) return summary
        return memo.publicZone.body
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(" · ")
            .take(120)
    }

    fun filterAndSort(
        memos: List<VaultMemo>,
        categoryFilter: MemoCategory?,
        onlyLinked: Boolean,
        linkedSubId: Long?,
        query: String,
        sortOrder: VaultSortOrder
    ): List<VaultMemo> {
        val q = query.trim().lowercase()
        return memos
            .asSequence()
            .filter { memo ->
                categoryFilter == null || memo.publicZone.category == categoryFilter
            }
            .filter { memo ->
                !onlyLinked || memo.linkedSubscriptionId != null
            }
            .filter { memo ->
                linkedSubId == null || memo.linkedSubscriptionId == linkedSubId
            }
            .filter { memo ->
                if (q.isEmpty()) {
                    true
                } else {
                    memo.publicZone.title.lowercase().contains(q) ||
                        memo.publicZone.body.lowercase().contains(q) ||
                        memo.publicZone.aiSummary.lowercase().contains(q) ||
                        memo.publicZone.tags.any { it.lowercase().contains(q) } ||
                        memo.secretZone.secretFields.any { it.label.lowercase().contains(q) } ||
                        memo.attachments.any {
                            it.displayName.lowercase().contains(q) || it.note.lowercase().contains(q)
                        }
                }
            }
            .sortedWith(
                compareByDescending<VaultMemo> { it.isPinned }
                    .thenByDescending {
                        when (sortOrder) {
                            VaultSortOrder.UPDATED_DESC -> it.updatedAtEpochMs
                            VaultSortOrder.CREATED_DESC -> it.createdAtEpochMs
                        }
                    }
                    .thenByDescending { it.id }
            )
            .toList()
    }

    fun generateStrongPassword(length: Int = 16): String {
        val safeLen = length.coerceIn(8, 64)
        val chars = CharArray(safeLen)
        chars[0] = UPPER[secureRandom.nextInt(UPPER.length)]
        chars[1] = LOWER[secureRandom.nextInt(LOWER.length)]
        chars[2] = DIGITS[secureRandom.nextInt(DIGITS.length)]
        chars[3] = SYMBOLS[secureRandom.nextInt(SYMBOLS.length)]
        for (i in 4 until safeLen) {
            chars[i] = ALL_PASSWORD_CHARS[secureRandom.nextInt(ALL_PASSWORD_CHARS.length)]
        }
        for (i in safeLen - 1 downTo 1) {
            val j = secureRandom.nextInt(i + 1)
            val tmp = chars[i]
            chars[i] = chars[j]
            chars[j] = tmp
        }
        return String(chars)
    }
}
