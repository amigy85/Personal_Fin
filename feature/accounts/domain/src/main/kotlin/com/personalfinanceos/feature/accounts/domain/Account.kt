package com.personalfinanceos.feature.accounts.domain

import com.personalfinanceos.core.money.Money
import java.time.Instant

data class Account(
    val id: AccountId,
    val name: String,
    val type: AccountType,
    val currency: String,
    val initialBalance: Money,
    val archivedAt: Instant?,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    val isArchived: Boolean get() = archivedAt != null
}

/** A confirmed balance and, separately, the sum still pending confirmation — never blended
 *  into one number, per "Movimentos pendentes não afectam o saldo". */
data class AccountWithBalance(
    val account: Account,
    val confirmedBalance: Money,
    val pendingAmount: Money,
)

data class AccountDraft(
    val name: String,
    val type: AccountType,
    val initialBalance: Money,
    val currency: String = com.personalfinanceos.core.money.SUPPORTED_CURRENCY,
)

sealed interface AccountError {
    data object NameBlank : AccountError
    data object NameTaken : AccountError
    data object NegativeBalanceNotAllowed : AccountError
    data object UnsupportedCurrency : AccountError
    data object HasTransactions : AccountError
    data object Archived : AccountError
    data object NotFound : AccountError
}
