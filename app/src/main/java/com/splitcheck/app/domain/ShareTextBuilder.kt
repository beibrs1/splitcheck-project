package com.splitcheck.app.domain

import com.splitcheck.app.domain.model.Debt

object ShareTextBuilder {
    fun build(
        debts: List<Debt>,
        namesById: Map<Long, String>,
        currency: String,
        ratesDate: String?,
        paymentDetails: String? = null,
        rawDebtsCount: Int? = null,
    ): String = buildString {
        appendLine("SplitCheck — итоги ($currency)")
        if (rawDebtsCount != null && rawDebtsCount > debts.size && debts.isNotEmpty()) {
            appendLine("⚡ Оптимизация: с $rawDebtsCount переводов до ${debts.size}")
        }
        appendLine("Кто → кому: сколько")
        if (debts.isEmpty()) {
            appendLine("Все в расчёте")
        } else {
            debts.forEach { debt ->
                val from = namesById[debt.fromId] ?: "?"
                val to = namesById[debt.toId] ?: "?"
                appendLine("• $from → $to: ${MoneyFormatter.format(debt.amount, currency)}")
            }
        }
        if (!paymentDetails.isNullOrBlank()) {
            appendLine()
            appendLine("💳 Реквизиты:")
            appendLine(paymentDetails.trim())
        }
        if (ratesDate != null) {
            appendLine()
            append("Курс от $ratesDate")
        }
    }.trimEnd()
}
