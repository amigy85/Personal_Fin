package com.personalfinanceos.app.feature.transactions.ui

import com.personalfinanceos.app.testing.waitForAsyncWork

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.personalfinanceos.core.common.Result
import com.personalfinanceos.core.database.AppDatabase
import com.personalfinanceos.core.money.Money
import com.personalfinanceos.feature.accounts.data.AccountRepositoryImpl
import com.personalfinanceos.feature.accounts.domain.AccountDraft
import com.personalfinanceos.feature.accounts.domain.AccountId
import com.personalfinanceos.feature.accounts.domain.AccountRepository
import com.personalfinanceos.feature.accounts.domain.AccountType
import com.personalfinanceos.feature.accounts.domain.CreateAccount
import com.personalfinanceos.feature.transactions.data.TransactionRepositoryImpl
import com.personalfinanceos.feature.transactions.domain.EditTransaction
import com.personalfinanceos.feature.transactions.domain.RecordTransaction
import com.personalfinanceos.feature.transactions.domain.TransactionRepository
import com.personalfinanceos.feature.transactions.domain.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Screen-level tests for TransactionEditScreen's error paths and date selector — invalid
 *  amount and future-date prevention were previously only asserted at the domain level. */
@RunWith(RobolectricTestRunner::class)
class TransactionEditScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var db: AppDatabase
    private lateinit var accountRepository: AccountRepository
    private lateinit var transactionRepository: TransactionRepository
    private lateinit var createAccount: CreateAccount
    private lateinit var recordTransaction: RecordTransaction
    private lateinit var editTransaction: EditTransaction

    private lateinit var accountIdValue: String
    private val accountId: AccountId get() = AccountId(accountIdValue)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        accountRepository = AccountRepositoryImpl(db.accountDao())
        transactionRepository = TransactionRepositoryImpl(db.transactionDao(), db.accountDao())
        createAccount = CreateAccount(accountRepository)
        recordTransaction = RecordTransaction(transactionRepository, accountRepository)
        editTransaction = EditTransaction(transactionRepository, accountRepository)
        accountIdValue = runBlocking {
            (createAccount(AccountDraft("Conta", AccountType.BANK, Money.parse("1.000,00")!!)) as Result.Ok).value.value
        }
    }

    @After
    fun tearDown() = db.close()

    private fun setContent(onDone: () -> Unit) {
        composeTestRule.setContent {
            TransactionEditScreen(
                accountId = accountId.value,
                accountRepository = accountRepository,
                transactionRepository = transactionRepository,
                recordTransaction = recordTransaction,
                editTransaction = editTransaction,
                type = TransactionType.EXPENSE,
                editingTransactionId = null,
                onDone = onDone,
            )
        }
    }

    @Test
    fun `a zero amount shows an error, does not navigate away, and records nothing`(): Unit = runBlocking {
        var doneCalled = false
        setContent { doneCalled = true }

        composeTestRule.onNodeWithText("Montante").performTextInput("0,00")
        composeTestRule.onNodeWithText("Registar").performClick()
        composeTestRule.waitForAsyncWork()

        composeTestRule.onNodeWithText("O montante tem de ser superior a zero.").assertExists()
        assertFalse(doneCalled, "onDone() must not fire when the amount is rejected")
        assertEquals(Money.parse("1.000,00"), accountRepository.findById(accountId)?.initialBalance)
    }

    @Test
    fun `the date selector offers no future date at all — prevention, not rejection after the fact`() {
        setContent {}

        val tomorrow = java.time.LocalDate.now().plusDays(1).toString()
        // "Hoje" is the newest option offered; nothing dated later exists as a choice.
        composeTestRule.onNodeWithText("Hoje").assertExists()
        composeTestRule.onNodeWithText("Ontem").assertExists()
        composeTestRule.onNodeWithText(tomorrow).assertDoesNotExist()
    }

    @Test
    fun `picking a backdated chip records the movement with that date, not today`(): Unit = runBlocking {
        var doneCalled = false
        setContent { doneCalled = true }

        composeTestRule.onNodeWithText("Montante").performTextInput("10,00")
        composeTestRule.onNodeWithText("Ontem").performClick()
        composeTestRule.onNodeWithText("Registar").performClick()
        composeTestRule.waitForAsyncWork()

        assertTrue(doneCalled, "a valid backdated expense must still be recorded")
        val transactions = transactionRepository.observeByAccount(accountId).first()
        assertEquals(1, transactions.size)
        assertEquals(java.time.LocalDate.now().minusDays(1), transactions.first().occurredAt)
    }
}
