package com.personalfinanceos.feature.accounts.data

import com.personalfinanceos.core.database.AccountEntity
import com.personalfinanceos.core.database.AccountWithBalanceRow
import com.personalfinanceos.core.money.Money
import com.personalfinanceos.feature.accounts.domain.Account
import com.personalfinanceos.feature.accounts.domain.AccountId
import com.personalfinanceos.feature.accounts.domain.AccountType
import com.personalfinanceos.feature.accounts.domain.AccountWithBalance
import java.time.Instant

internal fun AccountEntity.toDomain(): Account = Account(
    id = AccountId(id),
    name = name,
    type = AccountType.fromStorage(type),
    currency = currency,
    initialBalance = Money.ofMinor(initialBalanceMinor),
    archivedAt = archivedAt?.let(Instant::ofEpochMilli),
    createdAt = Instant.ofEpochMilli(createdAt),
    updatedAt = Instant.ofEpochMilli(updatedAt),
)

internal fun AccountWithBalanceRow.toDomain(): AccountWithBalance = AccountWithBalance(
    account = account.toDomain(),
    confirmedBalance = Money.ofMinor(account.initialBalanceMinor + confirmedMinor),
    pendingAmount = Money.ofMinor(pendingMinor),
)
