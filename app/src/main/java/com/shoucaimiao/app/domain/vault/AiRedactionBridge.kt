package com.shoucaimiao.app.domain.vault

import com.shoucaimiao.app.domain.model.MemoCategory
import com.shoucaimiao.app.domain.model.VaultMemo

/**
 * Compile-time Red/Black Zone AI firewall output:
 * Physically omits MemoSecretZone and all isSensitive == true attachments so secret
 * credentials and private QR codes/IDs can never be passed to an external LLM in v0.2.0+.
 */
data class SanitizedMemoForAi(
    val memoId: Long,
    val linkedSubscriptionId: Long?,
    val category: MemoCategory,
    val tags: List<String>,
    val redactedTitle: String,
    val redactedBody: String,
    val nonSensitiveAttachmentNames: List<String>
)

data class RedactionResult(
    val sanitized: SanitizedMemoForAi,
    val placeholderMap: Map<String, String>
)

/**
 * Physical boundary contract for v0.2.0 Subscription AI Photo/Screenshot capture:
 * Subscription bill OCR/LLM images must use cacheDir/ai_capture_tmp/ and never touch vault_blobs/.
 */
object SubscriptionCaptureContract {
    const val AI_TEMP_CAPTURE_SUBDIR = "ai_capture_tmp"
    const val VAULT_ENCRYPTED_BLOBS_SUBDIR = "vault_blobs"
}

object LocalRedactor {

    private val EMAIL_REGEX = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private val TOKEN_REGEX = Regex(
        "\\b(?:(?:sk|pk|rk|ghp|gho|glpat|AKIA|AIza)[-_A-Za-z0-9]{16,}|(?=[A-Za-z0-9_-]*[A-Za-z])(?=[A-Za-z0-9_-]*\\d)[A-Za-z0-9_-]{24,})\\b"
    )
    private val CARD_OR_ID_REGEX = Regex("(?<![+\\d])(?:\\d[ -]?){12,18}\\d(?!\\d)")
    private val PHONE_REGEX = Regex(
        "(?:\\+\\d{1,3}(?:[ \\t-]\\d{1,4}){2,4}(?!\\d)|(?<!\\d)1[3-9]\\d(?:[ \\t-]?\\d{4}){2}(?!\\d))"
    )
    private val PLACEHOLDER_REGEX = Regex("\\[(?:EMAIL|TOKEN|ID|PHONE)_\\d+]")

    fun sanitize(memo: VaultMemo): RedactionResult {
        val forwardMap = LinkedHashMap<String, String>() // original -> placeholder
        val reverseMap = LinkedHashMap<String, String>() // placeholder -> original
        val counters = mutableMapOf<String, Int>()

        fun replaceWithTag(input: String, regex: Regex, tagPrefix: String, predicate: (String) -> Boolean = { true }): String {
            return regex.replace(input) { match ->
                val raw = match.value
                if (!predicate(raw)) {
                    raw
                } else {
                    forwardMap.getOrPut(raw) {
                        val nextIdx = (counters[tagPrefix] ?: 0) + 1
                        counters[tagPrefix] = nextIdx
                        val token = "[${tagPrefix}_$nextIdx]"
                        reverseMap[token] = raw
                        token
                    }
                }
            }
        }

        fun redactField(text: String): String {
            var current = text
            current = replaceWithTag(current, EMAIL_REGEX, "EMAIL")
            current = replaceWithTag(current, TOKEN_REGEX, "TOKEN")
            current = replaceWithTag(current, CARD_OR_ID_REGEX, "ID") { candidate ->
                val digitCount = candidate.count { it.isDigit() }
                digitCount in 13..19
            }
            current = replaceWithTag(current, PHONE_REGEX, "PHONE") { candidate ->
                val digits = candidate.count { it.isDigit() }
                digits in 8..15
            }
            return current
        }

        val redactedTitle = redactField(memo.publicZone.title)
        val redactedBody = redactField(memo.publicZone.body)
        val safeAttachments = memo.attachments
            .filter { !it.isSensitive }
            .map { redactField(it.displayName) }

        return RedactionResult(
            sanitized = SanitizedMemoForAi(
                memoId = memo.id,
                linkedSubscriptionId = memo.linkedSubscriptionId,
                category = memo.publicZone.category,
                tags = memo.publicZone.tags,
                redactedTitle = redactedTitle,
                redactedBody = redactedBody,
                nonSensitiveAttachmentNames = safeAttachments
            ),
            placeholderMap = reverseMap
        )
    }

    fun restore(redactedText: String, placeholderMap: Map<String, String>): String {
        if (placeholderMap.isEmpty() || redactedText.isEmpty()) return redactedText
        return PLACEHOLDER_REGEX.replace(redactedText) { match ->
            placeholderMap[match.value] ?: match.value
        }
    }
}
