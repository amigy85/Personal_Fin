package com.personalfinanceos.feature.accounts.domain

import com.personalfinanceos.core.common.Result
import com.personalfinanceos.core.money.Money
import kotlinx.coroutines.flow.Flow

interface AccountRepository {
    fun observeActive(): Flow<List<AccountWithBalance>>
    fun observeAggregateBalance(): Flow<Money>
    fun observeById(id: AccountId): Flow<AccountWithBalance?>
    suspend fun findById(id: AccountId): Account?

    suspend fun create(draft: AccountDraft): Result<AccountId, AccountError>
    suspend fun edit(id: AccountId, name: String, type: AccountType): Result<Unit, AccountError>
    suspend fun archive(id: AccountId): Result<Unit, AccountError>
    suspend fun unarchive(id: AccountId): Result<Unit, AccountError>
    suspend fun delete(id: AccountId): Result<Unit, AccountError>
}
