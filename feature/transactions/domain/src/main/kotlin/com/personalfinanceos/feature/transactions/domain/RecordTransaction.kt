package com.personalfinanceos.feature.transactions.domain

import com.personalfinanceos.core.common.LogEvent
import com.personalfinanceos.core.common.LogOperation
import com.personalfinanceos.core.common.Logger
import com.personalfinanceos.core.common.NoOpLogger
import com.personalfinanceos.core.common.Result
import com.personalfinanceos.core.money.Money
import com.personalfinanceos.feature.accounts.domain.AccountRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/** Records a manual income or expense: positive amount, non-future date, active account,
 *  currency matching the account. Always lands [com.personalfinanceos.feature.transactions.domain.TransactionStatus.CONFIRMED]. */
class RecordTransaction(
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
    private val logger: Logger = NoOpLogger,
    private val today: () -> LocalDate = LocalDate::now,
) {
    suspend operator fun invoke(draft: TransactionDraft): Result<TransactionRecordOutcome, TransactionError> {
        if (!draft.amount.isPositive) {
            logger.log(LogEvent.OperationFailed(LogOperation.RECORD_TRANSACTION))
            return Result.Err(TransactionError.AmountNotPositive)
        }
        if (draft.occurredAt.isAfter(today())) {
            logger.log(LogEvent.OperationFailed(LogOperation.RECORD_TRANSACTION))
            return Result.Err(TransactionError.FutureDate)
        }

        val account = accountRepository.findById(draft.accountId)
        if (account == null) {
            logger.log(LogEvent.OperationFailed(LogOperation.RECORD_TRANSACTION))
            return Result.Err(TransactionError.NotFound)
        }
        if (account.isArchived) {
            logger.log(LogEvent.OperationFailed(LogOperation.RECORD_TRANSACTION))
            return Result.Err(TransactionError.AccountArchived)
        }
        if (draft.currency != account.currency) {
            logger.log(LogEvent.OperationFailed(LogOperation.RECORD_TRANSACTION))
            return Result.Err(TransactionError.CurrencyMismatch)
        }

        return when (val recorded = transactionRepository.record(draft)) {
            is Result.Err -> {
                logger.log(LogEvent.OperationFailed(LogOperation.RECORD_TRANSACTION))
                recorded
            }
            is Result.Ok -> {
                val balance = accountRepository.observeById(draft.accountId).first()?.confirmedBalance
                    ?: Money.ZERO
                logger.log(LogEvent.OperationSucceeded(LogOperation.RECORD_TRANSACTION))
                Result.Ok(TransactionRecordOutcome(recorded.value, balance))
            }
        }
    }
}
