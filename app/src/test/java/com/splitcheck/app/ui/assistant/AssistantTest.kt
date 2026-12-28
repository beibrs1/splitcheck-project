package com.splitcheck.app.ui.assistant

import com.splitcheck.app.domain.model.Category
import com.splitcheck.app.domain.model.Expense
import com.splitcheck.app.domain.model.Friend
import com.splitcheck.app.domain.model.RatesSnapshot
import com.splitcheck.app.domain.model.Share
import com.splitcheck.app.ui.ANNA
import com.splitcheck.app.ui.FakeExpenseRepository
import com.splitcheck.app.ui.FakeFriendRepository
import com.splitcheck.app.ui.FakeRatesRepository
import com.splitcheck.app.ui.FakeSettingsRepository
import com.splitcheck.app.ui.ME
import com.splitcheck.app.ui.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

class AssistantTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val timur = Friend(4, "Timur", isMe = false)
    private val lunch = Expense(
        1, "Обед", BigDecimal("1000"), "KZT", ME.id, 0,
        listOf(Share(ME.id, BigDecimal("500")), Share(ANNA.id, BigDecimal("500"))), Category.FOOD,
    )
    private val data = AssistantData(listOf(ME, ANNA, timur), listOf(lunch), RatesSnapshot(FakeRatesRepository.DEFAULT_RATES, 1L), "KZT")

    private fun ask(text: String, from: AssistantData = data) = AssistantEngine.reply(text, from)
    private fun draft(text: String) = (ask(text) as AssistantReply.Draft).draft

    @Test
    fun plainPhraseBecomesDraftForEveryone() {
        val draft = draft("такси 4 500")
        assertEquals("Такси", draft.title)
        assertEquals(BigDecimal("4500.00"), draft.amount)
        assertEquals("KZT", draft.currency)
        assertEquals(Category.TRANSPORT, draft.category)
        assertEquals(ME, draft.payer)
        assertEquals(data.friends, draft.participants)
    }

    @Test
    fun payerParticipantsAndCurrencyAreRecognised() {
        val kazakh = draft("Тимур төледі пицца 5 мың")
        assertEquals(timur, kazakh.payer)
        assertEquals(BigDecimal("5000.00"), kazakh.amount)
        assertEquals("Пицца", kazakh.title)

        val russian = draft("Кофе $12,50 с Анной")
        assertEquals("USD", russian.currency)
        assertEquals(BigDecimal("12.50"), russian.amount)
        assertEquals(listOf(ME, ANNA), russian.participants)
        assertEquals("Кофе", russian.title)

        assertEquals(ME, draft("I paid 300 for cinema with Timur").payer)
    }

    @Test
    fun suggestionsWorkInEveryLanguage() {
        listOf("Кім кімге қарыз?", "Кто кому должен?", "Who owes whom?").forEach { assertTrue(it, ask(it) is AssistantReply.Debts) }
        listOf("Қанша жұмсадық?", "Сколько мы потратили?", "How much did we spend?").forEach { assertTrue(it, ask(it) is AssistantReply.Spent) }
        listOf("Ақша қайда кетті?", "Куда ушли деньги?", "Where did the money go?").forEach { assertTrue(it, ask(it) is AssistantReply.Top) }
        listOf("Такси 4500", "Taxi 4500").forEach { assertTrue(it, ask(it) is AssistantReply.Draft) }
        listOf("Дос қалай қосамын?", "Как добавить друга?", "How do I add a friend?").forEach { assertEquals(it, AssistantReply.Help(HelpTopic.FRIENDS), ask(it)) }
    }

    @Test
    fun debtsAndCategoryTotalsUseRealCalculations() {
        val debt = (ask("Анна") as AssistantReply.Debts).rows.single()
        assertEquals(ANNA.id, debt.fromId)
        assertEquals(BigDecimal("500.00"), debt.amount)
        assertTrue((ask("Тимур қарыз ба?") as AssistantReply.Debts).rows.isEmpty())
        assertEquals(BigDecimal("1000.00"), (ask("Сколько потратили на еду?") as AssistantReply.Spent).amount)
        assertEquals(BigDecimal("0.00"), (ask("Сколько потратили на такси?") as AssistantReply.Spent).amount)
    }

    @Test
    fun convertsCurrencyAndReportsMissingRates() {
        assertEquals(BigDecimal("5000.00"), (ask("10 USD KZT") as AssistantReply.Converted).result)
        assertEquals(BigDecimal("5000.00"), (ask("Сколько будет 10 долларов?") as AssistantReply.Converted).result)
        val offline = data.copy(rates = RatesSnapshot.EMPTY, currency = "USD")
        assertEquals(AssistantReply.NoRate(setOf("KZT")), ask("Кто кому должен?", offline))
        assertEquals(AssistantReply.NoRate(setOf("KZT")), ask("Сколько мы потратили?", offline))
        assertTrue(ask("10 USD EUR", offline) is AssistantReply.NoRate)
    }

    @Test
    fun doesNotInventExpenses() {
        assertEquals(AssistantReply.Help(HelpTopic.SETTLE), ask("Тимур вернул 5000"))
        assertEquals(AssistantReply.Help(HelpTopic.DELETE), ask("удали такси 4500"))
        assertEquals(AssistantReply.Unknown, ask("абракадабра"))
        assertEquals(AssistantReply.Unknown, ask("0"))
        assertEquals(AssistantReply.NoExpenses, ask("Кто кому должен?", data.copy(expenses = emptyList())))
    }

    @Test
    fun expenseIsSavedOnlyAfterConfirmationAndOnce() = runTest {
        val expenses = FakeExpenseRepository()
        val vm = AssistantViewModel(FakeFriendRepository(ME, ANNA), expenses, FakeRatesRepository(), FakeSettingsRepository())

        vm.send("Такси 1001")
        testScheduler.advanceUntilIdle()
        assertTrue(expenses.added.isEmpty())

        val id = vm.messages.value.single().id
        vm.confirmDraft(id, "Көлік")
        vm.confirmDraft(id, "Көлік")
        testScheduler.advanceUntilIdle()

        val saved = expenses.added.single()
        assertEquals("Такси", saved.title)
        assertEquals(listOf(BigDecimal("500.50"), BigDecimal("500.50")), saved.shares.map { it.amount })
        assertEquals(DraftStatus.SAVED, vm.messages.value.single().draftStatus)
    }

    @Test
    fun cancelledDraftIsNotSaved() = runTest {
        val expenses = FakeExpenseRepository()
        val vm = AssistantViewModel(FakeFriendRepository(ME, ANNA), expenses, FakeRatesRepository(), FakeSettingsRepository())
        vm.send("Такси 1000")
        testScheduler.advanceUntilIdle()
        vm.cancelDraft(0)
        vm.confirmDraft(0, "")
        testScheduler.advanceUntilIdle()
        assertTrue(expenses.added.isEmpty())
    }
}
