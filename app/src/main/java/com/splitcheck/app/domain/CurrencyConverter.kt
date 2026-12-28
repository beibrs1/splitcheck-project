package com.splitcheck.app.domain

import java.math.BigDecimal
import java.math.MathContext

/**
 * Валютаны доллар бағамы арқылы айналдырады: perUsd — 1 долларға қанша бірлік келеді.
 * Мысалы, теңгеден еуроға: сома × (EUR бағамы) ÷ (KZT бағамы).
 * Нөл немесе теріс бағам қате деп саналады және еленбейді.
 */
class CurrencyConverter(perUsd: Map<String, BigDecimal>) {

    private val perUsd: Map<String, BigDecimal> = perUsd.filterValues { it.signum() > 0 }

    fun canConvert(from: String, to: String): Boolean =
        from == to || (from in perUsd && to in perUsd)

    fun convert(amount: BigDecimal, from: String, to: String): BigDecimal? {
        if (from == to) return amount
        val fromRate = perUsd[from] ?: return null
        val toRate = perUsd[to] ?: return null
        return amount.multiply(toRate, MathContext.DECIMAL128).divide(fromRate, MathContext.DECIMAL128)
    }
}
