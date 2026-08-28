package com.personalfinanceos.feature.transactions.domain

import com.personalfinanceos.core.common.LogEvent
import com.personalfinanceos.core.common.LogOperation
import com.personalfinanceos.core.common.Logger
import com.personalfinanceos.core.common.NoOpLogger
import com.personalfinanceos.core.common.Result
import com.personalfinanceos.core.common.onErr
import com.personalfinanceos.core.common.onOk
import com.personalfinanceos.core.money.Money
import com.personalfinanceos.feature.accounts.domain.AccountId
import com.personalfinanceos.feature.accounts.domain.AccountRepository
import java.time.LocalDate

/** Moves money between two of the user's own accounts. Written as a pair of signed
 *  entries sharing one `transfer_group_id`, atomically — never receipt nor despesa. */
class Transfer(
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
    private val logger: Logger = NoOpLogger,
    private val today: () -> LocalDate = LocalDate::now,
) {
    suspend operator fun invoke(
        from: AccountId,
        to: AccountId,
        amount: Money,
        date: LocalDate,
        note: String?,
    ): Result<TransferId, TransactionError> {
        if (from == to) {
            logger.log(LogEvent.OperationFailed(LogOperation.TRANSFER))
            return Result.Err(TransactionError.SameAccount)
        }
        if (!amount.isPositive) {
            logger.log(LogEvent.OperationFailed(LogOperation.TRANSFER))
            return Result.Err(TransactionError.AmountNotPositive)
        }
        if (date.isAfter(today())) {
            logger.log(LogEvent.OperationFailed(LogOperation.TRANSFER))
            return Result.Err(TransactionError.FutureDate)
        }

        val source = accountRepository.findById(from)
        val destination = accountRepository.findById(to)
        if (source == null || destination == null) {
            logger.log(LogEvent.OperationFailed(LogOperation.TRANSFER))
            return Result.Err(TransactionError.NotFound)
        }
        if (source.isArchived || destination.isArchived) {
            logger.log(LogEvent.OperationFailed(LogOperation.TRANSFER))
            return Result.Err(TransactionError.AccountArchived)
        }

        return transactionRepository.transfer(from, to, amount, date, note)
            .onOk { logger.log(LogEvent.OperationSucceeded(LogOperation.TRANSFER)) }
            .onErr { logger.log(LogEvent.OperationFailed(LogOperation.TRANSFER)) }
    }
}
