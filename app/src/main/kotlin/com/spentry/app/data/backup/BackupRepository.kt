package com.spentry.app.data.backup

import androidx.room.withTransaction
import com.spentry.app.data.db.AppDatabase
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
import com.spentry.app.data.settings.SettingsRepository
import com.spentry.app.domain.model.BudgetPeriod
import com.spentry.app.domain.model.CategoryKind
import com.spentry.app.domain.model.DebtDirection
import com.spentry.app.domain.model.RecurrenceFrequency
import com.spentry.app.domain.model.ThemeMode
import com.spentry.app.domain.model.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupRepository @Inject constructor(
    private val db: AppDatabase,
    private val settings: SettingsRepository,
) {
    val json: Json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportBundle(): BackupBundle {
        val s = settings.settings.first()
        val accounts = db.accountDao().observeAll().first()
        val categories = db.categoryDao().observeAll().first()
        val transactions = db.transactionDao().observeRecent(Int.MAX_VALUE).first()
        val tags = db.tagDao().observeAll().first()
        val budgets = db.budgetDao().observeActive().first()
        val goals = db.goalDao().observeActive().first()
        val debts = db.debtDao().observeAll().first()
        val rules = db.recurringDao().observeAll().first()
        val currencies = db.currencyDao().observeAll().first()
        val fxRates = db.fxRateDao().observeAll().first()
        val crossRefs = transactions.flatMap { tx ->
            db.transactionDao().observeTagsForTransaction(tx.id).first()
                .map { tag -> TransactionTagCrossRef(tx.id, tag.id) }
        }

        return BackupBundle(
            version = 1,
            exportedAt = Clock.System.now().toString(),
            settings = SettingsDto(
                baseCurrency = s.baseCurrency,
                themeMode = s.themeMode.name,
                firstDayOfWeek = s.firstDayOfWeek,
                onboardingComplete = s.onboardingComplete,
            ),
            accounts = accounts.map { it.toDto() },
            categories = categories.map { it.toDto() },
            transactions = transactions.map { it.toDto() },
            tags = tags.map { TagDto(it.id, it.name, it.colorArgb) },
            transactionTags = crossRefs.map { TransactionTagDto(it.transactionId, it.tagId) },
            budgets = budgets.map { it.toDto() },
            goals = goals.map { it.toDto() },
            debts = debts.map { it.toDto() },
            recurringRules = rules.map { it.toDto() },
            currencies = currencies.map { CurrencyDto(it.code, it.name, it.symbol, it.decimals, it.enabled) },
            fxRates = fxRates.map { FxRateDto(it.baseCode, it.quoteCode, it.rate, it.updatedAt, it.userOverride) },
        )
    }

    suspend fun exportJson(): String = json.encodeToString(BackupBundle.serializer(), exportBundle())

    suspend fun importJson(text: String) {
        val bundle = json.decodeFromString(BackupBundle.serializer(), text)
        importBundle(bundle)
    }

    private suspend fun importBundle(bundle: BackupBundle) {
        db.withTransaction {
            clearAll()
            insertAll(bundle)
        }

        // Apply settings outside the DB transaction (DataStore).
        settings.setBaseCurrency(bundle.settings.baseCurrency)
        settings.setThemeMode(runCatching { ThemeMode.valueOf(bundle.settings.themeMode) }.getOrDefault(ThemeMode.SYSTEM))
        settings.setFirstDayOfWeek(bundle.settings.firstDayOfWeek)
        settings.setOnboardingComplete(bundle.settings.onboardingComplete)
    }

    private suspend fun clearAll() {
        db.openHelper.writableDatabase.run {
            execSQL("DELETE FROM transaction_tag_cross_ref")
            execSQL("DELETE FROM transactions")
            execSQL("DELETE FROM budgets")
            execSQL("DELETE FROM goals")
            execSQL("DELETE FROM debts")
            execSQL("DELETE FROM recurring_rules")
            execSQL("DELETE FROM tags")
            execSQL("DELETE FROM categories")
            execSQL("DELETE FROM accounts")
            execSQL("DELETE FROM fx_rates")
            execSQL("DELETE FROM currencies")
        }
    }

    private suspend fun insertAll(b: BackupBundle) {
        db.currencyDao().upsertAll(b.currencies.map {
            CurrencyEntity(it.code, it.name, it.symbol, it.decimals, it.enabled)
        })
        db.fxRateDao().upsertAll(b.fxRates.map {
            FxRateEntity(it.baseCode, it.quoteCode, it.rate, it.updatedAt, it.userOverride)
        })
        b.accounts.forEach { db.accountDao().upsert(it.toEntity()) }
        b.categories.forEach { db.categoryDao().upsert(it.toEntity()) }
        b.tags.forEach { db.tagDao().upsert(TagEntity(it.id, it.name, it.colorArgb)) }
        b.transactions.forEach { db.transactionDao().upsert(it.toEntity()) }
        b.transactionTags.forEach { db.transactionDao().addTag(TransactionTagCrossRef(it.transactionId, it.tagId)) }
        b.budgets.forEach { db.budgetDao().upsert(it.toEntity()) }
        b.recurringRules.forEach { db.recurringDao().upsert(it.toEntity()) }
        b.goals.forEach { db.goalDao().upsert(it.toEntity()) }
        b.debts.forEach { db.debtDao().upsert(it.toEntity()) }
    }
}

