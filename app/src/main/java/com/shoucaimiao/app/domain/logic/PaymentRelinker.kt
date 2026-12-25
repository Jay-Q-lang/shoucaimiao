package com.shoucaimiao.app.domain.logic

import com.shoucaimiao.app.domain.model.PaymentRecord
import com.shoucaimiao.app.domain.model.Subscription
import java.util.Locale

object PaymentRelinker {

    fun relinkAfterSubscriptionReplace(
        oldSubscriptions: List<Subscription>,
        newSubscriptions: List<Subscription>,
        payments: List<PaymentRecord>
    ): List<PaymentRecord> {
        if (payments.isEmpty()) return payments

        val oldIdToName = oldSubscriptions.associate { sub ->
            sub.id to normalizeName(sub.name)
        }
        val uniqueNewIdByName = newSubscriptions
            .groupBy { normalizeName(it.name) }
            .mapNotNull { (normalizedName, matches) ->
                if (normalizedName.isNotEmpty() && matches.size == 1) {
                    normalizedName to matches.first().id
                } else {
                    null
                }
            }
            .toMap()

        return payments.map { payment ->
            val oldId = payment.subscriptionId ?: return@map payment
            val oldName = oldIdToName[oldId]
            val newId = oldName?.let { uniqueNewIdByName[it] }
            if (payment.subscriptionId == newId) {
                payment
            } else {
                payment.copy(subscriptionId = newId)
            }
        }
    }

    private fun normalizeName(raw: String): String =
        raw.trim().lowercase(Locale.ROOT)
}
