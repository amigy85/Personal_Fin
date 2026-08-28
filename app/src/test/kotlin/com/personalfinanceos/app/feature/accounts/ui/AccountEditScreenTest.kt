package com.personalfinanceos.app.feature.accounts.ui

import com.personalfinanceos.app.testing.waitForAsyncWork

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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
import com.personalfinanceos.feature.accounts.domain.EditAccount
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertFalse

@RunWith(RobolectricTestRunner::class)
class AccountEditScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var db: AppDatabase
    private lateinit var accountRepository: AccountRepository
    private lateinit var createAccount: CreateAccount
    private lateinit var editAccount: EditAccount

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        accountRepository = AccountRepositoryImpl(db.accountDao())
        createAccount = CreateAccount(accountRepository)
        editAccount = EditAccount(accountRepository)
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `creating an account with a name already taken shows an error and does not navigate away`(): Unit = runBlocking {
        createAccount(AccountDraft("M-Pesa", AccountType.M_PESA, Money.parse("0,00")!!))

        var doneCalled = false
        composeTestRule.setContent {
            AccountEditScreen(
                accountRepository = accountRepository,
                createAccount = createAccount,
                editAccount = editAccount,
                editingAccountId = null,
                onDone = { doneCalled = true },
            )
        }

        composeTestRule.onNodeWithText("Nome").performTextInput("M-Pesa")
        composeTestRule.onNodeWithText("Criar conta").performClick()
        composeTestRule.waitForAsyncWork()

        composeTestRule.onNodeWithText("Já existe uma conta com esse nome.").assertExists()
        assertFalse(doneCalled, "onDone() must not fire when creation is refused")
    }
}
