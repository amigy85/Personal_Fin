package com.personalfinanceos.core.money

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Precision tests backing tasks 2.3 / spec `contas` "Precisão monetária exacta" and B4. */
class MoneyTest {

    @Test
    fun `persists 2500,55 MT without loss`() {
        val parsed = Money.parse("2.500,55")
        assertNotNull(parsed)
        assertEquals(250055L, parsed!!.minorUnits)
        assertEquals("2.500,55 MT", parsed.format())
    }

    @Test
    fun `sums 0,10 plus 0,20 plus 0,30 exactly`() {
        val total = listOf(Money.parse("0,10")!!, Money.parse("0,20")!!, Money.parse("0,30")!!).sum()
        assertEquals(60L, total.minorUnits)
        assertEquals("0,60 MT", total.format())
    }

    @Test
    fun `three expenses against zero balance land on exactly minus 0,60 MT`() {
        val expenses = listOf(Money.parse("0,10")!!, Money.parse("0,20")!!, Money.parse("0,30")!!)
        val balance = expenses.fold(Money.ZERO) { acc, expense -> acc - expense }
        assertEquals(-60L, balance.minorUnits)
        assertEquals("-0,60 MT", balance.format())
    }

    @Test
    fun `formats 49950,00 MT with thousands separator and two decimals`() {
        val money = Money.ofMinor(4_995_000L)
        assertEquals("49.950,00 MT", money.format())
    }

    @Test
    fun `maximum magnitude is accepted`() {
        val money = Money.ofMinorOrNull(Money.MAX_MAGNITUDE_MINOR)
        assertNotNull(money)
    }

    @Test
    fun `first amount past the maximum magnitude is rejected`() {
        val rejected = Money.ofMinorOrNull(Money.MAX_MAGNITUDE_MINOR + 1)
        assertNull(rejected)
    }

    @Test
    fun `parse rejects characters outside the allowed set`() {
        assertNull(Money.parse("12e5"))
        assertNull(Money.parse("MT 100"))
        assertNull(Money.parse(""))
    }
}
