package com.splitcheck.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class MoneyTest {

    @Test
    fun parsesCommaAndDot() {
        assertEquals(BigDecimal("12.50"), MoneyParser.parse("12,5"))
        assertEquals(BigDecimal("12.50"), MoneyParser.parse("12.5"))
        assertEquals(BigDecimal("1000.00"), MoneyParser.parse(" 1 000 "))
    }

    @Test
    fun rejectsInvalidAmounts() {
        assertNull(MoneyParser.parse(""))
        assertNull(MoneyParser.parse("abc"))
        assertNull(MoneyParser.parse("0"))
        assertNull(MoneyParser.parse("-5"))
        assertNull(MoneyParser.parse("1.234"))
    }

    @Test
    fun formatsWithSymbolAndGrouping() {
        assertEquals("1\u00A0234,50 ₽", MoneyFormatter.format(BigDecimal("1234.5"), "RUB"))
        assertEquals("0,01 $", MoneyFormatter.format(BigDecimal("0.005"), "USD"))
        assertEquals("15\u00A0000 ₸", MoneyFormatter.format(BigDecimal("15000.00"), "KZT"))
        assertEquals("10 XYZ", MoneyFormatter.format(BigDecimal("10"), "XYZ"))
    }

    @Test
    fun tengeIsMainAndFirst() {
        assertEquals("KZT", Currencies.MAIN)
        assertEquals(Currencies.POPULAR, Currencies.available(emptyMap(), "USD"))
        assertEquals("KZT", Currencies.available(mapOf("AED" to BigDecimal.ONE), "KZT").first())
    }

    @Test
    fun selectedCurrencyAlwaysAvailable() {
        val list = Currencies.available(mapOf("USD" to BigDecimal.ONE), "XYZ")

        assertEquals(Currencies.POPULAR + "XYZ", list)
    }
}
