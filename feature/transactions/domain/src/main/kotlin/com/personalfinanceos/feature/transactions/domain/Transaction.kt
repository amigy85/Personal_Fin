package com.personalfinanceos.feature.transactions.domain

import com.personalfinanceos.core.money.Money
import com.personalfinanceos.feature.accounts.domain.AccountId
import java.time.Instant
import java.time.LocalDate

enum class TransactionType { INCOME, EXPENSE, TRANSFER }

enum class TransactionStatus { PENDING, CONFIRMED, IGNORED }

enum class TransactionSource { MANUAL }

data class Transaction(
    val id: TransactionId,
    val accountId: AccountId,
    val type: TransactionType,
    /** Negative is an outflow. The balance sums this column blindly; [type] never enters
     *  the arithmetic, only the income/expense totals filter by it. */
    val signedAmount: Money,
    val currency: String,
    val occurredAt: LocalDate,
    val description: String?,
    val source: TransactionSource,
    val status: TransactionStatus,
    val transferGroupId: TransferId?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

/** User-facing intent for a manually recorded income or expense — never [TransactionType.TRANSFER],
 *  which is created only through [Transfer]. */
data class TransactionDraft(
    val accountId: AccountId,
    val type: TransactionType,
    val amount: Money,
    val currency: String,
    val occurredAt: LocalDate,
    val description: String?,
)

data class TransactionRecordOutcome(
    val transactionId: TransactionId,
    val resultingBalance: Money,
)

sealed interface TransactionError {
    data object AmountNotPositive : TransactionError
    data object FutureDate : TransactionError
    data object AccountArchived : TransactionError
    data object SameAccount : TransactionError
    data object CurrencyMismatch : TransactionError
    data object NotFound : TransactionError
}
