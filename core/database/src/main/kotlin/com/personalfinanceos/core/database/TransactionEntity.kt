package com.personalfinanceos.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["account_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["account_id", "status"]),
        Index(value = ["occurred_at"]),
        Index(value = ["transfer_group_id"]),
    ],
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "account_id") val accountId: String,
    val type: String,
    @ColumnInfo(name = "signed_amount_minor") val signedAmountMinor: Long,
    val currency: String,
    /** Epoch day ([java.time.LocalDate.toEpochDay]) — never a future value. */
    @ColumnInfo(name = "occurred_at") val occurredAt: Long,
    val description: String?,
    val source: String,
    val status: String,
    @ColumnInfo(name = "transfer_group_id") val transferGroupId: String?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)
