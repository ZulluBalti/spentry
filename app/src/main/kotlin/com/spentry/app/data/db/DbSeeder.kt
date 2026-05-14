package com.spentry.app.data.db

import com.spentry.app.data.db.dao.CategoryDao
import com.spentry.app.data.db.dao.CurrencyDao
import com.spentry.app.data.db.dao.FxRateDao
import com.spentry.app.data.db.entity.CategoryEntity
import com.spentry.app.data.db.entity.CurrencyEntity
import com.spentry.app.data.db.entity.FxRateEntity
import com.spentry.app.domain.model.CategoryKind
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DbSeeder @Inject constructor(
    private val categoryDao: CategoryDao,
    private val currencyDao: CurrencyDao,
    private val fxRateDao: FxRateDao,
) {

    suspend fun seedIfEmpty() {
        if (categoryDao.count() == 0) categoryDao.upsertAll(DefaultCategories)
        if (currencyDao.count() == 0) currencyDao.upsertAll(DefaultCurrencies)
        if (fxRateDao.count() == 0) fxRateDao.upsertAll(DefaultFxRates)
    }

    companion object {

        // Material-style icon name strings; UI maps to Compose ImageVectors.
        // colorArgb stored as Int (ARGB).
        private val DefaultCategories = listOf(
            // Expenses
            cat("Food & Drink", "Restaurant", 0xFFFF6BB5, CategoryKind.EXPENSE, 0),
            cat("Groceries", "ShoppingCart", 0xFF3DDC97, CategoryKind.EXPENSE, 1),
            cat("Transport", "DirectionsCar", 0xFF4FC3F7, CategoryKind.EXPENSE, 2),
            cat("Housing", "Home", 0xFF7C5CFF, CategoryKind.EXPENSE, 3),
            cat("Utilities", "Bolt", 0xFFFFC857, CategoryKind.EXPENSE, 4),
            cat("Entertainment", "Movie", 0xFFFF5C8A, CategoryKind.EXPENSE, 5),
            cat("Shopping", "ShoppingBag", 0xFFFF8A65, CategoryKind.EXPENSE, 6),
            cat("Health", "FavoriteHeart", 0xFFE53E5E, CategoryKind.EXPENSE, 7),
            cat("Education", "School", 0xFF5A3FE0, CategoryKind.EXPENSE, 8),
            cat("Travel", "Flight", 0xFF26B07A, CategoryKind.EXPENSE, 9),
            cat("Subscriptions", "Subscriptions", 0xFFE34F95, CategoryKind.EXPENSE, 10),
            cat("Gifts", "CardGiftcard", 0xFFE0A93B, CategoryKind.EXPENSE, 11),
            cat("Personal Care", "Spa", 0xFFFF6BB5, CategoryKind.EXPENSE, 12),
            cat("Other", "MoreHoriz", 0xFFB7AECC, CategoryKind.EXPENSE, 99),

            // Income
            cat("Salary", "Work", 0xFF1FB85A, CategoryKind.INCOME, 0),
            cat("Bonus", "Star", 0xFFFFC857, CategoryKind.INCOME, 1),
            cat("Freelance", "Laptop", 0xFF7C5CFF, CategoryKind.INCOME, 2),
            cat("Investment", "TrendingUp", 0xFF3DDC97, CategoryKind.INCOME, 3),
            cat("Refund", "Replay", 0xFF4FC3F7, CategoryKind.INCOME, 4),
            cat("Gift", "Redeem", 0xFFFF6BB5, CategoryKind.INCOME, 5),
            cat("Other Income", "MoreHoriz", 0xFFB7AECC, CategoryKind.INCOME, 99),
        )

        private fun cat(name: String, icon: String, color: Long, kind: CategoryKind, order: Int) =
            CategoryEntity(name = name, icon = icon, colorArgb = color.toInt(), kind = kind, sortOrder = order)

        private val DefaultCurrencies = listOf(
            CurrencyEntity("USD", "US Dollar", "$", 2),
            CurrencyEntity("EUR", "Euro", "€", 2),
            CurrencyEntity("GBP", "British Pound", "£", 2),
            CurrencyEntity("INR", "Indian Rupee", "₹", 2),
            CurrencyEntity("JPY", "Japanese Yen", "¥", 0),
            CurrencyEntity("CNY", "Chinese Yuan", "¥", 2),
            CurrencyEntity("CAD", "Canadian Dollar", "$", 2),
            CurrencyEntity("AUD", "Australian Dollar", "$", 2),
            CurrencyEntity("CHF", "Swiss Franc", "Fr", 2),
            CurrencyEntity("SGD", "Singapore Dollar", "$", 2),
            CurrencyEntity("HKD", "Hong Kong Dollar", "$", 2),
            CurrencyEntity("AED", "UAE Dirham", "د.إ", 2),
            CurrencyEntity("SAR", "Saudi Riyal", "﷼", 2),
            CurrencyEntity("BRL", "Brazilian Real", "R$", 2),
            CurrencyEntity("MXN", "Mexican Peso", "$", 2),
            CurrencyEntity("ZAR", "South African Rand", "R", 2),
            CurrencyEntity("KRW", "South Korean Won", "₩", 0),
            CurrencyEntity("TRY", "Turkish Lira", "₺", 2),
            CurrencyEntity("RUB", "Russian Ruble", "₽", 2),
            CurrencyEntity("PKR", "Pakistani Rupee", "₨", 2),
            CurrencyEntity("BDT", "Bangladeshi Taka", "৳", 2),
            CurrencyEntity("THB", "Thai Baht", "฿", 2),
            CurrencyEntity("IDR", "Indonesian Rupiah", "Rp", 2),
            CurrencyEntity("MYR", "Malaysian Ringgit", "RM", 2),
            CurrencyEntity("NZD", "New Zealand Dollar", "$", 2),
        )

        // Approximate rates to 1 USD. Bundled offline fallback — user can edit any time.
        // These are intentionally indicative, NOT live. We update through UI / future fetcher.
        private val DefaultFxRates: List<FxRateEntity> = run {
            val toUsd = mapOf(
                "USD" to 1.0,
                "EUR" to 1.08,
                "GBP" to 1.27,
                "INR" to 0.012,
                "JPY" to 0.0064,
                "CNY" to 0.14,
                "CAD" to 0.73,
                "AUD" to 0.66,
                "CHF" to 1.13,
                "SGD" to 0.74,
                "HKD" to 0.13,
                "AED" to 0.27,
                "SAR" to 0.27,
                "BRL" to 0.20,
                "MXN" to 0.058,
                "ZAR" to 0.055,
                "KRW" to 0.00075,
                "TRY" to 0.029,
                "RUB" to 0.011,
                "PKR" to 0.0036,
                "BDT" to 0.0091,
                "THB" to 0.028,
                "IDR" to 0.000063,
                "MYR" to 0.21,
                "NZD" to 0.61,
            )
            val codes = toUsd.keys.toList()
            buildList {
                for (a in codes) for (b in codes) {
                    if (a == b) continue
                    val rate = toUsd.getValue(a) / toUsd.getValue(b)
                    add(FxRateEntity(baseCode = a, quoteCode = b, rate = rate))
                }
            }
        }
    }
}
