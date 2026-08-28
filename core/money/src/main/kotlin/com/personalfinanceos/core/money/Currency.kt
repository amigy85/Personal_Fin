package com.personalfinanceos.core.money

/** The only currency the domain accepts in the MVP. The `currency` columns exist in the
 *  schema so multi-currency support does not require a migration later. */
const val SUPPORTED_CURRENCY: String = "MZN"
