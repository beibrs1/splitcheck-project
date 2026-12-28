package com.splitcheck.app.ui.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.splitcheck.app.domain.SplitCalculator
import com.splitcheck.app.domain.model.NewExpense
import com.splitcheck.app.domain.repository.ExpenseRepository
import com.splitcheck.app.domain.repository.FriendRepository
import com.splitcheck.app.domain.repository.RatesRepository
import com.splitcheck.app.domain.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DraftStatus { OPEN, SAVING, SAVED, CANCELLED, FAILED }

data class AssistantMessage(
    val id: Int,
    val question: String,
    val reply: AssistantReply? = null,
    val draftStatus: DraftStatus = DraftStatus.OPEN,
)

class AssistantViewModel(
    private val friendRepository: FriendRepository,
    private val expenseRepository: ExpenseRepository,
    private val ratesRepository: RatesRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _messages = MutableStateFlow<List<AssistantMessage>>(emptyList())
    val messages: StateFlow<List<AssistantMessage>> = _messages.asStateFlow()

    fun send(text: String) {
        val question = text.trim()
        if (question.isEmpty()) return
        val id = _messages.value.size
        _messages.update { it + AssistantMessage(id, question) }
        viewModelScope.launch {
            val reply = try {
                val data = AssistantData(
                    friends = friendRepository.observeFriends().first(),
                    expenses = expenseRepository.observeExpenses().first(),
                    rates = ratesRepository.observeRates().first(),
                    currency = settingsRepository.settlementCurrency.value,
                )
                AssistantEngine.reply(question, data)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                AssistantReply.Failed
            }
            change(id) { it.copy(reply = reply) }
        }
    }

    /** Көмекші ештеңені өзі сақтамайды: шығын тек пайдаланушы растағаннан кейін жазылады. */
    fun confirmDraft(id: Int, defaultTitle: String) {
        val message = _messages.value.firstOrNull { it.id == id } ?: return
        val draft = (message.reply as? AssistantReply.Draft)?.draft ?: return
        if (message.draftStatus != DraftStatus.OPEN && message.draftStatus != DraftStatus.FAILED) return
        change(id) { it.copy(draftStatus = DraftStatus.SAVING) }
        viewModelScope.launch {
            val status = try {
                expenseRepository.addExpense(
                    NewExpense(
                        title = draft.title.ifBlank { defaultTitle },
                        amount = draft.amount,
                        currency = draft.currency,
                        payerId = draft.payer.id,
                        shares = SplitCalculator.split(draft.amount, draft.participants.map { it.id }),
                        category = draft.category,
                    ),
                )
                DraftStatus.SAVED
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                DraftStatus.FAILED
            }
            change(id) { it.copy(draftStatus = status) }
        }
    }

    fun cancelDraft(id: Int) = change(id) { it.copy(draftStatus = DraftStatus.CANCELLED) }

    private fun change(id: Int, transform: (AssistantMessage) -> AssistantMessage) =
        _messages.update { list -> list.map { if (it.id == id) transform(it) else it } }
}
