package com.personalfinanceos.feature.accounts.domain

import com.personalfinanceos.core.common.LogEvent
import com.personalfinanceos.core.common.LogOperation
import com.personalfinanceos.core.common.Logger
import com.personalfinanceos.core.common.NoOpLogger
import com.personalfinanceos.core.common.Result
import com.personalfinanceos.core.common.onErr
import com.personalfinanceos.core.common.onOk

/** Renames and retypes an account. Balance is never a parameter here — it is corrected
 *  through a transaction, never through edit. */
class EditAccount(
    private val repository: AccountRepository,
    private val logger: Logger = NoOpLogger,
) {
    suspend operator fun invoke(id: AccountId, name: String, type: AccountType): Result<Unit, AccountError> {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) {
            logger.log(LogEvent.OperationFailed(LogOperation.EDIT_ACCOUNT))
            return Result.Err(AccountError.NameBlank)
        }

        return repository.edit(id, trimmedName, type)
            .onOk { logger.log(LogEvent.OperationSucceeded(LogOperation.EDIT_ACCOUNT)) }
            .onErr { logger.log(LogEvent.OperationFailed(LogOperation.EDIT_ACCOUNT)) }
    }
}
