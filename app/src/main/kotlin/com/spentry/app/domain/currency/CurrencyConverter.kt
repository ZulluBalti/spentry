package com.spentry.app.domain.currency

import com.spentry.app.core.money.Money
import com.spentry.app.data.db.dao.FxRateDao
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToLong

@Singleton
class CurrencyConverter @Inject constructor(
    private val fxRateDao: FxRateDao,
) {
    suspend fun convert(money: Money, toCurrency: String): Money {
        if (money.currencyCode == toCurrency) return money
        val rate = fxRateDao.getRate(money.currencyCode, toCurrency)?.rate
            ?: fxRateDao.getRate(toCurrency, money.currencyCode)?.rate?.let { 1.0 / it }
            ?: return money // No rate known — return original, caller decides.
        val converted = (money.amountMinor * rate).roundToLong()
        return Money(converted, toCurrency)
    }

    suspend fun rate(from: String, to: String): Double? {
        if (from == to) return 1.0
        return fxRateDao.getRate(from, to)?.rate
            ?: fxRateDao.getRate(to, from)?.rate?.let { 1.0 / it }
    }
}
