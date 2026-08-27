package com.personalfinanceos.app

import android.content.Context
import com.personalfinanceos.app.logging.AndroidLogcatLogger
import com.personalfinanceos.core.common.Logger
import com.personalfinanceos.core.database.AppDatabase
import com.personalfinanceos.feature.accounts.data.AccountRepositoryImpl
import com.personalfinanceos.feature.accounts.domain.AccountRepository
import com.personalfinanceos.feature.accounts.domain.ArchiveAccount
import com.personalfinanceos.feature.accounts.domain.CreateAccount
import com.personalfinanceos.feature.accounts.domain.DeleteAccount
import com.personalfinanceos.feature.accounts.domain.EditAccount
import com.personalfinanceos.feature.accounts.domain.UnarchiveAccount
import com.personalfinanceos.feature.transactions.data.TransactionRepositoryImpl
import com.personalfinanceos.feature.transactions.domain.ConfirmTransaction
import com.personalfinanceos.feature.transactions.domain.DeleteTransaction
import com.personalfinanceos.feature.transactions.domain.EditTransaction
import com.personalfinanceos.feature.transactions.domain.RecordTransaction
import com.personalfinanceos.feature.transactions.domain.Transfer
import com.personalfinanceos.feature.transactions.domain.TransactionRepository

/**
 * The whole application's dependency graph, built once here. Manual DI in the MVP, per
 * project.md — Hilt enters only when the graph outgrows this class.
 */
class AppContainer(context: Context) {
    private val database: AppDatabase = AppDatabase.build(context)
    private val logger: Logger = AndroidLogcatLogger()

    val accountRepository: AccountRepository = AccountRepositoryImpl(database.accountDao())
    val transactionRepository: TransactionRepository =
        TransactionRepositoryImpl(database.transactionDao(), database.accountDao())

    val createAccount = CreateAccount(accountRepository, logger)
    val editAccount = EditAccount(accountRepository, logger)
    val archiveAccount = ArchiveAccount(accountRepository, logger)
    val unarchiveAccount = UnarchiveAccount(accountRepository, logger)
    val deleteAccount = DeleteAccount(accountRepository, logger)

    val recordTransaction = RecordTransaction(transactionRepository, accountRepository, logger)
    val editTransaction = EditTransaction(transactionRepository, accountRepository, logger)
    val deleteTransaction = DeleteTransaction(transactionRepository, logger)
    val confirmTransaction = ConfirmTransaction(transactionRepository, logger)
    val transfer = Transfer(transactionRepository, accountRepository, logger)
}
