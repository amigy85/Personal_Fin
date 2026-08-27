package com.personalfinanceos.core.database

import java.util.UUID

fun testAccount(
    name: String = "Conta de teste",
    normalized: String? = AccountEntity.normalize(name),
    type: String = "M_PESA",
    initialBalanceMinor: Long = 0,
    archivedAt: Long? = null,
): AccountEntity = AccountEntity(
    id = UUID.randomUUID().toString(),
    name = name,
    nameNormalized = normalized,
    type = type,
    currency = "MZN",
    initialBalanceMinor = initialBalanceMinor,
    archivedAt = archivedAt,
    createdAt = 0L,
    updatedAt = 0L,
)

fun testTransaction(
    accountId: String,
    type: String = "EXPENSE",
    signedAmountMinor: Long = -1000,
    status: String = "CONFIRMED",
    occurredAt: Long = 0L,
    transferGroupId: String? = null,
): TransactionEntity = TransactionEntity(
    id = UUID.randomUUID().toString(),
    accountId = accountId,
    type = type,
    signedAmountMinor = signedAmountMinor,
    currency = "MZN",
    occurredAt = occurredAt,
    description = null,
    source = "MANUAL",
    status = status,
    transferGroupId = transferGroupId,
    createdAt = 0L,
    updatedAt = 0L,
)
