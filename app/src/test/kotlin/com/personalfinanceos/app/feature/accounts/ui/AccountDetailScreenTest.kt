package com.personalfinanceos.app.feature.accounts.ui

import com.personalfinanceos.app.testing.waitForAsyncWork

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.personalfinanceos.core.common.Result
import com.personalfinanceos.core.database.AppDatabase
import com.personalfinanceos.core.money.Money
import com.personalfinanceos.feature.accounts.data.AccountRepositoryImpl
import com.personalfinanceos.feature.accounts.domain.AccountDraft
import com.personalfinanceos.feature.accounts.domain.AccountRepository
import com.personalfinanceos.feature.accounts.domain.AccountType
import com.personalfinanceos.feature.accounts.domain.ArchiveAccount
import com.personalfinanceos.feature.accounts.domain.CreateAccount
import com.personalfinanceos.feature.accounts.domain.DeleteAccount
import com.personalfinanceos.feature.accounts.domain.EditAccount
import com.personalfinanceos.feature.accounts.domain.UnarchiveAccount
import com.personalfinanceos.feature.transactions.data.TransactionRepositoryImpl
import com.personalfinanceos.feature.transactions.domain.DeleteTransaction
import com.personalfinanceos.feature.transactions.domain.RecordTransaction
import com.personalfinanceos.feature.transactions.domain.TransactionDraft
import com.personalfinanceos.feature.transactions.domain.TransactionRepository
import com.personalfinanceos.feature.transactions.domain.TransactionType
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Screen-level tests for the two error paths a fork found broken by hand on a real device:
 * deleting an account that has transactions, and offering an archived account as a
 * movement destination. Both had domain-level test coverage (the repository/use case
 * returned the right typed error) but no test asserting what the *screen* does with that
 * error — which is exactly where the bug was.
 */
@RunWith(RobolectricTestRunner::class)
class AccountDetailScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var db: AppDatabase
    private lateinit var accountRepository: AccountRepository
    private lateinit var transactionRepository: TransactionRepository
    private lateinit var createAccount: CreateAccount
    private lateinit var archiveAccount: ArchiveAccount
    private lateinit var unarchiveAccount: UnarchiveAccount
    private lateinit var deleteAccount: DeleteAccount
    private lateinit var deleteTransaction: DeleteTransaction
    private lateinit var recordTransaction: RecordTransaction

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        accountRepository = AccountRepositoryImpl(db.accountDao())
        transactionRepository = TransactionRepositoryImpl(db.transactionDao(), db.accountDao())
        createAccount = CreateAccount(accountRepository)
        archiveAccount = ArchiveAccount(accountRepository)
        unarchiveAccount = UnarchiveAccount(accountRepository)
        deleteAccount = DeleteAccount(accountRepository)
        deleteTransaction = DeleteTransaction(transactionRepository)
        recordTransaction = RecordTransaction(transactionRepository, accountRepository)
    }

    @After
    fun tearDown() = db.close()

    private fun setContent(accountId: String, onBack: () -> Unit) {
        composeTestRule.setContent {
            AccountDetailScreen(
                accountId = accountId,
                accountRepository = accountRepository,
                transactionRepository = transactionRepository,
                archiveAccount = archiveAccount,
                unarchiveAccount = unarchiveAccount,
                deleteAccount = deleteAccount,
                deleteTransaction = deleteTransaction,
                onBack = onBack,
                onAddExpense = {},
                onAddIncome = {},
                onTransfer = {},
                onEditTransaction = {},
            )
        }
    }

    @Test
    fun `deleting an account with transactions shows an error, does not navigate away, and the account still exists`(): Unit = runBlocking {
        val id = (createAccount(AccountDraft("Conta com movimentos", AccountType.BANK, Money.parse("1.000,00")!!)) as Result.Ok).value
        recordTransaction(
            TransactionDraft(id, TransactionType.EXPENSE, Money.parse("100,00")!!, "MZN", LocalDate.now(), null),
        )

        var backCalled = false
        setContent(id.value) { backCalled = true }

        composeTestRule.onNodeWithText("Eliminar conta").performClick()
        composeTestRule.waitForAsyncWork()

        // The observable effect a user actually sees: the error message on screen.
        composeTestRule.onNodeWithText("Esta conta tem movimentos associados. Arquive-a em vez de eliminar.").assertExists()
        // Not merely "no exception" — the screen must not have navigated away...
        assertFalse(backCalled, "onBack() must not fire when deletion is refused")
        // ...and the account must genuinely still be there, not just the message shown.
        assertNotNull(accountRepository.findById(id))
    }

    @Test
    fun `an archived account does not offer expense, income or transfer as a destination`(): Unit = runBlocking {
        val id = (createAccount(AccountDraft("Conta arquivada", AccountType.BANK, Money.parse("0,00")!!)) as Result.Ok).value
        archiveAccount(id)

        setContent(id.value) {}
        composeTestRule.waitForAsyncWork()

        composeTestRule.onNodeWithText("Despesa").assertDoesNotExist()
        composeTestRule.onNodeWithText("Receita").assertDoesNotExist()
        composeTestRule.onNodeWithText("Transferir").assertDoesNotExist()
        composeTestRule.onNodeWithText("Conta arquivada — não aceita novos movimentos.").assertExists()
    }

    @Test
    fun `reactivating into a name already taken by an active account shows an error and stays archived`(): Unit = runBlocking {
        createAccount(AccountDraft("Duplicada", AccountType.BANK, Money.parse("0,00")!!))
        val archivedId = (createAccount(AccountDraft("Duplicada temp", AccountType.BANK, Money.parse("0,00")!!)) as Result.Ok).value
        archiveAccount(archivedId)
        // Rename the archived account (still archived) to collide with the active one.
        EditAccount(accountRepository)(archivedId, "Duplicada", AccountType.BANK)

        setContent(archivedId.value) {}

        composeTestRule.onNodeWithText("Reactivar").performClick()
        composeTestRule.waitForAsyncWork()

        composeTestRule.onNodeWithText("Já existe uma conta activa com esse nome.").assertExists()
        assertTrue(accountRepository.findById(archivedId)!!.isArchived, "account must remain archived when reactivation is refused")
    }
}
