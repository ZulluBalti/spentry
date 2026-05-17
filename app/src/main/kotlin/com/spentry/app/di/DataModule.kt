package com.spentry.app.di

import android.content.Context
import androidx.room.Room
import com.spentry.app.data.db.AppDatabase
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
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideAccountDao(db: AppDatabase): AccountDao = db.accountDao()
    @Provides fun provideCategoryDao(db: AppDatabase): CategoryDao = db.categoryDao()
    @Provides fun provideTransactionDao(db: AppDatabase): TransactionDao = db.transactionDao()
    @Provides fun provideTagDao(db: AppDatabase): TagDao = db.tagDao()
    @Provides fun provideBudgetDao(db: AppDatabase): BudgetDao = db.budgetDao()
    @Provides fun provideRecurringDao(db: AppDatabase): RecurringDao = db.recurringDao()
    @Provides fun provideGoalDao(db: AppDatabase): GoalDao = db.goalDao()
    @Provides fun provideDebtDao(db: AppDatabase): DebtDao = db.debtDao()
    @Provides fun provideCurrencyDao(db: AppDatabase): CurrencyDao = db.currencyDao()
    @Provides fun provideFxRateDao(db: AppDatabase): FxRateDao = db.fxRateDao()
}
