package com.personalfinanceos.core.database

import androidx.room.ColumnInfo
import androidx.room.Embedded

data class AccountWithBalanceRow(
    @Embedded val account: AccountEntity,
    @ColumnInfo(name = "confirmed_sum") val confirmedMinor: Long,
    @ColumnInfo(name = "pending_sum") val pendingMinor: Long,
)
