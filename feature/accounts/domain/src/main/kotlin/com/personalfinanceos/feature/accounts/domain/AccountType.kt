package com.personalfinanceos.feature.accounts.domain

enum class AccountType {
    BANK, M_PESA, CASH, CARD, OTHER;

    companion object {
        /**
         * Reads a stored type value, falling back to [OTHER] for anything unrecognised —
         * covers a future value never removes an account from the list. Contas spec,
         * "Tipo desconhecido lido da base de dados".
         */
        fun fromStorage(value: String): AccountType = entries.find { it.name == value } ?: OTHER
    }
}
