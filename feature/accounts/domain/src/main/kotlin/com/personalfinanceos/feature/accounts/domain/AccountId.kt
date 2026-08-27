package com.personalfinanceos.feature.accounts.domain

import java.util.UUID

@JvmInline
value class AccountId(val value: String) {
    companion object {
        fun new(): AccountId = AccountId(UUID.randomUUID().toString())
    }
}
