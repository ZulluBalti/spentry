package com.spentry.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.spentry.app.data.db.dao.AccountDao
import com.spentry.app.data.db.dao.BudgetDao
import com.spentry.app.data.db.dao.CategoryDao
import com.spentry.app.data.db.dao.CurrencyDao
import com.spentry.app.data.db.dao.DebtDao
import com.spentry.app.data.db.dao.FxRateDao
import com.spentry.app.data.db.dao.GoalDao
import com.spentry.app.data.db.dao.RecurringDao
import com.spentry.app.data.db.dao.TagDao
import com.spentry.app.data.db.dao.TransactionDao
import com.spentry.app.data.db.entity.AccountEntity
import com.spentry.app.data.db.entity.BudgetEntity
import com.spentry.app.data.db.entity.CategoryEntity
import com.spentry.app.data.db.entity.CurrencyEntity
import com.spentry.app.data.db.entity.DebtEntity
import com.spentry.app.data.db.entity.FxRateEntity
import com.spentry.app.data.db.entity.GoalEntity
import com.spentry.app.data.db.entity.RecurringRuleEntity
import com.spentry.app.data.db.entity.TagEntity
import com.spentry.app.data.db.entity.TransactionEntity
import com.spentry.app.data.db.entity.TransactionTagCrossRef

@Database(
    entities = [
        AccountEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        TagEntity::class,
        TransactionTagCrossRef::class,
        BudgetEntity::class,
        RecurringRuleEntity::class,
        GoalEntity::class,
        DebtEntity::class,
        CurrencyEntity::class,
        FxRateEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun tagDao(): TagDao
    abstract fun budgetDao(): BudgetDao
    abstract fun recurringDao(): RecurringDao
    abstract fun goalDao(): GoalDao
    abstract fun debtDao(): DebtDao
    abstract fun currencyDao(): CurrencyDao
    abstract fun fxRateDao(): FxRateDao

    companion object {
        const val NAME = "spentry.db"
    }
}
