package com.personalfinanceos.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

private const val BALANCE_COLUMNS = """
    a.*,
    COALESCE(SUM(CASE WHEN t.status = 'CONFIRMED' THEN t.signed_amount_minor ELSE 0 END), 0) AS confirmed_sum,
    COALESCE(SUM(CASE WHEN t.status = 'PENDING' THEN t.signed_amount_minor ELSE 0 END), 0) AS pending_sum
"""

@Dao
interface AccountDao {

    @Insert
    suspend fun insert(account: AccountEntity)

    @Query(
        "UPDATE accounts SET name = :name, name_normalized = :nameNormalized, type = :type, updated_at = :updatedAt " +
            "WHERE id = :id",
    )
    suspend fun updateNameAndType(id: String, name: String, nameNormalized: String?, type: String, updatedAt: Long): Int

    @Query("UPDATE accounts SET archived_at = :archivedAt, name_normalized = NULL, updated_at = :updatedAt WHERE id = :id")
    suspend fun archive(id: String, archivedAt: Long, updatedAt: Long): Int

    @Query("UPDATE accounts SET archived_at = NULL, name_normalized = :nameNormalized, updated_at = :updatedAt WHERE id = :id")
    suspend fun unarchive(id: String, nameNormalized: String, updatedAt: Long): Int

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun delete(id: String): Int

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun findById(id: String): AccountEntity?

    @Query("SELECT COUNT(*) FROM transactions WHERE account_id = :id")
    suspend fun transactionCount(id: String): Int

    @Query(
        "SELECT $BALANCE_COLUMNS FROM accounts a LEFT JOIN transactions t ON t.account_id = a.id " +
            "WHERE a.archived_at IS NULL GROUP BY a.id ORDER BY a.created_at ASC",
    )
    fun observeActiveWithBalance(): Flow<List<AccountWithBalanceRow>>

    @Query(
        "SELECT $BALANCE_COLUMNS FROM accounts a LEFT JOIN transactions t ON t.account_id = a.id " +
            "WHERE a.id = :id GROUP BY a.id",
    )
    fun observeByIdWithBalance(id: String): Flow<AccountWithBalanceRow?>

    @Query(
        """
        SELECT COALESCE(SUM(balance), 0) FROM (
            SELECT a.initial_balance_minor +
                COALESCE(SUM(CASE WHEN t.status = 'CONFIRMED' THEN t.signed_amount_minor ELSE 0 END), 0) AS balance
            FROM accounts a
            LEFT JOIN transactions t ON t.account_id = a.id
            WHERE a.archived_at IS NULL
            GROUP BY a.id
        )
        """,
    )
    fun observeAggregateBalanceMinor(): Flow<Long>
}
