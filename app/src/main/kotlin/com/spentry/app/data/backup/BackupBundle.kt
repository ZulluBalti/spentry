package com.spentry.app.data.backup

import kotlinx.serialization.Serializable

@Serializable
data class BackupBundle(
    val version: Int = 1,
    val exportedAt: String,
    val settings: SettingsDto,
    val accounts: List<AccountDto>,
    val categories: List<CategoryDto>,
    val transactions: List<TransactionDto>,
    val tags: List<TagDto>,
    val transactionTags: List<TransactionTagDto>,
    val budgets: List<BudgetDto>,
    val goals: List<GoalDto>,
    val debts: List<DebtDto>,
    val recurringRules: List<RecurringRuleDto>,
    val currencies: List<CurrencyDto>,
    val fxRates: List<FxRateDto>,
)

@Serializable
data class SettingsDto(
    val baseCurrency: String,
    val themeMode: String,
    val firstDayOfWeek: Int,
    val onboardingComplete: Boolean,
)

@Serializable
data class AccountDto(
    val id: Long,
    val name: String,
    val icon: String,
    val colorArgb: Int,
    val currencyCode: String,
    val initialBalanceMinor: Long,
    val notes: String? = null,
    val sortOrder: Int,
    val archived: Boolean,
    val createdAt: Long,
)

@Serializable
data class CategoryDto(
    val id: Long,
    val name: String,
    val icon: String,
    val colorArgb: Int,
    val kind: String,
    val parentId: Long? = null,
    val sortOrder: Int,
    val archived: Boolean,
)

@Serializable
data class TransactionDto(
    val id: Long,
    val type: String,
    val amountMinor: Long,
    val currencyCode: String,
    val accountId: Long,
    val categoryId: Long? = null,
    val transferToAccountId: Long? = null,
    val date: String,
    val notes: String? = null,
    val fxRateToBase: Double? = null,
    val recurringRuleId: Long? = null,
    val createdAt: Long,
)

@Serializable
data class TagDto(val id: Long, val name: String, val colorArgb: Int? = null)

@Serializable
data class TransactionTagDto(val transactionId: Long, val tagId: Long)

@Serializable
data class BudgetDto(
    val id: Long,
    val categoryId: Long? = null,
    val period: String,
    val amountMinor: Long,
    val currencyCode: String,
    val startDate: String,
    val rollover: Boolean,
    val archived: Boolean,
)

@Serializable
data class GoalDto(
    val id: Long,
    val name: String,
    val icon: String,
    val colorArgb: Int,
    val targetAmountMinor: Long,
    val savedAmountMinor: Long,
    val currencyCode: String,
    val deadline: String? = null,
    val notes: String? = null,
    val archived: Boolean,
    val createdAt: Long,
)

@Serializable
data class DebtDto(
    val id: Long,
    val personName: String,
    val direction: String,
    val totalAmountMinor: Long,
    val paidAmountMinor: Long,
    val currencyCode: String,
    val dueDate: String? = null,
    val notes: String? = null,
    val settled: Boolean,
    val createdAt: Long,
)

@Serializable
data class RecurringRuleDto(
    val id: Long,
    val name: String,
    val type: String,
    val amountMinor: Long,
    val currencyCode: String,
    val accountId: Long,
    val categoryId: Long? = null,
    val transferToAccountId: Long? = null,
    val notes: String? = null,
    val frequency: String,
    val interval: Int,
    val startDate: String,
    val endDate: String? = null,
    val nextRunDate: String,
    val lastRunDate: String? = null,
    val occurrencesRemaining: Int? = null,
    val active: Boolean,
)

@Serializable
data class CurrencyDto(
    val code: String,
    val name: String,
    val symbol: String,
    val decimals: Int,
    val enabled: Boolean,
)

@Serializable
data class FxRateDto(
    val baseCode: String,
    val quoteCode: String,
    val rate: Double,
    val updatedAt: Long,
    val userOverride: Boolean,
)
