package com.spentry.app.core.money

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * Money is stored as integer minor units (e.g. cents) plus a currency code,
 * to avoid floating-point rounding bugs in financial math.
 */
data class Money(
    val amountMinor: Long,
    val currencyCode: String,
) {
    operator fun plus(other: Money): Money {
        require(currencyCode == other.currencyCode) { "Cannot add ${other.currencyCode} to $currencyCode" }
        return copy(amountMinor = amountMinor + other.amountMinor)
    }

    operator fun minus(other: Money): Money {
        require(currencyCode == other.currencyCode) { "Cannot subtract ${other.currencyCode} from $currencyCode" }
        return copy(amountMinor = amountMinor - other.amountMinor)
    }

    operator fun unaryMinus(): Money = copy(amountMinor = -amountMinor)

    fun abs(): Money = copy(amountMinor = abs(amountMinor))

    val isPositive: Boolean get() = amountMinor > 0
    val isNegative: Boolean get() = amountMinor < 0
    val isZero: Boolean get() = amountMinor == 0L

    companion object {
        fun zero(currencyCode: String) = Money(0L, currencyCode)

        fun fromMajor(amount: Double, currencyCode: String, decimals: Int = 2): Money {
            val factor = 10.0.pow(decimals)
            return Money((amount * factor).roundToLong(), currencyCode)
        }

        fun fromMajorString(amount: String, currencyCode: String, decimals: Int = 2): Money? {
            val parsed = amount.replace(",", ".").trim().toDoubleOrNull() ?: return null
            return fromMajor(parsed, currencyCode, decimals)
        }
    }
}

fun Money.toMajorDouble(decimals: Int = 2): Double = amountMinor / 10.0.pow(decimals)
