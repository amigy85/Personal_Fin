package com.personalfinanceos.feature.transactions.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import com.personalfinanceos.core.common.Result
import com.personalfinanceos.core.database.AppDatabase
import com.personalfinanceos.core.money.Money
import com.personalfinanceos.feature.accounts.data.AccountRepositoryImpl
import com.personalfinanceos.feature.accounts.domain.AccountDraft
import com.personalfinanceos.feature.accounts.domain.AccountId
import com.personalfinanceos.feature.accounts.domain.AccountType
import com.personalfinanceos.feature.accounts.domain.ArchiveAccount
import com.personalfinanceos.feature.accounts.domain.CreateAccount
import com.personalfinanceos.feature.transactions.domain.DeleteTransaction
import com.personalfinanceos.feature.transactions.domain.EditTransaction
import com.personalfinanceos.feature.transactions.domain.RecordTransaction
import com.personalfinanceos.feature.transactions.domain.TransactionDraft
import com.personalfinanceos.feature.transactions.domain.TransactionError
import com.personalfinanceos.feature.transactions.domain.TransactionType
import com.personalfinanceos.feature.transactions.domain.Transfer
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Behaviour tests for spec `transacoes`, run against the real [TransactionRepositoryImpl]
 * and [AccountRepositoryImpl] over an in-memory Room database — every scenario below has a
 * matching Given/When/Then in
 * `openspec/changes/add-accounts-and-transactions/specs/transacoes/spec.md`.
 */
@RunWith(RobolectricTestRunner::class)
class TransactionBehaviorTest {
    private lateinit var db: AppDatabase
    private lateinit var accountRepository: AccountRepositoryImpl
    private lateinit var transactionRepository: TransactionRepositoryImpl
    private lateinit var createAccount: CreateAccount
    private lateinit var archiveAccount: ArchiveAccount
    private lateinit var recordTransaction: RecordTransaction
    private lateinit var editTransaction: EditTransaction
    private lateinit var deleteTransaction: DeleteTransaction
    private lateinit var transfer: Transfer

