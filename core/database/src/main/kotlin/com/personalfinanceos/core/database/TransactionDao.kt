package com.personalfinanceos.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Insert
    suspend fun insert(transaction: TransactionEntity)

    /**
     * Both legs of a transfer, written inside one database transaction — either the pair
     * lands or neither does. Verifies B3 when a test forces the second insert to fail.
     */
    @Transaction
    suspend fun insertTransferPair(from: TransactionEntity, to: TransactionEntity) {
        insert(from)
        insert(to)
    }

    @Query("SELECT * FROM transactions WHERE account_id = :accountId ORDER BY occurred_at DESC, created_at DESC")
    fun observeByAccount(accountId: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun findById(id: String): TransactionEntity?

    @Query(
        "UPDATE transactions SET account_id = :accountId, type = :type, signed_amount_minor = :signedAmountMinor, " +
            "currency = :currency, occurred_at = :occurredAt, description = :description, updated_at = :updatedAt " +
            "WHERE id = :id",
    )
    suspend fun update(
        id: String,
        accountId: String,
        type: String,
        signedAmountMinor: Long,
        currency: String,
        occurredAt: Long,
        description: String?,
        updatedAt: Long,
    ): Int

    @Query("UPDATE transactions SET status = 'CONFIRMED', updated_at = :updatedAt WHERE id = :id")
    suspend fun confirm(id: String, updatedAt: Long): Int

    @Query("SELECT transfer_group_id FROM transactions WHERE id = :id")
    suspend fun transferGroupIdOf(id: String): String?

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun countAll(): Int

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: String): Int

    @Query("DELETE FROM transactions WHERE transfer_group_id = :groupId")
    suspend fun deleteByTransferGroup(groupId: String): Int

    /** Scoped to `type = 'EXPENSE'` — TRANSFER rows are excluded by construction, not by a
     *  filter someone could forget. Backs task 5.6. */
    @Query(
        "SELECT COALESCE(SUM(signed_amount_minor), 0) FROM transactions " +
            "WHERE type = 'EXPENSE' AND status = 'CONFIRMED' AND occurred_at BETWEEN :from AND :to",
    )
    fun observeTotalExpenseMinor(from: Long, to: Long): Flow<Long>

    @Query(
        "SELECT COALESCE(SUM(signed_amount_minor), 0) FROM transactions " +
            "WHERE type = 'INCOME' AND status = 'CONFIRMED' AND occurred_at BETWEEN :from AND :to",
    )
    fun observeTotalIncomeMinor(from: Long, to: Long): Flow<Long>
}
