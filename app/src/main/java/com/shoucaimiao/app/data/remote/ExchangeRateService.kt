package com.shoucaimiao.app.data.remote

import com.shoucaimiao.app.data.preferences.SettingsDataStore
import com.shoucaimiao.app.domain.model.CurrencyCatalog
import com.shoucaimiao.app.domain.model.ExchangeRateTable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.math.BigDecimal
import java.math.RoundingMode
import java.net.HttpURLConnection
import java.net.URL

object ExchangeRateJsonParser {

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * 解析 https://open.er-api.com/v6/latest/CNY
     * 返回格式中 rates 为 "1 CNY = X 外币"，因此 "1 外币 = (1 / X) CNY"。
     */
    fun parseOpenErApiResponse(jsonText: String): Map<String, BigDecimal> {
        val root = json.parseToJsonElement(jsonText).jsonObject
        val ratesObj = root["rates"]?.jsonObject
            ?: throw IllegalArgumentException("汇率响应缺少 rates 字段")
        return invertForeignPerCnyRates(
            entries = ratesObj.entries.map { it.key to it.value.jsonPrimitive.content }
        )
    }

    /**
     * 解析备用镜像 https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/cny.min.json
     */
    fun parseCurrencyApiMirrorResponse(jsonText: String): Map<String, BigDecimal> {
        val root = json.parseToJsonElement(jsonText).jsonObject
        val cnyObj = root["cny"]?.jsonObject
            ?: throw IllegalArgumentException("镜像汇率响应缺少 cny 字段")
        return invertForeignPerCnyRates(
            entries = cnyObj.entries.map { it.key to it.value.jsonPrimitive.content }
        )
    }

    private fun invertForeignPerCnyRates(entries: List<Pair<String, String>>): Map<String, BigDecimal> {
        val merged = LinkedHashMap<String, BigDecimal>(CurrencyCatalog.DEFAULT_CNY_PER_UNIT)
        merged["CNY"] = BigDecimal.ONE
        for ((rawCode, rawVal) in entries) {
            val code = rawCode.trim().uppercase()
            if (code == "CNY") continue
            val foreignPerCny = rawVal.toBigDecimalOrNull() ?: continue
            if (foreignPerCny > BigDecimal.ZERO) {
                val cnyPerUnit = BigDecimal.ONE.divide(foreignPerCny, 6, RoundingMode.HALF_UP)
                merged[code] = cnyPerUnit
            }
        }
        return merged
    }

    fun encodeCacheMap(cnyPerUnit: Map<String, BigDecimal>): String {
        val stringMap = cnyPerUnit.mapValues { (_, v) -> v.toPlainString() }
        return json.encodeToString(stringMap)
    }

    fun decodeCacheMap(jsonText: String): Map<String, BigDecimal> {
        if (jsonText.isBlank()) return CurrencyCatalog.DEFAULT_CNY_PER_UNIT
        return runCatching {
            val rawMap = json.decodeFromString<Map<String, String>>(jsonText)
            val merged = LinkedHashMap<String, BigDecimal>(CurrencyCatalog.DEFAULT_CNY_PER_UNIT)
            for ((k, v) in rawMap) {
                val bd = v.toBigDecimalOrNull()
                if (bd != null && bd > BigDecimal.ZERO) {
                    merged[k.uppercase()] = bd
                }
            }
            merged["CNY"] = BigDecimal.ONE
            merged
        }.getOrDefault(CurrencyCatalog.DEFAULT_CNY_PER_UNIT)
    }
}

class ExchangeRateService(
    private val settingsDataStore: SettingsDataStore
) {
    companion object {
        private const val REFRESH_INTERVAL_MS = 12L * 60L * 60L * 1000L
        private const val PRIMARY_URL = "https://open.er-api.com/v6/latest/CNY"
        private const val MIRROR_URL_1 =
            "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/cny.min.json"
        private const val MIRROR_URL_2 =
            "https://latest.currency-api.pages.dev/v1/currencies/cny.min.json"
    }

    suspend fun refreshIfStale(): Boolean {
        val current = settingsDataStore.getSettingsOnce()
        val nowMs = System.currentTimeMillis()
        if (current.exchangeRatesUpdatedAtMs > 0L &&
            (nowMs - current.exchangeRatesUpdatedAtMs) < REFRESH_INTERVAL_MS
        ) {
            return false
        }
        return refreshNow().isSuccess
    }

    suspend fun refreshNow(): Result<ExchangeRateTable> = withContext(Dispatchers.IO) {
        val attempts: List< Triple<String, String, (String) -> Map<String, BigDecimal>> > = listOf(
            Triple(PRIMARY_URL, "ExchangeRate-API 实时汇率", ExchangeRateJsonParser::parseOpenErApiResponse),
            Triple(MIRROR_URL_1, "Currency-API 实时汇率", ExchangeRateJsonParser::parseCurrencyApiMirrorResponse),
            Triple(MIRROR_URL_2, "Currency-API 备用节点", ExchangeRateJsonParser::parseCurrencyApiMirrorResponse)
        )

        var lastError: Throwable? = null
        for ((endpoint, sourceName, parser) in attempts) {
            val attempt = runCatching {
                val body = httpGetText(endpoint)
                val parsedMap = parser(body)
                val nowMs = System.currentTimeMillis()
                settingsDataStore.saveExchangeRates(
                    ratesJson = ExchangeRateJsonParser.encodeCacheMap(parsedMap),
                    updatedAtMs = nowMs,
                    source = sourceName
                )
                ExchangeRateTable(
                    cnyPerUnit = parsedMap,
                    updatedAtEpochMs = nowMs,
                    source = sourceName
                )
            }
            if (attempt.isSuccess) {
                return@withContext attempt
            }
            lastError = attempt.exceptionOrNull()
        }
        Result.failure(lastError ?: IllegalStateException("无法获取最新汇率"))
    }

    private fun httpGetText(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6_000
            readTimeout = 6_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Shoucaimiao/0.1.1")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