    private val today = LocalDate.of(2026, 8, 26)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        accountRepository = AccountRepositoryImpl(db.accountDao())
        transactionRepository = TransactionRepositoryImpl(db.transactionDao(), db.accountDao())
        createAccount = CreateAccount(accountRepository)
        archiveAccount = ArchiveAccount(accountRepository)
        recordTransaction = RecordTransaction(transactionRepository, accountRepository, today = { today })
        editTransaction = EditTransaction(transactionRepository, accountRepository, today = { today })
        deleteTransaction = DeleteTransaction(transactionRepository)
        transfer = Transfer(transactionRepository, accountRepository, today = { today })
    }

    @After
    fun tearDown() = db.close()

    private suspend fun account(
        name: String,
        initial: String = "10.000,00",
        type: AccountType = AccountType.M_PESA,
    ): AccountId = (createAccount(AccountDraft(name, type, Money.parse(initial)!!, "MZN")) as Result.Ok).value

    private fun expenseDraft(accountId: AccountId, amount: String, date: LocalDate = today) =
        TransactionDraft(accountId, TransactionType.EXPENSE, Money.parse(amount)!!, "MZN", date, null)

    private fun incomeDraft(accountId: AccountId, amount: String, date: LocalDate = today) =
        TransactionDraft(accountId, TransactionType.INCOME, Money.parse(amount)!!, "MZN", date, null)

    // --- Registo manual de despesa ---

    @Test
    fun `expense recorded successfully confirms and reduces the balance`() = runTest {
        val id = account("M-Pesa", initial = "10.000,00")
        val result = recordTransaction(expenseDraft(id, "2.500,00"))
        assertIs<Result.Ok<*>>(result)
        assertEquals(Money.parse("7.500,00"), (result as Result.Ok).value.resultingBalance)
    }

    @Test
    fun `zero or negative amount is rejected`() = runTest {
        val id = account("Conta")
        assertEquals(Result.Err(TransactionError.AmountNotPositive), recordTransaction(expenseDraft(id, "0,00")))
    }

    @Test
    fun `insufficient balance still records with a warning signal, never blocking`() = runTest {
        val id = account("Conta", initial = "1.000,00")
        val result = recordTransaction(expenseDraft(id, "2.500,00"))
        assertIs<Result.Ok<*>>(result)
        val outcome = (result as Result.Ok).value
        assertEquals(Money.parse("-1.500,00"), outcome.resultingBalance)
        assertTrue(outcome.resultingBalance.isNegative)
    }

    @Test
    fun `an archived account is rejected for a new expense (also contas spec, 'Movimento sobre conta arquivada')`() = runTest {
        val id = account("Conta")
        archiveAccount(id)
        assertEquals(Result.Err(TransactionError.AccountArchived), recordTransaction(expenseDraft(id, "100,00")))
    }

    // --- Registo manual de receita ---

    @Test
    fun `salary income increases the balance`() = runTest {
        val id = account("Salário BCI", initial = "40.000,00")
        val result = recordTransaction(incomeDraft(id, "85.000,00"))
        assertEquals(Money.parse("125.000,00"), (result as Result.Ok).value.resultingBalance)
    }

    @Test
    fun `income and expense on the same day both land in the account`() = runTest {
        val id = account("Conta", initial = "0,00")
        recordTransaction(incomeDraft(id, "85.000,00"))
        val result = recordTransaction(expenseDraft(id, "20.000,00"))
        assertEquals(Money.parse("65.000,00"), (result as Result.Ok).value.resultingBalance)

        transactionRepository.observeByAccount(id).test { assertEquals(2, awaitItem().size) }
    }

    // --- Data do movimento não futura ---

    @Test
    fun `a transaction dated tomorrow is rejected`() = runTest {
        val id = account("Conta")
        val result = recordTransaction(expenseDraft(id, "10,00", date = today.plusDays(1)))
        assertEquals(Result.Err(TransactionError.FutureDate), result)
    }

    @Test
    fun `a transaction dated today is accepted`() = runTest {
        val id = account("Conta")
        assertIs<Result.Ok<*>>(recordTransaction(expenseDraft(id, "10,00", date = today)))
    }

    @Test
    fun `a backdated transaction is accepted and reflected in the current balance`() = runTest {
        val id = account("Conta", initial = "1.000,00")
        val result = recordTransaction(expenseDraft(id, "100,00", date = today.minusDays(3)))
        assertEquals(Money.parse("900,00"), (result as Result.Ok).value.resultingBalance)
    }

    // --- Edição de movimento ---

    @Test
    fun `correcting the amount recalculates the balance`() = runTest {
        val id = account("Conta", initial = "10.000,00")
        val recorded = (recordTransaction(expenseDraft(id, "2.500,00")) as Result.Ok).value
        editTransaction(recorded.transactionId, expenseDraft(id, "3.000,00"))

        accountRepository.observeById(id).test { assertEquals(Money.parse("7.000,00"), awaitItem()!!.confirmedBalance) }
    }

    @Test
    fun `moving a transaction to another account corrects both balances`() = runTest {
        val accountA = account("A", initial = "10.000,00")
        val accountB = account("B", initial = "5.000,00")
        val recorded = (recordTransaction(expenseDraft(accountA, "2.500,00")) as Result.Ok).value

        editTransaction(recorded.transactionId, expenseDraft(accountB, "2.500,00"))

        accountRepository.observeById(accountA).test { assertEquals(Money.parse("10.000,00"), awaitItem()!!.confirmedBalance) }
        accountRepository.observeById(accountB).test { assertEquals(Money.parse("2.500,00"), awaitItem()!!.confirmedBalance) }
    }

    @Test
    fun `editing into an archived account is refused and the original is untouched`() = runTest {
        val accountA = account("A", initial = "10.000,00")
        val archived = account("B")
        archiveAccount(archived)
        val recorded = (recordTransaction(expenseDraft(accountA, "2.500,00")) as Result.Ok).value

        val result = editTransaction(recorded.transactionId, expenseDraft(archived, "2.500,00"))
        assertEquals(Result.Err(TransactionError.AccountArchived), result)

        accountRepository.observeById(accountA).test { assertEquals(Money.parse("7.500,00"), awaitItem()!!.confirmedBalance) }
    }

    // --- Eliminação de movimento ---

    @Test
    fun `confirmed deletion restores the balance`() = runTest {
        val id = account("Conta", initial = "10.000,00")
        val recorded = (recordTransaction(expenseDraft(id, "2.500,00")) as Result.Ok).value
        deleteTransaction(recorded.transactionId)

        accountRepository.observeById(id).test { assertEquals(Money.parse("10.000,00"), awaitItem()!!.confirmedBalance) }
        transactionRepository.observeByAccount(id).test { assertEquals(emptyList(), awaitItem()) }
    }

    @Test
    fun `cancelling a deletion leaves the transaction and balance untouched`() = runTest {
        val id = account("Conta", initial = "10.000,00")
        recordTransaction(expenseDraft(id, "2.500,00"))
        // Cancelling means the UI never calls DeleteTransaction at all — nothing to invoke.

        accountRepository.observeById(id).test { assertEquals(Money.parse("7.500,00"), awaitItem()!!.confirmedBalance) }
        transactionRepository.observeByAccount(id).test { assertEquals(1, awaitItem().size) }
    }

    // --- Transferência entre contas ---

    @Test
    fun `a transfer moves money between two accounts and leaves the aggregate unchanged`() = runTest {
        val a = account("A", initial = "40.000,00")
        val b = account("B", initial = "5.000,00")
        val result = transfer(a, b, Money.parse("10.000,00")!!, today, null)
        assertIs<Result.Ok<*>>(result)

        accountRepository.observeById(a).test { assertEquals(Money.parse("30.000,00"), awaitItem()!!.confirmedBalance) }
        accountRepository.observeById(b).test { assertEquals(Money.parse("15.000,00"), awaitItem()!!.confirmedBalance) }
        accountRepository.observeAggregateBalance().test { assertEquals(Money.parse("45.000,00"), awaitItem()) }
    }

    @Test
    fun `a transfer never contributes to income or expense totals`() = runTest {
        val a = account("A", initial = "40.000,00")
        val b = account("B", initial = "5.000,00")
        transfer(a, b, Money.parse("10.000,00")!!, today, null)

        db.transactionDao().observeTotalExpenseMinor(today.toEpochDay() - 1, today.toEpochDay() + 1).test {
            assertEquals(0L, awaitItem())
        }
        db.transactionDao().observeTotalIncomeMinor(today.toEpochDay() - 1, today.toEpochDay() + 1).test {
            assertEquals(0L, awaitItem())
        }
    }

    @Test
    fun `same account as source and destination is rejected`() = runTest {
        val a = account("A")
        val result = transfer(a, a, Money.parse("10,00")!!, today, null)
        assertEquals(Result.Err(TransactionError.SameAccount), result)
    }

    @Test
    fun `deleting a transfer removes both legs and restores both balances`() = runTest {
        val a = account("A", initial = "40.000,00")
        val b = account("B", initial = "5.000,00")
        val transferId = (transfer(a, b, Money.parse("10.000,00")!!, today, null) as Result.Ok).value

        var legId: com.personalfinanceos.feature.transactions.domain.TransactionId? = null
        transactionRepository.observeByAccount(a).test {
            legId = awaitItem().first { it.transferGroupId?.value == transferId.value }.id
            cancelAndIgnoreRemainingEvents()
        }
        deleteTransaction(legId!!)

        accountRepository.observeById(a).test { assertEquals(Money.parse("40.000,00"), awaitItem()!!.confirmedBalance) }
        accountRepository.observeById(b).test { assertEquals(Money.parse("5.000,00"), awaitItem()!!.confirmedBalance) }
    }

    @Test
    fun `a failure mid-transfer leaves neither leg persisted and both balances unchanged`() = runTest {
        val a = account("A", initial = "40.000,00")
        // References an account id that does not exist, forcing the repository write to fail.
        val badTarget = AccountId("does-not-exist")

        val result = transactionRepository.transfer(a, badTarget, Money.parse("10.000,00")!!, today, null)
        assertIs<Result.Err<*>>(result)

        accountRepository.observeById(a).test { assertEquals(Money.parse("40.000,00"), awaitItem()!!.confirmedBalance) }
        transactionRepository.observeByAccount(a).test { assertEquals(emptyList(), awaitItem()) }
    }

    // --- Listagem de movimentos ---

    @Test
    fun `transactions for an account list most recent first`() = runTest {
        val id = account("Conta", initial = "10.000,00")
        recordTransaction(expenseDraft(id, "10,00", date = today.minusDays(2)))
        recordTransaction(expenseDraft(id, "20,00", date = today.minusDays(1)))
        recordTransaction(expenseDraft(id, "30,00", date = today))

        transactionRepository.observeByAccount(id).test {
            val dates = awaitItem().map { it.occurredAt }
            assertEquals(dates.sortedDescending(), dates)
        }
    }

    @Test
    fun `a freshly created account has no transactions`() = runTest {
        val id = account("Conta")
        transactionRepository.observeByAccount(id).test { assertEquals(emptyList(), awaitItem()) }
    }

    @Test
    fun `two transactions on the same date list the most recently recorded first`() = runTest {
        val id = account("Conta", initial = "10.000,00")
        recordTransaction(expenseDraft(id, "10,00"))
        val second = (recordTransaction(expenseDraft(id, "20,00")) as Result.Ok).value

        transactionRepository.observeByAccount(id).test {
            val ids = awaitItem().map { it.id }
            assertEquals(second.transactionId, ids.first())
        }
    }

    // --- Moeda do movimento igual à da conta ---

    @Test
    fun `a transaction inherits the account currency without asking the user`() = runTest {
        val id = account("Conta")
        val txId = (recordTransaction(expenseDraft(id, "10,00")) as Result.Ok).value.transactionId
        transactionRepository.observeByAccount(id).test {
            assertEquals("MZN", awaitItem().first { it.id == txId }.currency)
        }
    }

    @Test
    fun `a mismatched currency is rejected`() = runTest {
        val id = account("Conta")
        val draft = TransactionDraft(id, TransactionType.EXPENSE, Money.parse("10,00")!!, "USD", today, null)
        assertEquals(Result.Err(TransactionError.CurrencyMismatch), recordTransaction(draft))
    }
}
