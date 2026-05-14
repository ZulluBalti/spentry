package com.spentry.app.data.db

import androidx.room.TypeConverter
import com.spentry.app.domain.model.BudgetPeriod
import com.spentry.app.domain.model.CategoryKind
import com.spentry.app.domain.model.DebtDirection
import com.spentry.app.domain.model.RecurrenceFrequency
import com.spentry.app.domain.model.TransactionType
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

class Converters {

    @TypeConverter fun localDateToString(date: LocalDate?): String? = date?.toString()
    @TypeConverter fun stringToLocalDate(value: String?): LocalDate? = value?.let { LocalDate.parse(it) }

    @TypeConverter fun instantToMillis(instant: Instant?): Long? = instant?.toEpochMilliseconds()
    @TypeConverter fun millisToInstant(value: Long?): Instant? = value?.let { Instant.fromEpochMilliseconds(it) }

    @TypeConverter fun transactionTypeToString(type: TransactionType): String = type.name
    @TypeConverter fun stringToTransactionType(value: String): TransactionType = TransactionType.valueOf(value)

    @TypeConverter fun categoryKindToString(kind: CategoryKind): String = kind.name
    @TypeConverter fun stringToCategoryKind(value: String): CategoryKind = CategoryKind.valueOf(value)

    @TypeConverter fun budgetPeriodToString(p: BudgetPeriod): String = p.name
    @TypeConverter fun stringToBudgetPeriod(v: String): BudgetPeriod = BudgetPeriod.valueOf(v)

    @TypeConverter fun frequencyToString(f: RecurrenceFrequency): String = f.name
    @TypeConverter fun stringToFrequency(v: String): RecurrenceFrequency = RecurrenceFrequency.valueOf(v)

    @TypeConverter fun debtDirectionToString(d: DebtDirection): String = d.name
    @TypeConverter fun stringToDebtDirection(v: String): DebtDirection = DebtDirection.valueOf(v)
}
