package com.personalfinanceos.app

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Task 8.11: create two accounts, record an expense and an income, transfer between them,
 * and check the total after every step.
 *
 * Requires `connectedAndroidTest` — a running device or emulator.
 */
@RunWith(AndroidJUnit4::class)
class AccountsAndTransactionsFlowTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun createTwoAccounts_recordExpenseAndIncome_transfer_keepsTotalCorrect() {
        // Create account "Banco" with initial balance 10.000,00 MT.
        composeTestRule.onNodeWithContentDescription("Criar conta").performClick()
        composeTestRule.onNodeWithText("Nome").performTextInput("Banco")
        composeTestRule.onNodeWithText("Saldo inicial").performTextInput("10.000,00")
        composeTestRule.onNodeWithText("Criar conta").performClick()

        // Create account "M-Pesa" with initial balance 200,00 MT.
        composeTestRule.onNodeWithContentDescription("Criar conta").performClick()
        composeTestRule.onNodeWithText("Nome").performTextInput("M-Pesa")
        composeTestRule.onNodeWithText("Saldo inicial").performTextInput("200,00")
        composeTestRule.onNodeWithText("Criar conta").performClick()

        // Total so far: 10.000,00 + 200,00 = 10.200,00 MT.
        composeTestRule.onNodeWithText("10.200,00 MT").assertExists()
        composeTestRule.onNodeWithText("10.000,00 MT").assertExists() // Banco's own row
        composeTestRule.onNodeWithText("200,00 MT").assertExists() // M-Pesa's own row

        // Open "Banco" and record an expense of 2.500,00 MT.
        composeTestRule.onNodeWithText("Banco").performClick()
        composeTestRule.onNodeWithText("Despesa").performClick()
        composeTestRule.onNodeWithText("Montante").performTextInput("2.500,00")
        composeTestRule.onNodeWithText("Registar").performClick()

        // Record an income of 500,00 MT on the same account.
        composeTestRule.onNodeWithText("Receita").performClick()
        composeTestRule.onNodeWithText("Montante").performTextInput("500,00")
        composeTestRule.onNodeWithText("Registar").performClick()

        // Banco: 10.000,00 - 2.500,00 + 500,00 = 8.000,00 MT.
        composeTestRule.onNodeWithText("8.000,00 MT").assertExists()

        // Transfer 1.000,00 MT from Banco to M-Pesa — the account total after must reflect
        // the outflow only, never as an expense.
        composeTestRule.onNodeWithText("Transferir").performClick()
        // Each account name appears once in the "Origem" row and once in "Destino" — pick
        // the first occurrence (Origem) for Banco, the second (Destino) for M-Pesa.
        composeTestRule.onAllNodesWithText("Banco")[0].performClick()
        composeTestRule.onAllNodesWithText("M-Pesa")[1].performClick()
        composeTestRule.onNodeWithText("Montante").performTextInput("1.000,00")
        composeTestRule.onNodeWithText("Transferir").performClick()

        // Back on Banco's detail screen: 8.000,00 - 1.000,00 = 7.000,00 MT.
        composeTestRule.onNodeWithText("7.000,00 MT").assertExists()

        // Back to the account list, create a third account isolated to a single movement,
        // so editing and deleting exercise exactly one row with no ambiguity.
        composeTestRule.onNodeWithContentDescription("Voltar").performClick()
        composeTestRule.onNodeWithContentDescription("Criar conta").performClick()
        composeTestRule.onNodeWithText("Nome").performTextInput("Poupança")
        composeTestRule.onNodeWithText("Criar conta").performClick()

        composeTestRule.onNodeWithText("Poupança").performClick()
        composeTestRule.onNodeWithText("Despesa").performClick()
        composeTestRule.onNodeWithText("Montante").performTextInput("500,00")
        composeTestRule.onNodeWithText("Registar").performClick()
        // 0,00 - 500,00 is negative — task 8.8's non-blocking warning holds on this screen
        // until acknowledged, so record the movement stays recorded but requires this tap.
        composeTestRule.onNodeWithText("Aviso: o saldo desta conta ficou negativo.").assertExists()
        composeTestRule.onNodeWithText("Continuar").performClick()

        // Poupança: 0,00 - 500,00 = -500,00 MT — shown twice, once as the account's own
        // balance and once as the single movement's own amount (they coincide here).
        composeTestRule.onAllNodesWithText("-500,00 MT").assertCountEquals(2)

        // Edit the movement: correct the amount to 600,00 MT.
        composeTestRule.onNodeWithText("EXPENSE").performClick()
        composeTestRule.onNodeWithText("Montante").performTextClearance()
        composeTestRule.onNodeWithText("Montante").performTextInput("600,00")
        composeTestRule.onNodeWithText("Guardar").performClick()

        // Poupança: 0,00 - 600,00 = -600,00 MT (again, balance and the sole movement match).
        composeTestRule.onAllNodesWithText("-600,00 MT").assertCountEquals(2)

        // Delete the movement, confirming in the dialog — the balance is restored to 0,00 MT.
        composeTestRule.onNodeWithContentDescription("Eliminar movimento").performClick()
        composeTestRule.onNodeWithText("Eliminar").performClick()

        composeTestRule.onNodeWithText("0,00 MT").assertExists()
    }
}
