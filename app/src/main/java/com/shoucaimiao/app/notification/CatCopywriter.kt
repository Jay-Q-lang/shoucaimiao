package com.shoucaimiao.app.notification

import com.shoucaimiao.app.domain.logic.DueWindowEvaluator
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

    fun buildCopy(
        subscription: Subscription,
        today: LocalDate,
        rateTable: ExchangeRateTable = ExchangeRateTable(),
        language: ResolvedLanguage = ResolvedLanguage.ZH
    ): CatNotificationCopy {
        if (language == ResolvedLanguage.EN) {
            return buildEnglishCopy(subscription, today, rateTable)
        }
        val days = DueWindowEvaluator.daysUntilDue(subscription, today)
        val isCny = rateTable.isCny(subscription.currency)
        val priceText = subscription.formattedPrice
        val originalDisplay = CurrencyCatalog.formatOriginalPrice(subscription.priceCents, subscription.currency)
        val approxCny = rateTable.formatApproxCny(subscription.priceCents, subscription.currency)
        val titlePriceBadge = if (isCny) "¥$priceText" else "$originalDisplay ${approxCny.orEmpty()}".trim()
        val bodyPricePhrase = if (isCny) "${priceText}块" else "$originalDisplay（${approxCny.orEmpty()}）"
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
        }

        return CatNotificationCopy(
            title = title,
            body = body,
            expandedBody = extraLines.joinToString("\n")
        )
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
        rateTable: ExchangeRateTable
    ): CatNotificationCopy {
        val days = DueWindowEvaluator.daysUntilDue(subscription, today)
        val isCny = rateTable.isCny(subscription.currency)
        val priceText = subscription.formattedPrice
        val originalDisplay = CurrencyCatalog.formatOriginalPrice(subscription.priceCents, subscription.currency)
        val approxCny = rateTable.formatApproxCny(subscription.priceCents, subscription.currency)
        val titlePriceBadge = if (isCny) "¥$priceText" else "$originalDisplay ${approxCny.orEmpty()}".trim()
        val bodyPricePhrase = if (isCny) "¥$priceText" else "$originalDisplay (${approxCny.orEmpty()})"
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
