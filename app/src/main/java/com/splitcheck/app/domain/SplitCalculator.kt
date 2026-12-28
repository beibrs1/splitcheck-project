package com.splitcheck.app.domain

import com.splitcheck.app.domain.model.Share
import com.splitcheck.app.domain.model.SplitError
import com.splitcheck.app.domain.model.SplitException
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Чекті қатысушылар арасында бөледі.
 *
 * Барлық есеп BigDecimal арқылы жүреді, өйткені Double ақшада дөңгелектеу қатесін береді.
 * Әр тәсілдің нәтижесінде үлестердің қосындысы чек сомасына тиынына дейін тең болады.
 * Деректер қате болса, SplitException лақтырылады, ал оның ішінде нақты SplitError болады.
 */
object SplitCalculator {
    const val SCALE = 2
    private val CENT = BigDecimal.ONE.movePointLeft(SCALE)
    private val HUNDRED = BigDecimal("100")
    private const val REMAINDER_SCALE = 20

    /** Чек сомасына қызмет ақысын (пайызбен) қосады. Пайыз 0 немесе теріс болса, сома өзгермейді. */
    fun calculateTotalWithTip(baseAmount: BigDecimal, tipPercent: BigDecimal): BigDecimal {
        if (tipPercent.signum() <= 0) return baseAmount.setScale(SCALE, RoundingMode.HALF_UP)
        val tip = baseAmount.multiply(tipPercent)
            .divide(HUNDRED, SCALE, RoundingMode.HALF_UP)
        return (baseAmount + tip).setScale(SCALE, RoundingMode.HALF_UP)
    }

    /** Теңдей бөлу: әр қатысушыға бірдей үлес. Артық тиындар ең үлкен қалдық әдісімен беріледі. */
    fun split(total: BigDecimal, participantIds: List<Long>): List<Share> {
        ensure(participantIds.isNotEmpty(), SplitError.NoParticipants)
        ensure(participantIds.distinct().size == participantIds.size, SplitError.DuplicateParticipants)
        val exactTotal = validTotal(total)
        return allocate(exactTotal, participantIds.map { it to BigDecimal.ONE })
    }

    /** Нақты сомалармен бөлу: пайдаланушы әр адамға соманы өзі жазады, қосындысы чекке тең болуы керек. */
    fun splitExact(total: BigDecimal, customAmounts: Map<Long, BigDecimal>): List<Share> {
        val exactTotal = validTotal(total)
        ensure(customAmounts.isNotEmpty(), SplitError.NoParticipants)
        ensure(customAmounts.values.all { it.signum() >= 0 }, SplitError.NegativeValue)
        ensure(customAmounts.values.all { it.hasAtMostTwoDecimals() }, SplitError.TooManyDecimals)

        val sum = customAmounts.values.fold(BigDecimal.ZERO, BigDecimal::add)
        ensure(sum.compareTo(exactTotal) == 0, SplitError.SharesNotEqualTotal)
        return customAmounts.map { (friendId, amount) -> Share(friendId, amount.setScale(SCALE, RoundingMode.UNNECESSARY)) }
    }

    /** Пайызбен бөлу: пайыздардың қосындысы дәл 100 болуы керек. */
    fun splitPercentage(total: BigDecimal, percentages: Map<Long, BigDecimal>): List<Share> {
        val exactTotal = validTotal(total)
        ensure(percentages.isNotEmpty(), SplitError.NoParticipants)
        ensure(percentages.values.all { it.signum() >= 0 }, SplitError.NegativeValue)

        val totalPct = percentages.values.fold(BigDecimal.ZERO, BigDecimal::add)
        ensure(totalPct.compareTo(HUNDRED) == 0, SplitError.PercentNot100)
        return allocate(exactTotal, percentages.toList())
    }

    /** Үлестермен бөлу: мысалы, 2 үлес алған адам 1 үлес алған адамнан екі есе көп төлейді. */
    fun splitParts(total: BigDecimal, parts: Map<Long, BigDecimal>): List<Share> {
        val exactTotal = validTotal(total)
        ensure(parts.isNotEmpty(), SplitError.NoParticipants)
        ensure(parts.values.all { it.signum() >= 0 }, SplitError.NegativeValue)

        val totalParts = parts.values.fold(BigDecimal.ZERO, BigDecimal::add)
        ensure(totalParts.signum() > 0, SplitError.ZeroParts)
        return allocate(exactTotal, parts.toList())
    }

    private fun validTotal(total: BigDecimal): BigDecimal {
        ensure(total.signum() > 0, SplitError.NonPositiveTotal)
        ensure(total.hasAtMostTwoDecimals(), SplitError.TooManyDecimals)
        return total.setScale(SCALE, RoundingMode.UNNECESSARY)
    }

    /**
     * Ең үлкен қалдық әдісі.
     * 1) Әр адамның дәл үлесін есептеп, оны тиынға дейін төмен қарай кесеміз.
     * 2) Жетпей қалған тиындарды кесілген бөлігі ең үлкен адамдарға бір-бірден береміз.
     * Бөлшектер тең болса, тізімде бірінші тұрған адам алады, сондықтан нәтиже әрқашан бірдей.
     */
    private fun allocate(total: BigDecimal, weights: List<Pair<Long, BigDecimal>>): List<Share> {
        val weightSum = weights.fold(BigDecimal.ZERO) { sum, (_, weight) -> sum + weight }
        val exact = weights.map { (_, weight) -> total.multiply(weight).divide(weightSum, REMAINDER_SCALE, RoundingMode.DOWN) }
        val floors = exact.map { it.setScale(SCALE, RoundingMode.DOWN) }
        val leftoverCents = (total - floors.fold(BigDecimal.ZERO, BigDecimal::add)).divide(CENT).intValueExact()

        val luckyIndexes = exact.indices
            .sortedWith(compareByDescending<Int> { exact[it] - floors[it] }.thenBy { it })
            .take(leftoverCents)
            .toSet()

        return weights.mapIndexed { index, (friendId, _) ->
            Share(friendId, if (index in luckyIndexes) floors[index] + CENT else floors[index])
        }
    }

    private fun BigDecimal.hasAtMostTwoDecimals() = stripTrailingZeros().scale() <= SCALE

    private fun ensure(condition: Boolean, error: SplitError) {
        if (!condition) throw SplitException(error)
    }
}
