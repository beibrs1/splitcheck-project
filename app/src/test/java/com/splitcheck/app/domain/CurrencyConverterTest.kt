package com.splitcheck.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode

class CurrencyConverterTest {

    private val converter = CurrencyConverter(
        mapOf(
            "USD" to BigDecimal.ONE,
            "EUR" to BigDecimal("0.8"),
            "RUB" to BigDecimal("80"),
        ),
    )

    @Test
    fun sameCurrencyIsNotChanged() {
        assertEquals(BigDecimal("12.34"), converter.convert(BigDecimal("12.34"), "RUB", "RUB"))
    }

    @Test
    fun sameCurrencyWorksWithoutRates() {
        val empty = CurrencyConverter(emptyMap())

        assertEquals(BigDecimal("5"), empty.convert(BigDecimal("5"), "KZT", "KZT"))
        assertTrue(empty.canConvert("KZT", "KZT"))
    }

    @Test
    fun convertsFromUsd() {
        assertEquals(0, BigDecimal("800").compareTo(converter.convert(BigDecimal("10"), "USD", "RUB")))
    }

    @Test
    fun convertsThroughUsd() {
        val rub = converter.convert(BigDecimal("10"), "EUR", "RUB")!!

        assertEquals(BigDecimal("1000.00"), rub.setScale(2, RoundingMode.HALF_UP))
    }

    @Test
    fun keepsPrecisionForRepeatingFractions() {
        val threeRates = CurrencyConverter(mapOf("USD" to BigDecimal.ONE, "AAA" to BigDecimal("3")))
        val usd = threeRates.convert(BigDecimal("1"), "AAA", "USD")!!

        assertEquals(BigDecimal("0.33"), usd.setScale(2, RoundingMode.HALF_UP))
        assertEquals(BigDecimal("1.00"), threeRates.convert(usd, "USD", "AAA")!!.setScale(2, RoundingMode.HALF_UP))
    }

    @Test
    fun missingCurrencyReturnsNull() {
        assertNull(converter.convert(BigDecimal("1"), "GBP", "RUB"))
        assertNull(converter.convert(BigDecimal("1"), "RUB", "GBP"))
        assertFalse(converter.canConvert("GBP", "RUB"))
    }

    @Test
    fun zeroOrNegativeRateIsTreatedAsMissing() {
        val broken = CurrencyConverter(mapOf("USD" to BigDecimal.ONE, "KZT" to BigDecimal.ZERO, "EUR" to BigDecimal("-1")))

        assertNull(broken.convert(BigDecimal("10"), "KZT", "USD"))
        assertNull(broken.convert(BigDecimal("10"), "USD", "EUR"))
        assertFalse(broken.canConvert("USD", "KZT"))
    }

    @Test
    fun roundTripKeepsAmountAfterFinalRounding() {
        val kzt = CurrencyConverter(mapOf("USD" to BigDecimal.ONE, "KZT" to BigDecimal("470.53"), "EUR" to BigDecimal("0.8571")))
        val there = kzt.convert(BigDecimal("12345.67"), "KZT", "EUR")!!
        val back = kzt.convert(there, "EUR", "KZT")!!

        assertEquals(BigDecimal("12345.67"), back.setScale(2, RoundingMode.HALF_UP))
    }
}
