package com.personalfinanceos.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * [nameNormalized] is trimmed+lowercased while the account is active and set to `null` on
 * archive. SQLite treats every `NULL` as distinct for a UNIQUE index, so the unique index
 * below enforces "unique name among active accounts" — B2 — without a partial-index
 * expression, staying fully representable in the exported schema.
 */
@Entity(
    tableName = "accounts",
    indices = [Index(value = ["name_normalized"], unique = true)],
)
data class AccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "name_normalized") val nameNormalized: String?,
    val type: String,
    val currency: String,
    @ColumnInfo(name = "initial_balance_minor") val initialBalanceMinor: Long,
    @ColumnInfo(name = "archived_at") val archivedAt: Long?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
) {
    companion object {
        fun normalize(name: String): String = name.trim().lowercase()
    }
}
