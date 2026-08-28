package com.personalfinanceos.feature.transactions.data

import android.database.sqlite.SQLiteConstraintException
import com.personalfinanceos.core.common.Result
import com.personalfinanceos.core.database.AccountDao
import com.personalfinanceos.core.database.TransactionDao
import com.personalfinanceos.core.database.TransactionEntity
import com.personalfinanceos.core.money.Money
import com.personalfinanceos.feature.accounts.domain.AccountId
import com.personalfinanceos.feature.transactions.domain.TransactionDraft
import com.personalfinanceos.feature.transactions.domain.TransactionError
import com.personalfinanceos.feature.transactions.domain.TransactionId
import com.personalfinanceos.feature.transactions.domain.TransactionRepository
import com.personalfinanceos.feature.transactions.domain.TransactionType
import com.personalfinanceos.feature.transactions.domain.Transaction as DomainTransaction
import com.personalfinanceos.feature.transactions.domain.TransferId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate

class TransactionRepositoryImpl(
    private val transactionDao: TransactionDao,
    private val accountDao: AccountDao,
    private val clock: () -> Instant = Instant::now,
) : TransactionRepository {

    override fun observeByAccount(id: AccountId): Flow<List<DomainTransaction>> =
        transactionDao.observeByAccount(id.value).map { rows -> rows.map { it.toDomain() } }

    override suspend fun findById(id: TransactionId): DomainTransaction? =
        transactionDao.findById(id.value)?.toDomain()

    override suspend fun record(draft: TransactionDraft): Result<TransactionId, TransactionError> {
        val now = clock().toEpochMilli()
        val id = TransactionId.new()
        val entity = TransactionEntity(
            id = id.value,
            accountId = draft.accountId.value,
            type = draft.type.name,
            signedAmountMinor = signedAmountMinorFor(draft.type, draft.amount),
            currency = draft.currency,
            occurredAt = draft.occurredAt.toEpochDay(),
            description = draft.description,
            source = "MANUAL",
            status = "CONFIRMED",
            transferGroupId = null,
            createdAt = now,
            updatedAt = now,
        )
        return try {
            transactionDao.insert(entity)
            Result.Ok(id)
        } catch (violated: SQLiteConstraintException) {
            Result.Err(TransactionError.NotFound)
        }
    }

    override suspend fun transfer(
        from: AccountId,
        to: AccountId,
        amount: Money,
        date: LocalDate,
        note: String?,
    ): Result<TransferId, TransactionError> {
        val fromAccount = accountDao.findById(from.value) ?: return Result.Err(TransactionError.NotFound)
        val toAccount = accountDao.findById(to.value) ?: return Result.Err(TransactionError.NotFound)

        val now = clock().toEpochMilli()
        val groupId = TransferId.new()
        val outgoing = TransactionEntity(
            id = TransactionId.new().value,
            accountId = from.value,
            type = "TRANSFER",
            signedAmountMinor = -amount.minorUnits,
            currency = fromAccount.currency,
            occurredAt = date.toEpochDay(),
            description = note,
            source = "MANUAL",
            status = "CONFIRMED",
            transferGroupId = groupId.value,
            createdAt = now,
            updatedAt = now,
        )
        val incoming = TransactionEntity(
            id = TransactionId.new().value,
            accountId = to.value,
            type = "TRANSFER",
            signedAmountMinor = amount.minorUnits,
            currency = toAccount.currency,
            occurredAt = date.toEpochDay(),
            description = note,
            source = "MANUAL",
            status = "CONFIRMED",
            transferGroupId = groupId.value,
            createdAt = now,
            updatedAt = now,
        )

        return try {
            transactionDao.insertTransferPair(outgoing, incoming)
            Result.Ok(groupId)
        } catch (violated: SQLiteConstraintException) {
            Result.Err(TransactionError.NotFound)
        }
    }

    override suspend fun edit(id: TransactionId, draft: TransactionDraft): Result<Unit, TransactionError> {
        val rows = transactionDao.update(
            id = id.value,
            accountId = draft.accountId.value,
            type = draft.type.name,
            signedAmountMinor = signedAmountMinorFor(draft.type, draft.amount),
            currency = draft.currency,
            occurredAt = draft.occurredAt.toEpochDay(),
            description = draft.description,
            updatedAt = clock().toEpochMilli(),
        )
        return if (rows == 0) Result.Err(TransactionError.NotFound) else Result.Ok(Unit)
    }

    override suspend fun delete(id: TransactionId): Result<Unit, TransactionError> {
        val existing = transactionDao.findById(id.value) ?: return Result.Err(TransactionError.NotFound)
        val groupId = existing.transferGroupId
        val rows = if (groupId != null) transactionDao.deleteByTransferGroup(groupId) else transactionDao.deleteById(id.value)
        return if (rows == 0) Result.Err(TransactionError.NotFound) else Result.Ok(Unit)
    }

    override suspend fun confirm(id: TransactionId): Result<Unit, TransactionError> {
        val rows = transactionDao.confirm(id.value, clock().toEpochMilli())
        return if (rows == 0) Result.Err(TransactionError.NotFound) else Result.Ok(Unit)
    }
}
