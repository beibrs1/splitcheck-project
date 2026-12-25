package com.splitcheck.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class SplitCalculatorTest {

    @Test
    fun hundredByThreeGivesExtraCentToFirst() {
        val shares = SplitCalculator.split(BigDecimal("100"), listOf(1, 2, 3))

        assertEquals(listOf("33.34", "33.33", "33.33"), shares.map { it.amount.toPlainString() })
    }

    @Test
    fun evenSplitHasNoRemainder() {
        val shares = SplitCalculator.split(BigDecimal("10.00"), listOf(1, 2, 3, 4))

        assertEquals(List(4) { BigDecimal("2.50") }, shares.map { it.amount })
    }

    @Test
    fun oneCentBetweenThree() {
        val shares = SplitCalculator.split(BigDecimal("0.01"), listOf(1, 2, 3))

        assertEquals(listOf("0.01", "0.00", "0.00"), shares.map { it.amount.toPlainString() })
    }

    @Test
    fun sumOfSharesAlwaysEqualsTotal() {
        for (cents in 1..2_000) {
            val total = BigDecimal(cents).movePointLeft(2)
            for (people in 1..7) {
                val shares = SplitCalculator.split(total, (1L..people).toList())
                val sum = shares.fold(BigDecimal.ZERO) { acc, share -> acc + share.amount }
                assertEquals("total=$total people=$people", total, sum)
            }
        }
    }

    @Test
    fun sharesKeepParticipantOrder() {
        val shares = SplitCalculator.split(BigDecimal("5"), listOf(30, 10, 20))

        assertEquals(listOf(30L, 10L, 20L), shares.map { it.friendId })
    }

    @Test(expected = IllegalArgumentException::class)
    fun emptyParticipantsAreRejected() {
        SplitCalculator.split(BigDecimal("10"), emptyList())
    }

    @Test(expected = IllegalArgumentException::class)
    fun zeroAmountIsRejected() {
        SplitCalculator.split(BigDecimal.ZERO, listOf(1))
    }

    @Test(expected = IllegalArgumentException::class)
    fun moreThanTwoDecimalsIsRejected() {
        SplitCalculator.split(BigDecimal("1.005"), listOf(1, 2))
    }

    @Test
    fun tipCalculationIsAccurate() {
        val total = SplitCalculator.calculateTotalWithTip(BigDecimal("100.00"), BigDecimal("10"))
        assertEquals(BigDecimal("110.00"), total)
    }

    @Test
    fun splitExactWorksCorrectly() {
        val exact = SplitCalculator.splitExact(BigDecimal("100.00"), mapOf(1L to BigDecimal("40.00"), 2L to BigDecimal("60.00")))
        assertEquals(2, exact.size)
        assertEquals(BigDecimal("40.00"), exact[0].amount)
        assertEquals(BigDecimal("60.00"), exact[1].amount)
    }

    @Test
    fun splitPercentageWorksCorrectly() {
        val shares = SplitCalculator.splitPercentage(BigDecimal("100.00"), mapOf(1L to BigDecimal("25"), 2L to BigDecimal("75")))
        assertEquals(BigDecimal("25.00"), shares[0].amount)
        assertEquals(BigDecimal("75.00"), shares[1].amount)
    }

    @Test
    fun splitPartsWorksCorrectly() {
        val shares = SplitCalculator.splitParts(BigDecimal("100.00"), mapOf(1L to BigDecimal("1"), 2L to BigDecimal("3")))
        assertEquals(BigDecimal("25.00"), shares[0].amount)
        assertEquals(BigDecimal("75.00"), shares[1].amount)
    }
}
