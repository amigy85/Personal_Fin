package com.personalfinanceos.feature.transactions.domain

import com.personalfinanceos.core.common.LogEvent
import com.personalfinanceos.core.common.LogOperation
import com.personalfinanceos.core.common.Logger
import com.personalfinanceos.core.common.NoOpLogger
import com.personalfinanceos.core.common.Result
import com.personalfinanceos.core.common.onErr
import com.personalfinanceos.core.common.onOk

/** Deletes a transaction, restoring the account's balance to what it was before. When
 *  [id] identifies one leg of a transfer, both legs are removed together. */
class DeleteTransaction(
    private val repository: TransactionRepository,
    private val logger: Logger = NoOpLogger,
) {
    suspend operator fun invoke(id: TransactionId): Result<Unit, TransactionError> =
        repository.delete(id)
            .onOk { logger.log(LogEvent.OperationSucceeded(LogOperation.DELETE_TRANSACTION)) }
            .onErr { logger.log(LogEvent.OperationFailed(LogOperation.DELETE_TRANSACTION)) }
}

class ConfirmTransaction(
    private val repository: TransactionRepository,
    private val logger: Logger = NoOpLogger,
) {
    suspend operator fun invoke(id: TransactionId): Result<Unit, TransactionError> =
        repository.confirm(id)
            .onOk { logger.log(LogEvent.OperationSucceeded(LogOperation.RECORD_TRANSACTION)) }
            .onErr { logger.log(LogEvent.OperationFailed(LogOperation.RECORD_TRANSACTION)) }
}
