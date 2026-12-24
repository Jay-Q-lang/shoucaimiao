package com.shoucaimiao.app.notification

import com.shoucaimiao.app.domain.logic.DueWindowEvaluator
import com.shoucaimiao.app.domain.logic.SubscriptionSpendSummary
import com.shoucaimiao.app.domain.model.CurrencyCatalog
import com.shoucaimiao.app.domain.model.ExchangeRateTable
import com.shoucaimiao.app.domain.model.ResolvedLanguage
import com.shoucaimiao.app.domain.model.Subscription
import java.time.LocalDate

data class CatNotificationCopy(
    val title: String,
    val body: String,
    val expandedBody: String
)

/**
 * 猫猫语气文案生成器：严格区分「免费试用」「自动续费」「手动续费」三种语气。
 */
object CatCopywriter {

    private data class PriceDisplay(
        val isCny: Boolean,
        val priceText: String,
        val originalDisplay: String,
        val approxCny: String?,
        val titlePriceBadge: String,
        val zhBodyPricePhrase: String,
        val enPricePhrase: String,
        val zhAmountPhrase: String
    )

    private fun formatPriceDisplay(
        subscription: Subscription,
        rateTable: ExchangeRateTable
    ): PriceDisplay {
        val isCny = rateTable.isCny(subscription.currency)
        val priceText = subscription.formattedPrice
        val originalDisplay = CurrencyCatalog.formatOriginalPrice(subscription.priceCents, subscription.currency)
        val approxCny = rateTable.formatApproxCny(subscription.priceCents, subscription.currency)
        return PriceDisplay(
            isCny = isCny,
            priceText = priceText,
            originalDisplay = originalDisplay,
            approxCny = approxCny,
            titlePriceBadge = if (isCny) "¥$priceText" else "$originalDisplay ${approxCny.orEmpty()}".trim(),
            zhBodyPricePhrase = if (isCny) "${priceText}块" else "$originalDisplay（${approxCny.orEmpty()}）",
            enPricePhrase = if (isCny) "¥$priceText" else "$originalDisplay (${approxCny.orEmpty()})",
            zhAmountPhrase = if (isCny) "¥$priceText" else "$originalDisplay（${approxCny.orEmpty()}）"
        )
    }

    private fun formatSpendHint(
        subscription: Subscription,
        spendSummary: SubscriptionSpendSummary?,
        language: ResolvedLanguage
    ): String? {
        if (spendSummary == null || spendSummary.count <= 0) return null
        val totalYuan = CurrencyCatalog.formatAmount(spendSummary.totalCnyCents)
        return if (language == ResolvedLanguage.EN) {
            val suffix = if (subscription.autoRenew) " (worth keeping?)" else ""
            "Paid to date: ${spendSummary.count} payments · ¥$totalYuan total$suffix"
        } else {
            val suffix = if (subscription.autoRenew) "（续前不妨评估一下值不值喵～）" else ""
            "历史累计：已付 ${spendSummary.count} 笔 · 共 ¥$totalYuan$suffix"
        }
    }

    fun buildCopy(
        subscription: Subscription,
        today: LocalDate,
        rateTable: ExchangeRateTable = ExchangeRateTable(),
        language: ResolvedLanguage = ResolvedLanguage.ZH,
        spendSummary: SubscriptionSpendSummary? = null
    ): CatNotificationCopy {
        if (language == ResolvedLanguage.EN) {
            return buildEnglishCopy(subscription, today, rateTable, spendSummary)
        }
        val days = DueWindowEvaluator.daysUntilDue(subscription, today)
        val price = formatPriceDisplay(subscription, rateTable)
        val titlePriceBadge = price.titlePriceBadge
        val bodyPricePhrase = price.zhBodyPricePhrase
        val dayWord = formatDayOffset(days)

        val title = when {
            subscription.isTrial -> "🐱 试用提醒 · ${subscription.name}"
            subscription.autoRenew -> "🐱 自动扣款预警 · ${subscription.name}（$titlePriceBadge）"
            else -> "🐱 到期提醒 · ${subscription.name}（$titlePriceBadge）"
        }

        val body = when {
            subscription.isTrial -> {
                when {
                    days < 0L -> "试用已到期${-days}天啦喵！不想付费快检查有没有取消！"
                    days == 0L -> "试用快结束啦喵！不想付费记得今天取消！"
                    else -> "试用快结束啦喵（${dayWord}到期）！不想付费记得今天取消！"
                }
            }

            subscription.autoRenew -> {
                when {
                    days < 0L -> "主人，已过扣款日${-days}天啦喵（$bodyPricePhrase），快核对一下账单～"
                    else -> "主人，${dayWord}要扣${bodyPricePhrase}啦喵！不想要就赶紧取消～"
                }
            }

            else -> {
                when {
                    days < 0L -> "主人，${subscription.name}已到期${-days}天喵，要续吗？"
                    else -> "主人，${subscription.name}${dayWord}到期喵，要续吗？"
                }
            }
        }

        val extraLines = buildList {
            add(body)
            if (subscription.payMethod.isNotBlank()) {
                add("付款方式：${subscription.payMethod}")
            }
            if (subscription.cancelPath.isNotBlank()) {
                add("取消路径：${subscription.cancelPath}")
            }
            formatSpendHint(subscription, spendSummary, ResolvedLanguage.ZH)?.let(::add)
        }

        return CatNotificationCopy(
            title = title,
            body = body,
            expandedBody = extraLines.joinToString("\n")
        )
    }

