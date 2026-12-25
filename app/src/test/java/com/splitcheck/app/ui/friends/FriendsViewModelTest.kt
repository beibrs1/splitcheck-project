package com.splitcheck.app.ui.friends

import com.splitcheck.app.domain.model.Expense
import com.splitcheck.app.domain.model.Share
import com.splitcheck.app.ui.ANNA
import com.splitcheck.app.ui.FakeExpenseRepository
import com.splitcheck.app.ui.FakeFriendRepository
import com.splitcheck.app.ui.FakeRatesRepository
import com.splitcheck.app.ui.FakeSettingsRepository
import com.splitcheck.app.ui.MainDispatcherRule
import com.splitcheck.app.ui.ME
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

class FriendsViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val friends = FakeFriendRepository(ME, ANNA)
    private val expenses = FakeExpenseRepository(
        Expense(1, "Кино", BigDecimal("3000"), "KZT", ME.id, 0,
            listOf(Share(ME.id, BigDecimal("1500")), Share(ANNA.id, BigDecimal("1500")))),
    )

    private fun viewModel() = FriendsViewModel(friends, expenses, FakeRatesRepository(), FakeSettingsRepository("KZT"))

    @Test
    fun friendsGetTheirBalances() = runTest {
        val vm = viewModel()
        testScheduler.advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertEquals("KZT", state.currency)
        assertEquals(BigDecimal("1500.00"), state.friends.first { it.friend.isMe }.balance)
        assertEquals(BigDecimal("-1500.00"), state.friends.first { it.friend.id == ANNA.id }.balance)
    }

    @Test
    fun blankNameIsRejected() = runTest {
        val vm = viewModel()
        testScheduler.advanceUntilIdle()

        vm.onNameChange("   ")
        vm.addFriend()
        testScheduler.advanceUntilIdle()

        assertTrue(vm.uiState.value.nameError)
        assertEquals(2, friends.friends.value.size)
    }

    @Test
    fun addedFriendIsTrimmedAndInputCleared() = runTest {
        val vm = viewModel()
        testScheduler.advanceUntilIdle()

        vm.onNameChange("  Айдар ")
        vm.addFriend()
        testScheduler.advanceUntilIdle()

        assertEquals("Айдар", friends.friends.value.last().name)
        assertEquals("", vm.uiState.value.newName)
        assertEquals(3, vm.uiState.value.friends.size)
    }

    @Test
    fun friendWithExpensesCannotBeDeleted() = runTest {
        friends.inUse += ANNA.id
        val vm = viewModel()
        testScheduler.advanceUntilIdle()

        vm.deleteFriend(ANNA.id)
        testScheduler.advanceUntilIdle()
        assertEquals(FriendsMessage.InUse, vm.uiState.value.message)

        vm.messageShown()
        assertNull(vm.uiState.value.message)
        assertEquals(2, friends.friends.value.size)
    }

    @Test
    fun saveFailureIsReported() = runTest {
        friends.failAdd = true
        val vm = viewModel()
        testScheduler.advanceUntilIdle()

        vm.onNameChange("Айдар")
        vm.addFriend()
        testScheduler.advanceUntilIdle()

        assertEquals(FriendsMessage.SaveFailed, vm.uiState.value.message)
        assertEquals("Айдар", vm.uiState.value.newName)
    }
}
