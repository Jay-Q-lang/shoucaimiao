package com.shoucaimiao.app.domain.model

import java.math.BigDecimal
import java.math.RoundingMode

data class CurrencyOption(
    val code: String,
    val symbol: String,
    val chineseName: String,
    val defaultCnyRate: BigDecimal,
    val englishName: String = code
) {
    val chipLabel: String
        get() = "$code ($symbol)"

    fun displayName(language: ResolvedLanguage): String =
        if (language == ResolvedLanguage.EN) englishName else chineseName
}

object CurrencyCatalog {

    val SUPPORTED_CURRENCIES: List<CurrencyOption> = listOf(
        CurrencyOption("CNY", "¥", "人民币", BigDecimal("1.000000"), "Chinese Yuan"),
        CurrencyOption("HKD", "HK$", "港币", BigDecimal("0.930000"), "Hong Kong Dollar"),
        CurrencyOption("USD", "$", "美元", BigDecimal("7.250000"), "US Dollar"),
        CurrencyOption("JPY", "JP¥", "日元", BigDecimal("0.048000"), "Japanese Yen"),
        CurrencyOption("EUR", "€", "欧元", BigDecimal("7.650000"), "Euro"),
        CurrencyOption("GBP", "£", "英镑", BigDecimal("9.150000"), "British Pound"),
        CurrencyOption("TWD", "NT$", "新台币", BigDecimal("0.225000"), "New Taiwan Dollar"),
        CurrencyOption("SGD", "S$", "新加坡元", BigDecimal("5.380000"), "Singapore Dollar"),
        CurrencyOption("MYR", "RM", "马来西亚林吉特", BigDecimal("1.620000"), "Malaysian Ringgit"),
        CurrencyOption("KRW", "₩", "韩元", BigDecimal("0.005200"), "South Korean Won"),
        CurrencyOption("TRY", "₺", "土耳其里拉", BigDecimal("0.210000"), "Turkish Lira")
    )

    val DEFAULT_CNY_PER_UNIT: Map<String, BigDecimal> =
        SUPPORTED_CURRENCIES.associate { it.code to it.defaultCnyRate }

    fun normalizeCode(code: String): String =
        code.trim().uppercase().ifBlank { "CNY" }

    fun optionFor(code: String): CurrencyOption {
        val norm = normalizeCode(code)
        return SUPPORTED_CURRENCIES.firstOrNull { it.code == norm }
            ?: CurrencyOption(norm, "$norm ", norm, BigDecimal.ONE, norm)
    }

    fun symbolFor(code: String): String = optionFor(code).symbol

    fun formatAmount(priceCents: Long): String {
        val amount = BigDecimal.valueOf(priceCents)
            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
        val stripped = amount.stripTrailingZeros()
        return if (stripped.scale() <= 0) {
            stripped.toPlainString()
        } else {
            amount.toPlainString()
        }
    }

    fun formatOriginalPrice(priceCents: Long, currencyCode: String): String {
        val sym = symbolFor(currencyCode)
        return "$sym${formatAmount(priceCents)}"
    }
}

data class ExchangeRateTable(
    val cnyPerUnit: Map<String, BigDecimal> = CurrencyCatalog.DEFAULT_CNY_PER_UNIT,
    val updatedAtEpochMs: Long = 0L,
    val source: String = "内置参考汇率"
) {
    fun isCny(currencyCode: String): Boolean =
        CurrencyCatalog.normalizeCode(currencyCode) == "CNY"

    fun rateToCny(currencyCode: String): BigDecimal {
        val norm = CurrencyCatalog.normalizeCode(currencyCode)
        if (norm == "CNY") return BigDecimal.ONE
        val rate = cnyPerUnit[norm] ?: CurrencyCatalog.optionFor(norm).defaultCnyRate
        return if (rate > BigDecimal.ZERO) rate else BigDecimal.ONE
    }

    fun convertCentsToCnyExact(priceCents: Long, currencyCode: String): BigDecimal {
        val amount = BigDecimal.valueOf(priceCents)
            .divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP)
        if (isCny(currencyCode)) return amount
        return amount.multiply(rateToCny(currencyCode))
            .setScale(6, RoundingMode.HALF_UP)
    }

    fun convertCentsToCnyDisplay(priceCents: Long, currencyCode: String): BigDecimal {
        return convertCentsToCnyExact(priceCents, currencyCode)
            .setScale(2, RoundingMode.HALF_UP)
    }

    fun formatApproxCny(priceCents: Long, currencyCode: String): String? {
        if (isCny(currencyCode)) return null
        val cny = convertCentsToCnyDisplay(priceCents, currencyCode)
        return "≈ ¥${cny.toPlainString()}"
    }
}
