package com.personalfinanceos.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

/** Verifies task 5.6: the income/expense total queries are each scoped to one `type`
 *  value, so a `TRANSFER` row can never reach either total — by construction, not by a
 *  filter someone could forget. */
@RunWith(RobolectricTestRunner::class)
class TransactionTotalsTest {
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `a transfer between two accounts leaves both monthly totals at zero`() = runTest {
        val accountA = testAccount(name = "Conta A")
        val accountB = testAccount(name = "Conta B")
        db.accountDao().insert(accountA)
        db.accountDao().insert(accountB)

        val groupId = "group-1"
        db.transactionDao().insertTransferPair(
            testTransaction(accountId = accountA.id, type = "TRANSFER", signedAmountMinor = -1_000_000, transferGroupId = groupId),
            testTransaction(accountId = accountB.id, type = "TRANSFER", signedAmountMinor = 1_000_000, transferGroupId = groupId),
        )

        db.transactionDao().observeTotalExpenseMinor(from = -1, to = 1).test {
            assertEquals(0L, awaitItem())
        }
        db.transactionDao().observeTotalIncomeMinor(from = -1, to = 1).test {
            assertEquals(0L, awaitItem())
        }
    }

    @Test
    fun `income and expense totals only ever sum their own type`() = runTest {
        val account = testAccount(name = "Conta")
        db.accountDao().insert(account)
        db.transactionDao().insert(testTransaction(accountId = account.id, type = "INCOME", signedAmountMinor = 8_500_000, occurredAt = 0))
        db.transactionDao().insert(testTransaction(accountId = account.id, type = "EXPENSE", signedAmountMinor = -2_000_000, occurredAt = 0))

        db.transactionDao().observeTotalIncomeMinor(from = -1, to = 1).test {
            assertEquals(8_500_000L, awaitItem())
        }
        db.transactionDao().observeTotalExpenseMinor(from = -1, to = 1).test {
            assertEquals(-2_000_000L, awaitItem())
        }
    }
}
