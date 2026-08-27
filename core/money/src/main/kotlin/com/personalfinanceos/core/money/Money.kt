package com.personalfinanceos.core.money

import java.math.BigInteger
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Monetary amount in integer minor units (centavos). The constructor is private and the
 * only public entry points take [Long] or a parsed [String] — there is no path from
 * [Double] or [Float] into a [Money], so the project's ban on floating point money is
 * enforced by the compiler rather than by discipline.
 */
@JvmInline
value class Money private constructor(val minorUnits: Long) : Comparable<Money> {

    operator fun plus(other: Money): Money = ofMinor(minorUnits + other.minorUnits)
    operator fun minus(other: Money): Money = ofMinor(minorUnits - other.minorUnits)
    operator fun unaryMinus(): Money = ofMinor(-minorUnits)

    val isNegative: Boolean get() = minorUnits < 0
    val isZero: Boolean get() = minorUnits == 0L
    val isPositive: Boolean get() = minorUnits > 0

    override fun compareTo(other: Money): Int = minorUnits.compareTo(other.minorUnits)

    /** Renders in pt-MZ style: thousands separator '.', decimal comma, "MT" suffix. */
    fun format(): String = formatter.format(minorUnits.toBigDecimal().movePointLeft(2)) + " MT"

    override fun toString(): String = format()

    companion object {
        /** Generous ceiling (10^12 centavos) that keeps aggregation far from Long overflow — B4. */
        const val MAX_MAGNITUDE_MINOR: Long = 1_000_000_000_000L

        val ZERO = Money(0L)

        // Pinned explicitly rather than left to locale defaults: Android's ICU-backed
        // DecimalFormatSymbols for Locale.ROOT can yield a different minus sign glyph
        // (U+2212) than a desktop JVM's (U+002D), which would make the same amount render
        // two different ways depending on where it runs.
        private val formatSymbols = DecimalFormatSymbols(Locale.ROOT).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
            minusSign = '-'
        }

        private val formatter = DecimalFormat("#,##0.00", formatSymbols)

        private val allowedCharacters = Regex("^-?[0-9.,]+$")

        /** Throws if [minorUnits] exceeds [MAX_MAGNITUDE_MINOR] in magnitude. */
        fun ofMinor(minorUnits: Long): Money {
            require(kotlin.math.abs(minorUnits) <= MAX_MAGNITUDE_MINOR) {
                "Amount magnitude exceeds the accepted limit"
            }
            return Money(minorUnits)
        }

        fun ofMinorOrNull(minorUnits: Long): Money? =
            if (kotlin.math.abs(minorUnits) <= MAX_MAGNITUDE_MINOR) Money(minorUnits) else null

        /**
         * Parses pt-MZ formatted user input, e.g. "2.500,55", "2500,55", "-12.000,00".
         * Returns null for anything outside the allowed character set, malformed fraction
         * digits, or a magnitude past [MAX_MAGNITUDE_MINOR] — never throws on bad input.
         */
        fun parse(input: String): Money? {
            val trimmed = input.trim()
            if (trimmed.isEmpty() || !allowedCharacters.matches(trimmed)) return null

            val negative = trimmed.startsWith("-")
            val unsigned = trimmed.removePrefix("-")
            if (unsigned.isEmpty()) return null

            val lastComma = unsigned.lastIndexOf(',')
            val integerPart: String
            val fractionPart: String
            if (lastComma >= 0) {
                integerPart = unsigned.substring(0, lastComma).replace(".", "")
                fractionPart = unsigned.substring(lastComma + 1)
                if (fractionPart.length > 2 || fractionPart.isEmpty()) return null
            } else {
                integerPart = unsigned.replace(".", "")
                fractionPart = ""
            }
            if (integerPart.isEmpty() || !integerPart.all(Char::isDigit)) return null
            if (fractionPart.isNotEmpty() && !fractionPart.all(Char::isDigit)) return null

            val paddedFraction = fractionPart.padEnd(2, '0')
            val magnitude = try {
                BigInteger(integerPart).multiply(BigInteger.valueOf(100)).add(BigInteger(paddedFraction))
            } catch (malformed: NumberFormatException) {
                return null
            }

            val signed = if (negative) magnitude.negate() else magnitude
            if (signed.abs() > BigInteger.valueOf(MAX_MAGNITUDE_MINOR)) return null

            return Money(signed.toLong())
        }
    }
}

fun Iterable<Money>.sum(): Money = fold(Money.ZERO) { acc, next -> acc + next }
