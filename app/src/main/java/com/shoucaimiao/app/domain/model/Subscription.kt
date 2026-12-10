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

        fun normalizeCategory(raw: String): String {
            val trimmed = raw.trim()
            return when {
                trimmed.isEmpty() -> "其他"
                trimmed == "影音娱乐" -> "影视娱乐"
                else -> trimmed
            }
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

        fun yuanToCents(yuanText: String): Long? {
            val trimmed = yuanText.trim()
            if (trimmed.isEmpty()) return null
            val bd = trimmed.toBigDecimalOrNull() ?: return null
            if (bd < BigDecimal.ZERO) return null
            return bd.multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
        }
    }
}
