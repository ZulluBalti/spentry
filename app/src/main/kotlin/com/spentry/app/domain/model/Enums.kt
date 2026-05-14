package com.spentry.app.domain.model

enum class TransactionType { INCOME, EXPENSE, TRANSFER }

enum class CategoryKind { INCOME, EXPENSE }

enum class BudgetPeriod { WEEKLY, MONTHLY }

enum class RecurrenceFrequency { DAILY, WEEKLY, MONTHLY, YEARLY }

enum class DebtDirection { OWED_TO_ME, OWED_BY_ME }

enum class ThemeMode { SYSTEM, LIGHT, DARK }
