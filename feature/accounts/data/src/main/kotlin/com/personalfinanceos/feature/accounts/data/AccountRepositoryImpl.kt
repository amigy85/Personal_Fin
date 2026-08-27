package com.personalfinanceos.feature.accounts.data

import android.database.sqlite.SQLiteConstraintException
import com.personalfinanceos.core.common.Result
import com.personalfinanceos.core.database.AccountDao
import com.personalfinanceos.core.database.AccountEntity
import com.personalfinanceos.core.money.Money
import com.personalfinanceos.feature.accounts.domain.Account
import com.personalfinanceos.feature.accounts.domain.AccountDraft
import com.personalfinanceos.feature.accounts.domain.AccountError
import com.personalfinanceos.feature.accounts.domain.AccountId
import com.personalfinanceos.feature.accounts.domain.AccountRepository
import com.personalfinanceos.feature.accounts.domain.AccountType
import com.personalfinanceos.feature.accounts.domain.AccountWithBalance
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant

class AccountRepositoryImpl(
    private val dao: AccountDao,
    private val clock: () -> Instant = Instant::now,
) : AccountRepository {

    override fun observeActive(): Flow<List<AccountWithBalance>> =
        dao.observeActiveWithBalance().map { rows -> rows.map { it.toDomain() } }

    override fun observeAggregateBalance(): Flow<Money> =
        dao.observeAggregateBalanceMinor().map(Money::ofMinor)

    override fun observeById(id: AccountId): Flow<AccountWithBalance?> =
        dao.observeByIdWithBalance(id.value).map { it?.toDomain() }

    override suspend fun findById(id: AccountId): Account? = dao.findById(id.value)?.toDomain()

    override suspend fun create(draft: AccountDraft): Result<AccountId, AccountError> {
        val now = clock().toEpochMilli()
        val id = AccountId.new()
        val entity = AccountEntity(
            id = id.value,
            name = draft.name,
            nameNormalized = AccountEntity.normalize(draft.name),
            type = draft.type.name,
            currency = draft.currency,
            initialBalanceMinor = draft.initialBalance.minorUnits,
            archivedAt = null,
            createdAt = now,
            updatedAt = now,
        )
        return try {
            dao.insert(entity)
            Result.Ok(id)
        } catch (duplicate: SQLiteConstraintException) {
            Result.Err(AccountError.NameTaken)
        }
    }

    override suspend fun edit(id: AccountId, name: String, type: AccountType): Result<Unit, AccountError> {
        val existing = dao.findById(id.value) ?: return Result.Err(AccountError.NotFound)
        // Archived accounts keep name_normalized = null; editing one must not resurrect it
        // into the active-name uniqueness scope.
        val normalized = if (existing.archivedAt == null) AccountEntity.normalize(name) else null
        return try {
            val rows = dao.updateNameAndType(id.value, name, normalized, type.name, clock().toEpochMilli())
            if (rows == 0) Result.Err(AccountError.NotFound) else Result.Ok(Unit)
        } catch (duplicate: SQLiteConstraintException) {
            Result.Err(AccountError.NameTaken)
        }
    }

    override suspend fun archive(id: AccountId): Result<Unit, AccountError> {
        val now = clock().toEpochMilli()
        val rows = dao.archive(id.value, archivedAt = now, updatedAt = now)
        return if (rows == 0) Result.Err(AccountError.NotFound) else Result.Ok(Unit)
    }

    override suspend fun unarchive(id: AccountId): Result<Unit, AccountError> {
        val existing = dao.findById(id.value) ?: return Result.Err(AccountError.NotFound)
        return try {
            val rows = dao.unarchive(id.value, AccountEntity.normalize(existing.name), clock().toEpochMilli())
            if (rows == 0) Result.Err(AccountError.NotFound) else Result.Ok(Unit)
        } catch (duplicate: SQLiteConstraintException) {
            Result.Err(AccountError.NameTaken)
        }
    }

    override suspend fun delete(id: AccountId): Result<Unit, AccountError> {
        if (dao.transactionCount(id.value) > 0) return Result.Err(AccountError.HasTransactions)
        return try {
            val rows = dao.delete(id.value)
            if (rows == 0) Result.Err(AccountError.NotFound) else Result.Ok(Unit)
        } catch (restricted: SQLiteConstraintException) {
            // Belt-and-braces: ON DELETE RESTRICT catches a transaction inserted between
            // the count check above and this delete.
            Result.Err(AccountError.HasTransactions)
        }
    }
}
