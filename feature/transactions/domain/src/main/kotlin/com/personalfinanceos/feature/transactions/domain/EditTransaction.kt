package com.personalfinanceos.feature.transactions.domain

import com.personalfinanceos.core.common.LogEvent
import com.personalfinanceos.core.common.LogOperation
import com.personalfinanceos.core.common.Logger
import com.personalfinanceos.core.common.NoOpLogger
import com.personalfinanceos.core.common.Result
import com.personalfinanceos.core.common.onErr
import com.personalfinanceos.core.common.onOk
import com.personalfinanceos.feature.accounts.domain.AccountRepository
import java.time.LocalDate

/** Balances affected by an edit are never recomputed explicitly — they are derived from
 *  the (now-updated) transaction row, so moving a transaction between accounts is enough
 *  to correct both. */
class EditTransaction(
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
    private val logger: Logger = NoOpLogger,
    private val today: () -> LocalDate = LocalDate::now,
) {
    suspend operator fun invoke(id: TransactionId, draft: TransactionDraft): Result<Unit, TransactionError> {
        if (!draft.amount.isPositive) {
            logger.log(LogEvent.OperationFailed(LogOperation.EDIT_TRANSACTION))
            return Result.Err(TransactionError.AmountNotPositive)
        }
        if (draft.occurredAt.isAfter(today())) {
            logger.log(LogEvent.OperationFailed(LogOperation.EDIT_TRANSACTION))
            return Result.Err(TransactionError.FutureDate)
        }

        val account = accountRepository.findById(draft.accountId)
        if (account == null) {
            logger.log(LogEvent.OperationFailed(LogOperation.EDIT_TRANSACTION))
            return Result.Err(TransactionError.NotFound)
        }
        if (account.isArchived) {
            logger.log(LogEvent.OperationFailed(LogOperation.EDIT_TRANSACTION))
            return Result.Err(TransactionError.AccountArchived)
        }
        if (draft.currency != account.currency) {
            logger.log(LogEvent.OperationFailed(LogOperation.EDIT_TRANSACTION))
            return Result.Err(TransactionError.CurrencyMismatch)
        }

        return transactionRepository.edit(id, draft)
            .onOk { logger.log(LogEvent.OperationSucceeded(LogOperation.EDIT_TRANSACTION)) }
            .onErr { logger.log(LogEvent.OperationFailed(LogOperation.EDIT_TRANSACTION)) }
    }
}
