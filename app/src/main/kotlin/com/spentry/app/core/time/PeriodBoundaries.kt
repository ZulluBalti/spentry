package com.spentry.app.core.time

import com.spentry.app.domain.model.BudgetPeriod
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

data class Period(val from: LocalDate, val toInclusive: LocalDate)

object PeriodBoundaries {

    fun currentPeriod(
        period: BudgetPeriod,
        today: LocalDate,
        firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    ): Period = when (period) {
        BudgetPeriod.WEEKLY -> {
            val daysSinceStart = ((today.dayOfWeek.ordinal - firstDayOfWeek.ordinal) + 7) % 7
            val start = today.minus(daysSinceStart, DateTimeUnit.DAY)
            Period(start, start.plus(6, DateTimeUnit.DAY))
        }
        BudgetPeriod.MONTHLY -> {
            val start = LocalDate(today.year, today.month, 1)
            val nextMonth = start.plus(1, DateTimeUnit.MONTH)
            Period(start, nextMonth.minus(1, DateTimeUnit.DAY))
        }
    }
}