private fun AccountEntity.toDto() = AccountDto(
    id, name, icon, colorArgb, currencyCode, initialBalanceMinor, notes, sortOrder, archived, createdAt
)

private fun AccountDto.toEntity() = AccountEntity(
    id, name, icon, colorArgb, currencyCode, initialBalanceMinor, notes, sortOrder, archived, createdAt
)

private fun CategoryEntity.toDto() = CategoryDto(
    id, name, icon, colorArgb, kind.name, parentId, sortOrder, archived
)

private fun CategoryDto.toEntity() = CategoryEntity(
    id, name, icon, colorArgb, CategoryKind.valueOf(kind), parentId, sortOrder, archived
)

private fun TransactionEntity.toDto() = TransactionDto(
    id, type.name, amountMinor, currencyCode, accountId, categoryId, transferToAccountId,
    date.toString(), notes, fxRateToBase, recurringRuleId, createdAt
)

private fun TransactionDto.toEntity() = TransactionEntity(
    id = id,
    type = TransactionType.valueOf(type),
    amountMinor = amountMinor,
    currencyCode = currencyCode,
    accountId = accountId,
    categoryId = categoryId,
    transferToAccountId = transferToAccountId,
    date = LocalDate.parse(date),
    notes = notes,
    fxRateToBase = fxRateToBase,
    recurringRuleId = recurringRuleId,
    createdAt = createdAt,
)

private fun BudgetEntity.toDto() = BudgetDto(
    id, categoryId, period.name, amountMinor, currencyCode, startDate.toString(), rollover, archived
)

private fun BudgetDto.toEntity() = BudgetEntity(
    id, categoryId, BudgetPeriod.valueOf(period), amountMinor, currencyCode,
    LocalDate.parse(startDate), rollover, archived
)

private fun GoalEntity.toDto() = GoalDto(
    id, name, icon, colorArgb, targetAmountMinor, savedAmountMinor, currencyCode,
    deadline?.toString(), notes, archived, createdAt
)

private fun GoalDto.toEntity() = GoalEntity(
    id, name, icon, colorArgb, targetAmountMinor, savedAmountMinor, currencyCode,
    deadline?.let(LocalDate::parse), notes, archived, createdAt
)

private fun DebtEntity.toDto() = DebtDto(
    id, personName, direction.name, totalAmountMinor, paidAmountMinor, currencyCode,
    dueDate?.toString(), notes, settled, createdAt
)

private fun DebtDto.toEntity() = DebtEntity(
    id, personName, DebtDirection.valueOf(direction), totalAmountMinor, paidAmountMinor,
    currencyCode, dueDate?.let(LocalDate::parse), notes, settled, createdAt
)

private fun RecurringRuleEntity.toDto() = RecurringRuleDto(
    id, name, type.name, amountMinor, currencyCode, accountId, categoryId,
    transferToAccountId, notes, frequency.name, interval,
    startDate.toString(), endDate?.toString(),
    nextRunDate.toString(), lastRunDate?.toString(),
    occurrencesRemaining, active
)

private fun RecurringRuleDto.toEntity() = RecurringRuleEntity(
    id = id,
    name = name,
    type = TransactionType.valueOf(type),
    amountMinor = amountMinor,
    currencyCode = currencyCode,
    accountId = accountId,
    categoryId = categoryId,
    transferToAccountId = transferToAccountId,
    notes = notes,
    frequency = RecurrenceFrequency.valueOf(frequency),
    interval = interval,
    startDate = LocalDate.parse(startDate),
    endDate = endDate?.let(LocalDate::parse),
    nextRunDate = LocalDate.parse(nextRunDate),
    lastRunDate = lastRunDate?.let(LocalDate::parse),
    occurrencesRemaining = occurrencesRemaining,
    active = active,
)
