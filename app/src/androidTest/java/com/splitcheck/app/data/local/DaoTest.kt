package com.splitcheck.app.data.local

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.splitcheck.app.data.local.entity.ExpenseEntity
import com.splitcheck.app.data.local.entity.ExpenseShareEntity
import com.splitcheck.app.data.local.entity.FriendEntity
import com.splitcheck.app.data.local.entity.RateEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import java.math.BigDecimal

@RunWith(AndroidJUnit4::class)
class DaoTest {
    private lateinit var db: AppDatabase

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
    )

    @Test
    fun isSettlementFlagIsSavedProperly() = runTest {
        val me = db.friendDao().getMe()!!.id
        val anna = db.friendDao().insert(FriendEntity(name = "Анна"))
        db.expenseDao().insertWithShares(
            ExpenseEntity(title = "Возврат долга", amount = BigDecimal("500.00"), currency = "RUB", payerId = me, createdAt = System.currentTimeMillis(), isSettlement = true),
            listOf(ExpenseShareEntity(expenseId = 0, friendId = anna, amount = BigDecimal("500.00")))
        )
        val saved = db.expenseDao().observeAllWithShares().first().single()
        assertTrue(saved.expense.isSettlement)
    }

    @Test
    fun migrate1To2() {
        val db1 = helper.createDatabase("test-db-migration", 1)
        db1.execSQL("INSERT INTO friends (id, name, is_me) VALUES (1, 'Я', 1)")
        db1.close()

        val db2 = helper.runMigrationsAndValidate("test-db-migration", 2, true)
        db2.close()
    }

    @Before
    fun createDb() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        )
            .addCallback(AppDatabase.SeedMeCallback)
            .build()
    }

    @After
    fun closeDb() = db.close()

    @Test
    fun firstLaunchCreatesMe() = runTest {
        val me = db.friendDao().getMe()
        assertNotNull(me)
        assertEquals(AppDatabase.ME_NAME, me!!.name)
    }

    @Test
    fun meCannotBeDeleted() = runTest {
        val me = db.friendDao().getMe()!!
        assertEquals(0, db.friendDao().delete(me.id))
    }

    @Test
    fun friendsAreSortedWithMeFirst() = runTest {
        db.friendDao().insert(FriendEntity(name = "Борис"))
        db.friendDao().insert(FriendEntity(name = "Анна"))

        val names = db.friendDao().observeAll().first().map { it.name }

        assertEquals(listOf(AppDatabase.ME_NAME, "Анна", "Борис"), names)
    }

    @Test
    fun expenseIsSavedWithExactShares() = runTest {
        val me = db.friendDao().getMe()!!.id
        val anna = db.friendDao().insert(FriendEntity(name = "Анна"))
        val boris = db.friendDao().insert(FriendEntity(name = "Борис"))

        db.expenseDao().insertWithShares(
            expense(title = "Пицца", amount = "100.00", payerId = me),
            listOf(
                share(me, "33.34"),
                share(anna, "33.33"),
                share(boris, "33.33"),
            ),
        )

        val saved = db.expenseDao().observeAllWithShares().first().single()
        assertEquals("Пицца", saved.expense.title)
        assertEquals(BigDecimal("100.00"), saved.expense.amount)
        assertEquals(3, saved.shares.size)
        assertEquals(
            saved.expense.amount,
            saved.shares.fold(BigDecimal.ZERO) { sum, share -> sum + share.amount },
        )
    }

    @Test
    fun deletingExpenseDeletesItsShares() = runTest {
        val me = db.friendDao().getMe()!!.id
        val anna = db.friendDao().insert(FriendEntity(name = "Анна"))
        val expenseId = db.expenseDao().insertWithShares(
            expense(amount = "10.00", payerId = me),
            listOf(share(me, "5.00"), share(anna, "5.00")),
        )

        db.expenseDao().delete(expenseId)

        assertTrue(db.expenseDao().observeAllWithShares().first().isEmpty())
        assertEquals(0, db.friendDao().countUsages(anna))
    }

    @Test
    fun friendWithExpensesCannotBeDeleted() = runTest {
        val me = db.friendDao().getMe()!!.id
        val anna = db.friendDao().insert(FriendEntity(name = "Анна"))
        db.expenseDao().insertWithShares(
            expense(amount = "10.00", payerId = anna),
            listOf(share(me, "5.00"), share(anna, "5.00")),
        )

        assertEquals(2, db.friendDao().countUsages(anna))
        val failure = runCatching { db.friendDao().delete(anna) }.exceptionOrNull()
        assertTrue(failure is SQLiteConstraintException)
    }

    @Test
    fun ratesAreReplacedWithUpdateDate() = runTest {
        db.rateDao().replaceAll(
            listOf(
                RateEntity("USD", BigDecimal.ONE, updatedAt = 1L),
                RateEntity("EUR", BigDecimal("0.9"), updatedAt = 1L),
            ),
        )
        db.rateDao().replaceAll(listOf(RateEntity("EUR", BigDecimal("0.95"), updatedAt = 2L)))

        val rates = db.rateDao().observeAll().first()
        assertEquals(1, rates.size)
        assertEquals(BigDecimal("0.95"), rates.single().perUsd)
        assertEquals(2L, rates.single().updatedAt)
    }

    private fun expense(title: String = "Такси", amount: String, payerId: Long) = ExpenseEntity(
        title = title,
        amount = BigDecimal(amount),
        currency = "RUB",
        payerId = payerId,
        createdAt = System.currentTimeMillis(),
    )

    private fun share(friendId: Long, amount: String) =
        ExpenseShareEntity(expenseId = 0, friendId = friendId, amount = BigDecimal(amount))
}
