package com.splitcheck.app.domain

import java.math.BigDecimal
import java.math.MathContext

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
