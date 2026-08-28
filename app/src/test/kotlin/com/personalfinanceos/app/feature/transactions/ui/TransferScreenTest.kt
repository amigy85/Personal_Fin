package com.personalfinanceos.app.feature.transactions.ui

import com.personalfinanceos.app.testing.waitForAsyncWork

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.personalfinanceos.core.database.AppDatabase
import com.personalfinanceos.core.money.Money
import com.personalfinanceos.feature.accounts.data.AccountRepositoryImpl
import com.personalfinanceos.feature.accounts.domain.AccountDraft
import com.personalfinanceos.feature.accounts.domain.AccountRepository
import com.personalfinanceos.feature.accounts.domain.AccountType
import com.personalfinanceos.feature.accounts.domain.CreateAccount
import com.personalfinanceos.feature.transactions.data.TransactionRepositoryImpl
import com.personalfinanceos.feature.transactions.domain.Transfer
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

/** Screen-level test for TransferScreen's "mesma conta" error path, previously only
 *  asserted at the domain level (TransactionBehaviorTest). */
@RunWith(RobolectricTestRunner::class)
class TransferScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var db: AppDatabase
    private lateinit var accountRepository: AccountRepository
    private lateinit var transfer: Transfer

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        accountRepository = AccountRepositoryImpl(db.accountDao())
        val transactionRepository = TransactionRepositoryImpl(db.transactionDao(), db.accountDao())
        transfer = Transfer(transactionRepository, accountRepository)
        runBlocking {
            CreateAccount(accountRepository)(AccountDraft("Única", AccountType.BANK, Money.parse("500,00")!!))
        }
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `picking the same account for source and destination shows an error, does not navigate away, and moves nothing`(): Unit = runBlocking {
        var doneCalled = false
        composeTestRule.setContent {
            TransferScreen(accountRepository = accountRepository, transfer = transfer, onDone = { doneCalled = true })
        }

        // "Única" appears once in the Origem row and once in the Destino row; tapping both
        // selects the same account for source and destination.
        composeTestRule.onAllNodesWithText("Única")[0].performClick()
        composeTestRule.onAllNodesWithText("Única")[1].performClick()
        composeTestRule.onNodeWithText("Montante").performTextInput("100,00")
        composeTestRule.onNodeWithText("Transferir").performClick()
        composeTestRule.waitForAsyncWork()

        composeTestRule.onNodeWithText("As contas têm de ser diferentes.").assertExists()
        assertFalse(doneCalled, "onDone() must not fire when the transfer is refused")

        val accounts = accountRepository.observeActive().first()
        assertEquals(Money.parse("500,00"), accounts.single().confirmedBalance)
    }
}
