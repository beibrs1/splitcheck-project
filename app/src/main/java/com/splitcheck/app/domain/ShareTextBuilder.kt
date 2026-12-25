package com.splitcheck.app.domain

import com.splitcheck.app.domain.model.Debt

data class ShareLabels(
    val title: String = "SplitCheck — итоги (%1${'$'}s)",
    val optimized: String = "⚡ Оптимизация: с %1${'$'}d переводов до %2${'$'}d",
    val header: String = "Кто → кому: сколько",
    val allSettled: String = "Все в расчёте",
    val payment: String = "💳 Реквизиты:",
    val rates: String = "Курс от %1${'$'}s",
)

object ShareTextBuilder {
    fun build(
        debts: List<Debt>,
        namesById: Map<Long, String>,
        currency: String,
        ratesDate: String?,
        paymentDetails: String? = null,
        rawDebtsCount: Int? = null,
        labels: ShareLabels = ShareLabels(),
    ): String = buildString {
        appendLine(labels.title.format(currency))
        if (rawDebtsCount != null && rawDebtsCount > debts.size && debts.isNotEmpty()) {
            appendLine(labels.optimized.format(rawDebtsCount, debts.size))
        }
        appendLine(labels.header)
        if (debts.isEmpty()) {
            appendLine(labels.allSettled)
        } else {
            debts.forEach { debt ->
                val from = namesById[debt.fromId] ?: "?"
                val to = namesById[debt.toId] ?: "?"
                appendLine("• $from → $to: ${MoneyFormatter.format(debt.amount, currency)}")
            }
        }
        if (!paymentDetails.isNullOrBlank()) {
            appendLine()
            appendLine(labels.payment)
            appendLine(paymentDetails.trim())
        }
        if (ratesDate != null) {
            appendLine()
            append(labels.rates.format(ratesDate))
        }
    }.trimEnd()
}
