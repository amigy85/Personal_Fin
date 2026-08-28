package com.personalfinanceos.feature.transactions.domain

import java.util.UUID

@JvmInline
value class TransactionId(val value: String) {
    companion object {
        fun new(): TransactionId = TransactionId(UUID.randomUUID().toString())
    }
}

@JvmInline
value class TransferId(val value: String) {
    companion object {
        fun new(): TransferId = TransferId(UUID.randomUUID().toString())
    }
}
