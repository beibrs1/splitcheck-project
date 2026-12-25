package com.splitcheck.app.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Currency
import java.util.Locale

object MoneyParser {
    fun parse(text: String): BigDecimal? {
        val normalized = text.trim().replace(" ", "").replace(' '.toString(), "").replace(',', '.')
        val value = normalized.toBigDecimalOrNull() ?: return null
        if (value.signum() <= 0) return null
        if (value.stripTrailingZeros().scale() > SplitCalculator.SCALE) return null
        return value.setScale(SplitCalculator.SCALE)
    }
}

object MoneyFormatter {
    private val symbols = mapOf(
        "KZT" to "₸", "USD" to "$", "EUR" to "€", "RUB" to "₽", "GBP" to "£",
        "CNY" to "¥", "JPY" to "¥", "TRY" to "₺", "KGS" to "сом", "UZS" to "сўм", "UAH" to "₴",
        "INR" to "₹", "KRW" to "₩", "GEL" to "₾", "AMD" to "֏", "AZN" to "₼",
    )

    fun symbol(currency: String): String = symbols[currency] ?: currency

    fun format(amount: BigDecimal, currency: String): String =
        "${formatNumber(amount)} ${symbol(currency)}"

    fun formatNumber(amount: BigDecimal): String {
        val rounded = amount.setScale(SplitCalculator.SCALE, RoundingMode.HALF_UP)
        val pattern = if (rounded.remainder(BigDecimal.ONE).signum() == 0) "#,##0" else "#,##0.00"
        val formatSymbols = DecimalFormatSymbols(Locale.forLanguageTag("ru")).apply {
            groupingSeparator = ' '
            decimalSeparator = ','
            minusSign = '−'
        }
        return DecimalFormat(pattern, formatSymbols).format(rounded)
    }
}

object Currencies {
    const val MAIN = "KZT"
    val POPULAR = listOf("KZT", "USD", "EUR", "RUB", "KGS", "UZS", "CNY", "TRY", "GBP", "AED")

    fun available(perUsd: Map<String, BigDecimal>, selected: String): List<String> {
        val all = (perUsd.keys + POPULAR + selected).toSet()
        val popular = POPULAR.filter { it in all }
        return popular + (all - popular.toSet()).sorted()
    }

    fun displayName(code: String): String =
        runCatching { Currency.getInstance(code).getDisplayName(Locale.forLanguageTag("ru")) }
            .getOrDefault(code)
            .replaceFirstChar { it.uppercase() }

    fun flag(code: String): String {
        if (code.length != 3 || code.startsWith("X")) return "🌐"
        val country = if (code == "EUR") "EU" else code.take(2)
        return country.uppercase().map { Character.toChars(0x1F1E6 + (it - 'A')).concatToString() }.joinToString("")
    }
}
