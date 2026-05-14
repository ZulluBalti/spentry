package com.spentry.app.core.money

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

object MoneyFormatter {

    fun format(money: Money, locale: Locale = Locale.getDefault(), withSymbol: Boolean = true): String {
        val currency = runCatching { Currency.getInstance(money.currencyCode) }.getOrNull()
        val decimals = currency?.defaultFractionDigits?.coerceAtLeast(0) ?: 2
        val amount = money.toMajorDouble(decimals)
        return if (withSymbol && currency != null) {
            val nf = NumberFormat.getCurrencyInstance(locale).apply {
                this.currency = currency
                maximumFractionDigits = decimals
                minimumFractionDigits = decimals
            }
            nf.format(amount)
        } else {
            val nf = NumberFormat.getNumberInstance(locale).apply {
                maximumFractionDigits = decimals
                minimumFractionDigits = decimals
            }
            nf.format(amount)
        }
    }

    fun symbol(currencyCode: String, locale: Locale = Locale.getDefault()): String =
        runCatching { Currency.getInstance(currencyCode).getSymbol(locale) }.getOrDefault(currencyCode)
}
