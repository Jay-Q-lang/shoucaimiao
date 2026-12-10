package com.shoucaimiao.app.domain.model

import com.shoucaimiao.app.data.remote.ExchangeRateJsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CurrencyExchangeTest {

    @Test
    fun `CurrencyCatalog formats original currency symbols and ExchangeRateTable formats approx CNY`() {
        assertEquals("¥25", CurrencyCatalog.formatOriginalPrice(2500L, "CNY"))
        assertEquals("HK$15", CurrencyCatalog.formatOriginalPrice(1500L, "HKD"))
        assertEquals("$19.99", CurrencyCatalog.formatOriginalPrice(1999L, "USD"))
        assertEquals("JP¥1200", CurrencyCatalog.formatOriginalPrice(120000L, "JPY"))

        val table = ExchangeRateTable(
            cnyPerUnit = mapOf(
                "CNY" to BigDecimal.ONE,
                "HKD" to BigDecimal("0.9300"),
                "USD" to BigDecimal("7.2000")
            )
        )
        assertNull(table.formatApproxCny(2500L, "CNY"))
        assertEquals("≈ ¥13.95", table.formatApproxCny(1500L, "HKD"))
        assertEquals(BigDecimal("144.00"), table.convertCentsToCnyDisplay(2000L, "USD"))
    }

    @Test
    fun `ExchangeRateJsonParser parses open er-api CNY base response and inverts foreign rates to CNY per unit`() {
        val sampleJson = """
            {
              "result": "success",
              "time_last_update_unix": 1765324800,
              "base_code": "CNY",
              "rates": {
                "CNY": 1,
                "HKD": 1.075269,
                "USD": 0.138889,
                "JPY": 20.833333
              }
            }
        """.trimIndent()

        val parsed = ExchangeRateJsonParser.parseOpenErApiResponse(sampleJson)
        assertEquals(BigDecimal("0.93"), parsed["HKD"]!!.setScale(2, java.math.RoundingMode.HALF_UP))
        assertEquals(BigDecimal("7.20"), parsed["USD"]!!.setScale(2, java.math.RoundingMode.HALF_UP))
        assertEquals(BigDecimal("0.048"), parsed["JPY"]!!.setScale(3, java.math.RoundingMode.HALF_UP))
    }

    @Test
    fun `ExchangeRateTable cache JSON round-trips accurately`() {
        val original = ExchangeRateTable(
            cnyPerUnit = mapOf(
                "CNY" to BigDecimal.ONE,
                "HKD" to BigDecimal("0.928500"),
                "USD" to BigDecimal("7.234500")
            ),
            updatedAtEpochMs = 1765324800000L,
            source = "实时汇率"
        )
        val encoded = ExchangeRateJsonParser.encodeCacheMap(original.cnyPerUnit)
        val decoded = ExchangeRateJsonParser.decodeCacheMap(encoded)
        assertEquals(BigDecimal("0.928500"), decoded["HKD"])
        assertEquals(BigDecimal("7.234500"), decoded["USD"])
    }
}