    fun buildPendingConfirmCopy(
        subscription: Subscription,
        coveredDueDate: LocalDate,
        rateTable: ExchangeRateTable = ExchangeRateTable(),
        language: ResolvedLanguage = ResolvedLanguage.ZH,
        spendSummary: SubscriptionSpendSummary? = null
    ): CatNotificationCopy {
        val price = formatPriceDisplay(subscription, rateTable)
        val spendHint = formatSpendHint(subscription, spendSummary, language)

        return if (language == ResolvedLanguage.EN) {
            val title = "🐱 Verify Auto-Pay · ${subscription.name} (${price.titlePriceBadge})"
            val body = "Meow! ${subscription.name} passed its billing date and rolled over. Verify if you were charged, or cancel if not worth keeping~"
            val extraLines = buildList {
                add(body)
                add("Previous billing date: $coveredDueDate")
                add("Expected amount: ${price.enPricePhrase}")
                spendHint?.let(::add)
                if (subscription.payMethod.isNotBlank()) {
                    add("Payment: ${subscription.payMethod}")
                }
                if (subscription.cancelPath.isNotBlank()) {
                    add("How to cancel: ${subscription.cancelPath}")
                }
            }
            CatNotificationCopy(title = title, body = body, expandedBody = extraLines.joinToString("\n"))
        } else {
            val title = "🐱 自动扣款待核对 · ${subscription.name}（${price.titlePriceBadge}）"
            val body = "主人，${subscription.name}已过上期扣款日并顺延啦喵！核对一下有没有真的扣款，不想要快去取消～"
            val extraLines = buildList {
                add(body)
                add("上期扣款日：$coveredDueDate")
                add("参考金额：${price.zhAmountPhrase}")
                spendHint?.let(::add)
                if (subscription.payMethod.isNotBlank()) {
                    add("付款方式：${subscription.payMethod}")
                }
                if (subscription.cancelPath.isNotBlank()) {
                    add("取消路径：${subscription.cancelPath}")
                }
            }
            CatNotificationCopy(title = title, body = body, expandedBody = extraLines.joinToString("\n"))
        }
    }

    private fun formatDayOffset(days: Long): String = when (days) {
        0L -> "今天"
        1L -> "明天"
        2L -> "后天"
        3L -> "3天后"
        else -> if (days > 0) "${days}天后" else "已逾期${-days}天"
    }

    private fun buildEnglishCopy(
        subscription: Subscription,
        today: LocalDate,
        rateTable: ExchangeRateTable,
        spendSummary: SubscriptionSpendSummary?
    ): CatNotificationCopy {
        val days = DueWindowEvaluator.daysUntilDue(subscription, today)
        val price = formatPriceDisplay(subscription, rateTable)
        val titlePriceBadge = price.titlePriceBadge
        val bodyPricePhrase = price.enPricePhrase
        val dayWord = formatEnglishDayOffset(days)

        val title = when {
            subscription.isTrial -> "🐱 Trial Alert · ${subscription.name}"
            subscription.autoRenew -> "🐱 Auto-Pay Alert · ${subscription.name} ($titlePriceBadge)"
            else -> "🐱 Renewal Due · ${subscription.name} ($titlePriceBadge)"
        }

        val body = when {
            subscription.isTrial -> when {
                days < 0L -> "Meow! Free trial expired ${-days}d ago! Check if you cancelled to avoid charges!"
                days == 0L -> "Meow! Free trial ends today! Cancel today if you don't want to be charged!"
                else -> "Meow! Free trial ends $dayWord! Remember to cancel if you don't want to pay!"
            }
            subscription.autoRenew -> when {
                days < 0L -> "Meow! Billing date passed ${-days}d ago ($bodyPricePhrase) — please check your statement~"
                else -> "Meow! Auto-pay of $bodyPricePhrase is due $dayWord — cancel now if you don't need it~"
            }
            else -> when {
                days < 0L -> "Meow! ${subscription.name} expired ${-days}d ago — want to renew?"
                else -> "Meow! ${subscription.name} expires $dayWord — want to renew?"
            }
        }

        val extraLines = buildList {
            add(body)
            if (subscription.payMethod.isNotBlank()) {
                add("Payment: ${subscription.payMethod}")
            }
            if (subscription.cancelPath.isNotBlank()) {
                add("How to cancel: ${subscription.cancelPath}")
            }
            formatSpendHint(subscription, spendSummary, ResolvedLanguage.EN)?.let(::add)
        }

        return CatNotificationCopy(
            title = title,
            body = body,
            expandedBody = extraLines.joinToString("\n")
        )
    }

    private fun formatEnglishDayOffset(days: Long): String = when (days) {
        0L -> "today"
        1L -> "tomorrow"
        else -> if (days > 0) "in $days days" else "${-days}d ago"
    }
}
