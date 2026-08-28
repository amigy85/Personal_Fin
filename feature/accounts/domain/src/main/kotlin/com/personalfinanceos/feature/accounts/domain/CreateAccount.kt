package com.personalfinanceos.feature.accounts.domain

import com.personalfinanceos.core.common.LogEvent
import com.personalfinanceos.core.common.LogOperation
import com.personalfinanceos.core.common.Logger
import com.personalfinanceos.core.common.NoOpLogger
import com.personalfinanceos.core.common.Result
import com.personalfinanceos.core.common.onErr
import com.personalfinanceos.core.common.onOk
import com.personalfinanceos.core.money.SUPPORTED_CURRENCY

class CreateAccount(
    private val repository: AccountRepository,
    private val logger: Logger = NoOpLogger,
) {
    suspend operator fun invoke(draft: AccountDraft): Result<AccountId, AccountError> {
        val trimmedName = draft.name.trim()

        val validationError = when {
            trimmedName.isBlank() -> AccountError.NameBlank
            draft.currency != SUPPORTED_CURRENCY -> AccountError.UnsupportedCurrency
            draft.initialBalance.isNegative && draft.type != AccountType.CARD ->
                AccountError.NegativeBalanceNotAllowed
            else -> null
        }
        if (validationError != null) {
            logger.log(LogEvent.OperationFailed(LogOperation.CREATE_ACCOUNT))
            return Result.Err(validationError)
        }

        return repository.create(draft.copy(name = trimmedName))
            .onOk { logger.log(LogEvent.OperationSucceeded(LogOperation.CREATE_ACCOUNT)) }
            .onErr { logger.log(LogEvent.OperationFailed(LogOperation.CREATE_ACCOUNT)) }
    }
}
