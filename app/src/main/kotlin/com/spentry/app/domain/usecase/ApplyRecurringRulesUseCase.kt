package com.spentry.app.domain.usecase

import com.spentry.app.data.db.dao.RecurringDao
import com.spentry.app.data.db.entity.RecurringRuleEntity
import com.spentry.app.domain.model.RecurrenceFrequency
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import javax.inject.Inject

class ApplyRecurringRulesUseCase @Inject constructor(
    private val recurringDao: RecurringDao,
    private val addTransaction: AddTransactionUseCase,
) {
    suspend operator fun invoke(asOf: LocalDate = todayLocal()): Int {
        val due = recurringDao.getDueOn(asOf)
        var materialized = 0
        for (rule in due) {
            if (!rule.active) continue
            var nextRun = rule.nextRunDate
            var remaining = rule.occurrencesRemaining
            var lastRun: LocalDate? = rule.lastRunDate
            var perRule = 0
            while (
                nextRun <= asOf &&
                (rule.endDate == null || nextRun <= rule.endDate) &&
                (remaining == null || remaining > 0) &&
                perRule < MAX_PER_RULE
            ) {
                addTransaction(
                    TransactionDraft(
                        type = rule.type,
                        amountMinor = rule.amountMinor,
                        currencyCode = rule.currencyCode,
                        accountId = rule.accountId,
                        categoryId = rule.categoryId,
                        transferToAccountId = rule.transferToAccountId,
                        date = nextRun,
                        notes = rule.notes,
                        recurringRuleId = rule.id,
                    )
                )
                materialized++
                perRule++
                lastRun = nextRun
                nextRun = advance(nextRun, rule.frequency, rule.interval)
                if (remaining != null) remaining--
            }
            val exhausted = (remaining != null && remaining <= 0) ||
                (rule.endDate != null && nextRun > rule.endDate)
            recurringDao.upsert(
                rule.copy(
                    nextRunDate = nextRun,
                    lastRunDate = lastRun,
                    occurrencesRemaining = remaining,
                    active = !exhausted,
                )
            )
        }
        return materialized
    }

    private companion object {
        const val MAX_PER_RULE = 120
    }

    private fun advance(from: LocalDate, freq: RecurrenceFrequency, interval: Int): LocalDate {
        val period = when (freq) {
            RecurrenceFrequency.DAILY -> DatePeriod(days = interval)
            RecurrenceFrequency.WEEKLY -> DatePeriod(days = 7 * interval)
            RecurrenceFrequency.MONTHLY -> DatePeriod(months = interval)
            RecurrenceFrequency.YEARLY -> DatePeriod(years = interval)
        }
        return from.plus(period)
    }
}

internal fun todayLocal(): LocalDate = kotlinx.datetime.Clock.System.todayIn(TimeZone.currentSystemDefault())
