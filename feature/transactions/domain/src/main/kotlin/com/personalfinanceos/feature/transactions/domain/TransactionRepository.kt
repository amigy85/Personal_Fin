package com.personalfinanceos.feature.transactions.domain

import com.personalfinanceos.core.common.Result
import com.personalfinanceos.core.money.Money
import com.personalfinanceos.feature.accounts.domain.AccountId
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface TransactionRepository {
    fun observeByAccount(id: AccountId): Flow<List<Transaction>>

    suspend fun findById(id: TransactionId): Transaction?

    suspend fun record(draft: TransactionDraft): Result<TransactionId, TransactionError>

    /** Writes both legs inside a single database transaction — either the pair lands or
     *  neither does. See B3. */
    suspend fun transfer(
        from: AccountId,
        to: AccountId,
        amount: Money,
        date: LocalDate,
        note: String?,
    ): Result<TransferId, TransactionError>

    suspend fun edit(id: TransactionId, draft: TransactionDraft): Result<Unit, TransactionError>

    /** Deletes the whole transfer group when [id] identifies one leg of a transfer. */
    suspend fun delete(id: TransactionId): Result<Unit, TransactionError>

    suspend fun confirm(id: TransactionId): Result<Unit, TransactionError>
}
