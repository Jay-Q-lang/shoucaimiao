package com.shoucaimiao.app.domain.model

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate

data class Subscription(
    val id: Long = 0L,
    val name: String,
    val category: String,
    val priceCents: Long,
    val currency: String = "CNY",
    val cycleType: CycleType,
    val customCycleDays: Int? = null,
    val startDate: LocalDate? = null,
    val nextDueDate: LocalDate,
    val anchorDay: Int = nextDueDate.dayOfMonth,
    val autoRenew: Boolean = true,
    val isTrial: Boolean = false,
    val trialEndDate: LocalDate? = null,
    val payMethod: String = "",
    val cancelPath: String = "",
    val note: String = "",
    val status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
    val pendingConfirm: Boolean = false,
    val pendingConfirmDueDate: LocalDate? = null,
    val snoozedUntil: Instant? = null,
    val source: SubscriptionSource = SubscriptionSource.MANUAL,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now()
) {
    val effectiveDueDate: LocalDate
        get() = if (isTrial && trialEndDate != null) trialEndDate else nextDueDate

    val priceYuan: BigDecimal
        get() = BigDecimal.valueOf(priceCents).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)

    val formattedPrice: String
        get() {
            val stripped = priceYuan.stripTrailingZeros()
            return if (stripped.scale() <= 0) {
                stripped.toPlainString()
            } else {
                priceYuan.toPlainString()
            }
        }

    companion object {
        val DEFAULT_CATEGORIES = listOf(
            "影视娱乐",
            "手机号/通信",
            "AI服务",
            "效率工具",
            "云存储",
            "游戏会员",
            "网络/服务器",
            "生活购物",
            "阅读学习",
            "其他"
        )

        val PRESET_ENGLISH_LABELS: Map<String, String> = linkedMapOf(
            "影视娱乐" to "Entertainment",
            "手机号/通信" to "Mobile & SIM",
            "AI服务" to "AI Services",
            "效率工具" to "Productivity",
            "云存储" to "Cloud Storage",
            "游戏会员" to "Gaming",
            "网络/服务器" to "Network & VPS",
            "生活购物" to "Shopping & Life",
            "阅读学习" to "Reading & Study",
            "其他" to "Other"
        )

        private val ENGLISH_TO_CANONICAL: Map<String, String> = buildMap {
            for ((canonicalZh, enLabel) in PRESET_ENGLISH_LABELS) {
                put(enLabel.lowercase(), canonicalZh)
            }
            put("streaming & media", "影视娱乐")
            put("phone & sim", "手机号/通信")
            put("ai service", "AI服务")
            put("lifestyle & shopping", "生活购物")
            put("reading & learning", "阅读学习")
            put("others", "其他")
        }

        fun normalizeCategory(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return "其他"
            if (trimmed == "影音娱乐") return "影视娱乐"
            val fromEnglish = ENGLISH_TO_CANONICAL[trimmed.lowercase()]
            return fromEnglish ?: trimmed
        }

        fun resolveFilterCategories(existingCategories: Iterable<String>): List<String> {
            val baseWithoutOther = DEFAULT_CATEGORIES.filter { it != "其他" }
            val result = LinkedHashSet<String>(baseWithoutOther)
            for (raw in existingCategories) {
                val normalized = normalizeCategory(raw)
                if (normalized != "其他") {
                    result.add(normalized)
                }
            }
            result.add("其他")
            return result.toList()
        }

        private val MAX_YUAN_FOR_LONG_CENTS = BigDecimal("92233720368547758.07")

        fun yuanToCents(yuanText: String): Long? {
            val trimmed = yuanText.trim()
            if (trimmed.isEmpty()) return null
            val bd = trimmed.toBigDecimalOrNull() ?: return null
            if (bd < BigDecimal.ZERO) return null
            if (bd.compareTo(MAX_YUAN_FOR_LONG_CENTS) > 0) return null
            return try {
                bd.multiply(BigDecimal.valueOf(100))
                    .setScale(0, RoundingMode.HALF_UP)
                    .longValueExact()
            } catch (_: ArithmeticException) {
                null
            }
        }
    }
}
