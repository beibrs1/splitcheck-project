package com.splitcheck.app.domain

import kotlin.random.Random
import org.junit.Assert.fail
import com.splitcheck.app.domain.model.SplitException
import com.splitcheck.app.domain.model.SplitError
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

    @Test
    fun percentRemainderGoesToLargestFraction() {
        val shares = SplitCalculator.splitPercentage(
            BigDecimal("10.00"),
            linkedMapOf(1L to BigDecimal("33.33"), 2L to BigDecimal("33.34"), 3L to BigDecimal("33.33")),
        )

        assertEquals(listOf("3.33", "3.34", "3.33"), shares.map { it.amount.toPlainString() })
    }

    @Test
    fun partsRemainderGoesToLargestFractionNotToFirst() {
        val shares = SplitCalculator.splitParts(BigDecimal("0.10"), linkedMapOf(1L to BigDecimal("1"), 2L to BigDecimal("2")))

        assertEquals(listOf("0.03", "0.07"), shares.map { it.amount.toPlainString() })
    }

    @Test
    fun equalPartsBehaveLikeEqualSplit() {
        val parts = SplitCalculator.splitParts(BigDecimal("100"), linkedMapOf(1L to BigDecimal.ONE, 2L to BigDecimal.ONE, 3L to BigDecimal.ONE))

        assertEquals(listOf("33.34", "33.33", "33.33"), parts.map { it.amount.toPlainString() })
    }

    @Test
    fun tipOnNineThousandIsRoundedToTiyn() {
        assertEquals(BigDecimal("11499.99"), SplitCalculator.calculateTotalWithTip(BigDecimal("9999.99"), BigDecimal("15")))
        assertEquals(BigDecimal("9999.99"), SplitCalculator.calculateTotalWithTip(BigDecimal("9999.99"), BigDecimal.ZERO))
    }

    @Test
    fun singleParticipantPaysEverything() {
        val shares = SplitCalculator.split(BigDecimal("777.77"), listOf(5))

        assertEquals(listOf(BigDecimal("777.77")), shares.map { it.amount })
    }

    @Test
    fun hugeAmountsKeepEveryTiyn() {
        val total = BigDecimal("999999999999.99")
        val shares = SplitCalculator.split(total, (1L..7L).toList())

        assertEquals(total, shares.fold(BigDecimal.ZERO) { acc, share -> acc + share.amount })
    }

    @Test
    fun weightedSplitsAlwaysSumToTotal() {
        val random = Random(42)
        repeat(500) {
            val total = BigDecimal(random.nextLong(1, 10_000_000)).movePointLeft(2)
            val ids = (1L..random.nextLong(1, 8)).toList()
            val parts = ids.associateWith { BigDecimal(random.nextInt(1, 10)) }
            val shares = SplitCalculator.splitParts(total, parts)
            assertEquals("total=$total parts=$parts", total, shares.fold(BigDecimal.ZERO) { acc, s -> acc + s.amount })
        }
    }

    @Test
    fun sameInputGivesSameResult() {
        val parts = linkedMapOf(3L to BigDecimal("1"), 1L to BigDecimal("1"), 2L to BigDecimal("1"))

        assertEquals(SplitCalculator.splitParts(BigDecimal("0.02"), parts), SplitCalculator.splitParts(BigDecimal("0.02"), parts))
    }

    @Test
    fun errorsAreTyped() {
        assertError(SplitError.NoParticipants) { SplitCalculator.split(BigDecimal("10"), emptyList()) }
        assertError(SplitError.DuplicateParticipants) { SplitCalculator.split(BigDecimal("10"), listOf(1, 1)) }
        assertError(SplitError.NonPositiveTotal) { SplitCalculator.split(BigDecimal("-5"), listOf(1)) }
        assertError(SplitError.TooManyDecimals) { SplitCalculator.split(BigDecimal("10.005"), listOf(1)) }
        assertError(SplitError.TooManyDecimals) { SplitCalculator.splitExact(BigDecimal("10"), mapOf(1L to BigDecimal("9.995"), 2L to BigDecimal("0.005"))) }
        assertError(SplitError.SharesNotEqualTotal) { SplitCalculator.splitExact(BigDecimal("10"), mapOf(1L to BigDecimal("4"), 2L to BigDecimal("5"))) }
        assertError(SplitError.NegativeValue) { SplitCalculator.splitExact(BigDecimal("10"), mapOf(1L to BigDecimal("15"), 2L to BigDecimal("-5"))) }
        assertError(SplitError.ZeroParts) { SplitCalculator.splitParts(BigDecimal("10"), mapOf(1L to BigDecimal.ZERO)) }
    }

    @Test
    fun percentagesMustBeExactlyHundred() {
        val thirds = mapOf(1L to BigDecimal("33.33"), 2L to BigDecimal("33.33"), 3L to BigDecimal("33.33"))
        assertError(SplitError.PercentNot100) { SplitCalculator.splitPercentage(BigDecimal("100"), thirds) }
        assertError(SplitError.PercentNot100) { SplitCalculator.splitPercentage(BigDecimal("100"), mapOf(1L to BigDecimal("50"), 2L to BigDecimal("50.01"))) }
        assertError(SplitError.NegativeValue) { SplitCalculator.splitPercentage(BigDecimal("100"), mapOf(1L to BigDecimal("110"), 2L to BigDecimal("-10"))) }
    }

    private fun assertError(expected: SplitError, block: () -> Unit) {
        try {
            block()
            fail("Expected $expected")
        } catch (e: SplitException) {
            assertEquals(expected, e.error)
        }
    }

    @Test
    fun negativeTipDoesNotChangeAmount() {
        val total = SplitCalculator.calculateTotalWithTip(BigDecimal("1000"), BigDecimal("-10"))

        assertEquals(BigDecimal("1000.00"), total)
    }

    @Test
    fun participantWithZeroPartsPaysNothing() {
        val shares = SplitCalculator.splitParts(BigDecimal("900"), mapOf(1L to BigDecimal("2"), 2L to BigDecimal("1"), 3L to BigDecimal.ZERO))

        assertEquals(listOf(BigDecimal("600.00"), BigDecimal("300.00"), BigDecimal("0.00")), shares.map { it.amount })
    }
}
