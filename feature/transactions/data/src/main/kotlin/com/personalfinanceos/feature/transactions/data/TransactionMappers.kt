package com.personalfinanceos.feature.transactions.data

import com.personalfinanceos.core.database.TransactionEntity
import com.personalfinanceos.core.money.Money
import com.personalfinanceos.feature.accounts.domain.AccountId
import com.personalfinanceos.feature.transactions.domain.Transaction
import com.personalfinanceos.feature.transactions.domain.TransactionId
import com.personalfinanceos.feature.transactions.domain.TransactionSource
import com.personalfinanceos.feature.transactions.domain.TransactionStatus
import com.personalfinanceos.feature.transactions.domain.TransactionType
import com.personalfinanceos.feature.transactions.domain.TransferId
import java.time.Instant
import java.time.LocalDate

internal fun TransactionEntity.toDomain(): Transaction = Transaction(
    id = TransactionId(id),
    accountId = AccountId(accountId),
    type = TransactionType.valueOf(type),
    signedAmount = Money.ofMinor(signedAmountMinor),
    currency = currency,
    occurredAt = LocalDate.ofEpochDay(occurredAt),
    description = description,
    source = TransactionSource.valueOf(source),
    status = TransactionStatus.valueOf(status),
    transferGroupId = transferGroupId?.let(::TransferId),
    createdAt = Instant.ofEpochMilli(createdAt),
    updatedAt = Instant.ofEpochMilli(updatedAt),
)

/** Negative is an outflow — the sign carries the money's direction; [TransactionType] is
 *  kept alongside only to describe intent for filtering and display. */
internal fun signedAmountMinorFor(type: TransactionType, amount: Money): Long =
    if (type == TransactionType.EXPENSE) -amount.minorUnits else amount.minorUnits
