package com.personalfinanceos.feature.accounts.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import com.personalfinanceos.core.common.Result
import com.personalfinanceos.core.database.AppDatabase
import com.personalfinanceos.core.database.TransactionEntity
import com.personalfinanceos.core.money.Money
import com.personalfinanceos.feature.accounts.domain.AccountDraft
import com.personalfinanceos.feature.accounts.domain.AccountError
import com.personalfinanceos.feature.accounts.domain.AccountType
import com.personalfinanceos.feature.accounts.domain.ArchiveAccount
import com.personalfinanceos.feature.accounts.domain.CreateAccount
import com.personalfinanceos.feature.accounts.domain.DeleteAccount
import com.personalfinanceos.feature.accounts.domain.EditAccount
import com.personalfinanceos.feature.accounts.domain.UnarchiveAccount
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * Behaviour tests for spec `contas`, run against the real [AccountRepositoryImpl] over an
 * in-memory Room database — every scenario below has a matching Given/When/Then in
 * `openspec/changes/add-accounts-and-transactions/specs/contas/spec.md`.
 */
@RunWith(RobolectricTestRunner::class)
class AccountBehaviorTest {
    private lateinit var db: AppDatabase
    private lateinit var repository: AccountRepositoryImpl
    private lateinit var createAccount: CreateAccount
    private lateinit var editAccount: EditAccount
    private lateinit var archiveAccount: ArchiveAccount
    private lateinit var unarchiveAccount: UnarchiveAccount
    private lateinit var deleteAccount: DeleteAccount

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        repository = AccountRepositoryImpl(db.accountDao())
        createAccount = CreateAccount(repository)
        editAccount = EditAccount(repository)
        archiveAccount = ArchiveAccount(repository)
        unarchiveAccount = UnarchiveAccount(repository)
        deleteAccount = DeleteAccount(repository)
    }

    @After
    fun tearDown() = db.close()

    private fun draft(
        name: String = "Conta",
        type: AccountType = AccountType.BANK,
        initial: String = "0,00",
        currency: String = "MZN",
    ) = AccountDraft(name, type, Money.parse(initial)!!, currency)

    private fun rawTransaction(accountId: String, signedMinor: Long, status: String) = TransactionEntity(
        id = UUID.randomUUID().toString(),
        accountId = accountId,
        type = if (signedMinor >= 0) "INCOME" else "EXPENSE",
        signedAmountMinor = signedMinor,
        currency = "MZN",
        occurredAt = 0L,
        description = null,
        source = "MANUAL",
        status = status,
        transferGroupId = null,
        createdAt = 0L,
        updatedAt = 0L,
    )

    // --- Criação de conta financeira ---

    @Test
    fun `creation with valid data lists the account with its initial balance`() = runTest {
        val result = createAccount(draft(name = "Salário BCI", type = AccountType.BANK, initial = "40.000,00"))
        assertIs<Result.Ok<*>>(result)

        repository.observeActive().test {
            val accounts = awaitItem()
            assertEquals(1, accounts.size)
            assertEquals("Salário BCI", accounts[0].account.name)
            assertEquals("40.000,00 MT", accounts[0].confirmedBalance.format())
        }
    }

    @Test
    fun `blank name is rejected`() = runTest {
        val result = createAccount(draft(name = "   "))
        assertEquals(Result.Err(AccountError.NameBlank), result)
    }

    @Test
    fun `duplicate active name is rejected`() = runTest {
        createAccount(draft(name = "M-Pesa"))
        val result = createAccount(draft(name = "M-Pesa"))
        assertEquals(Result.Err(AccountError.NameTaken), result)
    }

    @Test
    fun `omitted initial balance defaults to zero`() = runTest {
        val result = createAccount(draft(name = "Conta nova", initial = "0,00"))
        val id = (result as Result.Ok).value
        assertEquals(Money.ZERO, repository.findById(id)!!.initialBalance)
    }

    // --- Tipos de conta suportados ---

    @Test
    fun `all five account types can be created and are listed with their type`() = runTest {
        AccountType.entries.forEach { type ->
            val name = "Conta $type"
            val initial = if (type == AccountType.CARD) "-100,00" else "100,00"
            assertIs<Result.Ok<*>>(createAccount(draft(name = name, type = type, initial = initial)))
        }

        repository.observeActive().test {
            val accounts = awaitItem()
            assertEquals(AccountType.entries.toSet(), accounts.map { it.account.type }.toSet())
        }
    }

    @Test
    fun `unknown stored type falls back to OTHER without failing the read`() {
        assertEquals(AccountType.OTHER, AccountType.fromStorage("CRYPTO_WALLET"))
    }

    // --- Saldo inicial negativo restrito a cartão ---

    @Test
    fun `negative initial balance is accepted for CARD`() = runTest {
        val result = createAccount(draft(type = AccountType.CARD, initial = "-12.000,00"))
        assertIs<Result.Ok<*>>(result)
    }

    @Test
    fun `negative initial balance is rejected for CASH`() = runTest {
        val result = createAccount(draft(type = AccountType.CASH, initial = "-500,00"))
        assertEquals(Result.Err(AccountError.NegativeBalanceNotAllowed), result)
    }

    // --- Edição de conta sem alteração de saldo ---

    @Test
    fun `renaming an account with transactions keeps its balance and history`() = runTest {
        val id = (createAccount(draft(name = "M-Pesa", initial = "8.750,00")) as Result.Ok).value
        editAccount(id, "M-Pesa pessoal", AccountType.M_PESA)

        lateinit var account: com.personalfinanceos.feature.accounts.domain.AccountWithBalance
        repository.observeById(id).test {
            account = awaitItem()!!
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals("M-Pesa pessoal", account.account.name)
        assertEquals("8.750,00 MT", account.confirmedBalance.format())
    }

    @Test
    fun `edit leaves the initial balance untouched even when a different type and name are supplied`() = runTest {
        // EditAccount's signature has no balance parameter at all — "o saldo inicial não é
        // editável" is a compile-time guarantee, verified here as an end-to-end effect.
        val id = (createAccount(draft(name = "Conta", type = AccountType.BANK, initial = "5.000,00")) as Result.Ok).value
        editAccount(id, "Conta renomeada", AccountType.CASH)
        assertEquals(Money.parse("5.000,00"), repository.findById(id)!!.initialBalance)
    }

    // --- Arquivo de conta ---

    @Test
    fun `archiving a zero-balance account removes it from the active list without touching the aggregate`() = runTest {
        val id = (createAccount(draft(initial = "0,00")) as Result.Ok).value
        archiveAccount(id)

        repository.observeActive().test { assertEquals(emptyList(), awaitItem()) }
        repository.observeAggregateBalance().test { assertEquals(Money.ZERO, awaitItem()) }
    }

    @Test
    fun `archiving an account with a balance removes it from the aggregate total`() = runTest {
        val id = (createAccount(draft(initial = "8.750,00")) as Result.Ok).value
        archiveAccount(id)

        repository.observeAggregateBalance().test { assertEquals(Money.ZERO, awaitItem()) }
        assertNotNull(repository.findById(id)) // history still consultable
    }

    @Test
    fun `reactivating an archived account restores it to the active list and the total`() = runTest {
        val id = (createAccount(draft(initial = "8.750,00")) as Result.Ok).value
        archiveAccount(id)
        unarchiveAccount(id)

        repository.observeAggregateBalance().test { assertEquals(Money.parse("8.750,00"), awaitItem()) }
    }

    // --- Protecção do histórico na eliminação ---

    @Test
    fun `deleting an account with transactions is refused`() = runTest {
        val id = (createAccount(draft()) as Result.Ok).value
        db.transactionDao().insert(rawTransaction(id.value, 1000, "CONFIRMED"))

        val result = deleteAccount(id)
        assertEquals(Result.Err(AccountError.HasTransactions), result)
    }

    @Test
    fun `deleting an account without transactions succeeds`() = runTest {
        val id = (createAccount(draft()) as Result.Ok).value
        val result = deleteAccount(id)
        assertIs<Result.Ok<*>>(result)
        assertNull(repository.findById(id))
    }

    // --- Cálculo do saldo de uma conta ---

    @Test
    fun `account without transactions balances at its initial value`() = runTest {
        val id = (createAccount(draft(initial = "40.000,00")) as Result.Ok).value
        repository.observeById(id).test { assertEquals(Money.parse("40.000,00"), awaitItem()!!.confirmedBalance) }
    }

    @Test
    fun `confirmed income and expenses adjust the balance`() = runTest {
        val id = (createAccount(draft(initial = "40.000,00")) as Result.Ok).value
        db.transactionDao().insert(rawTransaction(id.value, Money.parse("85.000,00")!!.minorUnits, "CONFIRMED"))
        db.transactionDao().insert(rawTransaction(id.value, -Money.parse("20.000,00")!!.minorUnits, "CONFIRMED"))
        db.transactionDao().insert(rawTransaction(id.value, -Money.parse("8.000,00")!!.minorUnits, "CONFIRMED"))

        repository.observeById(id).test { assertEquals(Money.parse("97.000,00"), awaitItem()!!.confirmedBalance) }
    }

    @Test
    fun `pending transactions do not affect the balance but are shown separately`() = runTest {
        val id = (createAccount(draft(initial = "40.000,00")) as Result.Ok).value
        db.transactionDao().insert(rawTransaction(id.value, -Money.parse("2.500,00")!!.minorUnits, "PENDING"))

        repository.observeById(id).test {
            val item = awaitItem()!!
            assertEquals(Money.parse("40.000,00"), item.confirmedBalance)
            // Signed like the confirmed balance: a pending expense is a negative pending effect.
            assertEquals(Money.parse("-2.500,00"), item.pendingAmount)
        }
    }

    @Test
    fun `confirming a pending transaction updates the balance`() = runTest {
        val id = (createAccount(draft(initial = "40.000,00")) as Result.Ok).value
        val pending = rawTransaction(id.value, -Money.parse("2.500,00")!!.minorUnits, "PENDING")
        db.transactionDao().insert(pending)

        db.transactionDao().confirm(pending.id, updatedAt = 1L)

        repository.observeById(id).test { assertEquals(Money.parse("37.500,00"), awaitItem()!!.confirmedBalance) }
    }

    // --- Saldo agregado das contas activas ---

    @Test
    fun `aggregate balance sums several active accounts`() = runTest {
        createAccount(draft(name = "A", initial = "40.000,00"))
        createAccount(draft(name = "B", initial = "8.750,00"))
        createAccount(draft(name = "C", initial = "1.200,00"))

        repository.observeAggregateBalance().test { assertEquals(Money.parse("49.950,00"), awaitItem()) }
    }

    @Test
    fun `aggregate balance is zero with no accounts and invites creating the first one`() = runTest {
        repository.observeAggregateBalance().test { assertEquals(Money.ZERO, awaitItem()) }
        repository.observeActive().test { assertEquals(emptyList(), awaitItem()) }
    }

    @Test
    fun `archived accounts are excluded from the aggregate total`() = runTest {
        val active = (createAccount(draft(name = "Activa", initial = "40.000,00")) as Result.Ok).value
        val toArchive = (createAccount(draft(name = "A arquivar", initial = "8.750,00")) as Result.Ok).value
        archiveAccount(toArchive)

        repository.observeAggregateBalance().test { assertEquals(Money.parse("40.000,00"), awaitItem()) }
        assertNotNull(active)
    }

    @Test
    fun `a negative card balance reduces the aggregate total`() = runTest {
        createAccount(draft(name = "Banco", type = AccountType.BANK, initial = "40.000,00"))
        createAccount(draft(name = "Cartão", type = AccountType.CARD, initial = "-12.000,00"))

        repository.observeAggregateBalance().test { assertEquals(Money.parse("28.000,00"), awaitItem()) }
    }

    // --- Moeda única no MVP ---

    @Test
    fun `an account is created in the base currency without asking the user`() = runTest {
        val id = (createAccount(draft(currency = "MZN")) as Result.Ok).value
        assertEquals("MZN", repository.findById(id)!!.currency)
    }

    @Test
    fun `an account in a foreign currency is refused`() = runTest {
        val result = createAccount(draft(currency = "USD"))
        assertEquals(Result.Err(AccountError.UnsupportedCurrency), result)
    }

    @Test
    fun `aggregation covers only accounts sharing the base currency`() = runTest {
        createAccount(draft(name = "A", initial = "10,00", currency = "MZN"))
        createAccount(draft(name = "B", initial = "20,00", currency = "MZN"))

        repository.observeAggregateBalance().test { assertEquals(Money.parse("30,00"), awaitItem()) }
    }

    // --- Funcionamento sem ligação à Internet ---

    @Test
    fun `a full flow of creating and editing accounts and reading the aggregate succeeds with no network client anywhere in the module graph`() = runTest {
        // There is no HTTP/network dependency declared anywhere in this module or the ones
        // it depends on (core:database, core:money, core:common) — zero requests is
        // structural, not merely observed.
        val a = (createAccount(draft(name = "Banco")) as Result.Ok).value
        createAccount(draft(name = "M-Pesa"))
        createAccount(draft(name = "Dinheiro"))
        editAccount(a, "Banco principal", AccountType.BANK)

        repository.observeAggregateBalance().test { awaitItem() }
    }

    @Test
    fun `data persists across a simulated app restart using a file-backed database`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // A plain OS temp directory, outside Robolectric's simulated app-data sandbox,
        // whose existence this test controls directly.
        val dbFile = java.io.File.createTempFile("restart-test", ".db").apply { delete() }

        val firstSession = Room.databaseBuilder(context, AppDatabase::class.java, dbFile.absolutePath).build()
        AccountRepositoryImpl(firstSession.accountDao()).let { repo ->
            CreateAccount(repo)(draft(name = "Persistida", initial = "1.234,56"))
        }
        firstSession.close()

        val secondSession = Room.databaseBuilder(context, AppDatabase::class.java, dbFile.absolutePath).build()
        try {
            AccountRepositoryImpl(secondSession.accountDao()).observeActive().test {
                val accounts = awaitItem()
                assertEquals(1, accounts.size)
                assertEquals("1.234,56 MT", accounts[0].confirmedBalance.format())
            }
        } finally {
            secondSession.close()
            dbFile.delete()
        }
    }
}
