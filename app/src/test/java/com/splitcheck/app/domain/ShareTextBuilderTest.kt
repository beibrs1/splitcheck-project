package com.splitcheck.app.domain

import com.splitcheck.app.domain.model.Debt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class ShareTextBuilderTest {

    @Test
    fun containsWhoWhomHowMuch() {
        val text = ShareTextBuilder.build(
            debts = listOf(Debt(2, 1, BigDecimal("150.00"))),
            namesById = mapOf(1L to "Я", 2L to "Анна"),
            currency = "RUB",
            ratesDate = "23.12.2026 05:00",
        )

        assertTrue(text.contains("Анна → Я: 150 ₽"))
        assertTrue(text.contains("Курс от 23.12.2026 05:00"))
    }

    @Test
    fun settledWhenNoDebts() {
        val text = ShareTextBuilder.build(emptyList(), emptyMap(), "USD", null)

        assertEquals("SplitCheck — итоги (USD)\nКто → кому: сколько\nВсе в расчёте", text)
    }
}
