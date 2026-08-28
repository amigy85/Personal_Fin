package com.personalfinanceos.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.personalfinanceos.app.AppContainer
import com.personalfinanceos.app.feature.accounts.ui.AccountDetailScreen
import com.personalfinanceos.app.feature.accounts.ui.AccountEditScreen
import com.personalfinanceos.app.feature.accounts.ui.AccountListScreen
import com.personalfinanceos.app.feature.transactions.ui.TransactionEditScreen
import com.personalfinanceos.app.feature.transactions.ui.TransferScreen
import com.personalfinanceos.feature.transactions.domain.TransactionType

private object Routes {
    const val ACCOUNTS = "accounts"
    const val ACCOUNT_NEW = "accounts/new"
    const val ACCOUNT_EDIT = "accounts/{accountId}/edit"
    const val ACCOUNT_DETAIL = "accounts/{accountId}"
    const val TRANSACTION_NEW = "accounts/{accountId}/transaction/new/{type}"
    const val TRANSACTION_EDIT = "accounts/{accountId}/transaction/{transactionId}/edit"
    const val TRANSFER = "transfer"
}

@Composable
fun PersonalFinanceNavHost(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.ACCOUNTS) {
        composable(Routes.ACCOUNTS) {
            AccountListScreen(
                accountRepository = container.accountRepository,
                onAccountClick = { id -> navController.navigate("accounts/$id") },
                onCreateAccountClick = { navController.navigate(Routes.ACCOUNT_NEW) },
            )
        }

        composable(Routes.ACCOUNT_NEW) {
            AccountEditScreen(
                accountRepository = container.accountRepository,
                createAccount = container.createAccount,
                editAccount = container.editAccount,
                editingAccountId = null,
                onDone = { navController.popBackStack() },
            )
        }

        composable(
            Routes.ACCOUNT_EDIT,
            arguments = listOf(navArgument("accountId") { type = NavType.StringType }),
        ) { backStackEntry ->
            AccountEditScreen(
                accountRepository = container.accountRepository,
                createAccount = container.createAccount,
                editAccount = container.editAccount,
                editingAccountId = backStackEntry.arguments?.getString("accountId"),
                onDone = { navController.popBackStack() },
            )
        }

        composable(
            Routes.ACCOUNT_DETAIL,
            arguments = listOf(navArgument("accountId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val accountId = backStackEntry.arguments?.getString("accountId")!!
            AccountDetailScreen(
                accountId = accountId,
                accountRepository = container.accountRepository,
                transactionRepository = container.transactionRepository,
                archiveAccount = container.archiveAccount,
                unarchiveAccount = container.unarchiveAccount,
                deleteAccount = container.deleteAccount,
                deleteTransaction = container.deleteTransaction,
                onBack = { navController.popBackStack() },
                onAddExpense = { navController.navigate("accounts/$accountId/transaction/new/EXPENSE") },
                onAddIncome = { navController.navigate("accounts/$accountId/transaction/new/INCOME") },
                onTransfer = { navController.navigate(Routes.TRANSFER) },
                onEditTransaction = { transactionId ->
                    navController.navigate("accounts/$accountId/transaction/$transactionId/edit")
                },
            )
        }

        composable(
            Routes.TRANSACTION_NEW,
            arguments = listOf(
                navArgument("accountId") { type = NavType.StringType },
                navArgument("type") { type = NavType.StringType },
            ),
        ) { backStackEntry ->
            val accountId = backStackEntry.arguments?.getString("accountId")!!
            val type = TransactionType.valueOf(backStackEntry.arguments?.getString("type")!!)
            TransactionEditScreen(
                accountId = accountId,
                accountRepository = container.accountRepository,
                transactionRepository = container.transactionRepository,
                recordTransaction = container.recordTransaction,
                editTransaction = container.editTransaction,
                type = type,
                editingTransactionId = null,
                onDone = { navController.popBackStack() },
            )
        }

        composable(
            Routes.TRANSACTION_EDIT,
            arguments = listOf(
                navArgument("accountId") { type = NavType.StringType },
                navArgument("transactionId") { type = NavType.StringType },
            ),
        ) { backStackEntry ->
            val accountId = backStackEntry.arguments?.getString("accountId")!!
            val transactionId = backStackEntry.arguments?.getString("transactionId")!!
            TransactionEditScreen(
                accountId = accountId,
                accountRepository = container.accountRepository,
                transactionRepository = container.transactionRepository,
                recordTransaction = container.recordTransaction,
                editTransaction = container.editTransaction,
                type = TransactionType.EXPENSE,
                editingTransactionId = transactionId,
                onDone = { navController.popBackStack() },
            )
        }

        composable(Routes.TRANSFER) {
            TransferScreen(
                accountRepository = container.accountRepository,
                transfer = container.transfer,
                onDone = { navController.popBackStack() },
            )
        }
    }
}
