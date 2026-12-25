package com.splitcheck.app.domain

import com.splitcheck.app.domain.model.Share
import java.math.BigDecimal
import java.math.RoundingMode

object SplitCalculator {
    const val SCALE = 2
    private val CENT = BigDecimal.ONE.movePointLeft(SCALE)

    fun calculateTotalWithTip(baseAmount: BigDecimal, tipPercent: BigDecimal): BigDecimal {
        if (tipPercent.signum() <= 0) return baseAmount.setScale(SCALE, RoundingMode.HALF_UP)
        val tip = baseAmount.multiply(tipPercent)
            .divide(BigDecimal("100"), SCALE, RoundingMode.HALF_UP)
        return (baseAmount + tip).setScale(SCALE, RoundingMode.HALF_UP)
    }

    fun split(total: BigDecimal, participantIds: List<Long>): List<Share> {
        require(participantIds.isNotEmpty()) { "Нужен хотя бы один участник" }
        require(participantIds.distinct().size == participantIds.size) { "Участники повторяются" }
        require(total.signum() > 0) { "Сумма должна быть больше нуля" }
        require(total.stripTrailingZeros().scale() <= SCALE) { "Не больше двух знаков после запятой" }

        val exactTotal = total.setScale(SCALE, RoundingMode.HALF_UP)
        val count = participantIds.size.toBigDecimal()
        val base = exactTotal.divide(count, SCALE, RoundingMode.DOWN)
        val extraCents = (exactTotal - base * count).divide(CENT).intValueExact()

        return participantIds.mapIndexed { index, friendId ->
            Share(friendId, if (index < extraCents) base + CENT else base)
        }
    }

    fun splitExact(total: BigDecimal, customAmounts: Map<Long, BigDecimal>): List<Share> {
        require(total.signum() > 0) { "Сумма должна быть больше нуля" }
        require(total.stripTrailingZeros().scale() <= SCALE) { "Не больше двух знаков после запятой" }
        require(customAmounts.isNotEmpty()) { "Участники не заданы" }
        require(customAmounts.values.all { it.signum() >= 0 && it.stripTrailingZeros().scale() <= SCALE }) { "Суммы должны быть неотрицательными и не более 2 знаков" }

        val exactTotal = total.setScale(SCALE, RoundingMode.HALF_UP)
        val sum = customAmounts.values.fold(BigDecimal.ZERO, BigDecimal::add).setScale(SCALE, RoundingMode.HALF_UP)
        require(sum.compareTo(exactTotal) == 0) { "Сумма долей не равна итоговому чеку" }
        return customAmounts.map { (friendId, amount) -> Share(friendId, amount.setScale(SCALE, RoundingMode.HALF_UP)) }
    }

    fun splitPercentage(total: BigDecimal, percentages: Map<Long, BigDecimal>): List<Share> {
        require(total.signum() > 0) { "Сумма должна быть больше нуля" }
        require(total.stripTrailingZeros().scale() <= SCALE) { "Не больше двух знаков после запятой" }
        require(percentages.isNotEmpty()) { "Участники не заданы" }
        require(percentages.values.all { it.signum() >= 0 }) { "Проценты не могут быть отрицательными" }

        val totalPct = percentages.values.fold(BigDecimal.ZERO, BigDecimal::add)
        require(totalPct.compareTo(BigDecimal("100")) == 0) { "Сумма процентов должна быть равна 100%" }

        val exactTotal = total.setScale(SCALE, RoundingMode.HALF_UP)
        val shares = percentages.mapValues { (_, pct) ->
            exactTotal.multiply(pct).divide(BigDecimal("100"), SCALE, RoundingMode.DOWN)
        }.toMutableMap()

        val allocated = shares.values.fold(BigDecimal.ZERO, BigDecimal::add)
        val residualCents = (exactTotal - allocated).divide(CENT).intValueExact()

        val orderedKeys = percentages.keys.toList()
        return orderedKeys.mapIndexed { index, friendId ->
            val base = shares.getValue(friendId)
            Share(friendId, if (index < residualCents) base + CENT else base)
        }
    }

    fun splitParts(total: BigDecimal, parts: Map<Long, BigDecimal>): List<Share> {
        require(total.signum() > 0) { "Сумма должна быть больше нуля" }
        require(total.stripTrailingZeros().scale() <= SCALE) { "Не больше двух знаков после запятой" }
        require(parts.isNotEmpty()) { "Участники не заданы" }
        require(parts.values.all { it.signum() >= 0 }) { "Доли не могут быть отрицательными" }

        val totalParts = parts.values.fold(BigDecimal.ZERO, BigDecimal::add)
        require(totalParts.signum() > 0) { "Сумма долей должна быть больше 0" }

        val exactTotal = total.setScale(SCALE, RoundingMode.HALF_UP)
        val shares = parts.mapValues { (_, part) ->
            exactTotal.multiply(part).divide(totalParts, SCALE, RoundingMode.DOWN)
        }.toMutableMap()

        val allocated = shares.values.fold(BigDecimal.ZERO, BigDecimal::add)
        val residualCents = (exactTotal - allocated).divide(CENT).intValueExact()

        val orderedKeys = parts.keys.toList()
        return orderedKeys.mapIndexed { index, friendId ->
            val base = shares.getValue(friendId)
            Share(friendId, if (index < residualCents) base + CENT else base)
        }
    }
}
