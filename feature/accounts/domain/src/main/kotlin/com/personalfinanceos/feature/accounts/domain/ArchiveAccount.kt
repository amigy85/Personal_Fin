package com.personalfinanceos.feature.accounts.domain

import com.personalfinanceos.core.common.LogEvent
import com.personalfinanceos.core.common.LogOperation
import com.personalfinanceos.core.common.Logger
import com.personalfinanceos.core.common.NoOpLogger
import com.personalfinanceos.core.common.Result
import com.personalfinanceos.core.common.onErr
import com.personalfinanceos.core.common.onOk

class ArchiveAccount(
    private val repository: AccountRepository,
    private val logger: Logger = NoOpLogger,
) {
    suspend operator fun invoke(id: AccountId): Result<Unit, AccountError> =
        repository.archive(id)
            .onOk { logger.log(LogEvent.OperationSucceeded(LogOperation.ARCHIVE_ACCOUNT)) }
            .onErr { logger.log(LogEvent.OperationFailed(LogOperation.ARCHIVE_ACCOUNT)) }
}

class UnarchiveAccount(
    private val repository: AccountRepository,
    private val logger: Logger = NoOpLogger,
) {
    suspend operator fun invoke(id: AccountId): Result<Unit, AccountError> =
        repository.unarchive(id)
            .onOk { logger.log(LogEvent.OperationSucceeded(LogOperation.UNARCHIVE_ACCOUNT)) }
            .onErr { logger.log(LogEvent.OperationFailed(LogOperation.UNARCHIVE_ACCOUNT)) }
}

class DeleteAccount(
    private val repository: AccountRepository,
    private val logger: Logger = NoOpLogger,
) {
    /** Fails with [AccountError.HasTransactions] if the account has any movement — the
     *  caller offers archiving as the alternative, per "Protecção do histórico na eliminação". */
    suspend operator fun invoke(id: AccountId): Result<Unit, AccountError> =
        repository.delete(id)
            .onOk { logger.log(LogEvent.OperationSucceeded(LogOperation.DELETE_ACCOUNT)) }
            .onErr { logger.log(LogEvent.OperationFailed(LogOperation.DELETE_ACCOUNT)) }
}
