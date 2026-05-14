package com.spentry.app.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.spentry.app.domain.model.RecurrenceFrequency
import com.spentry.app.domain.model.TransactionType
import kotlinx.datetime.LocalDate

@Entity(
    tableName = "recurring_rules",
    indices = [Index("nextRunDate"), Index("active")],
)
data class RecurringRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: TransactionType,
    val amountMinor: Long,
    val currencyCode: String,
    val accountId: Long,
    val categoryId: Long?,
    val transferToAccountId: Long?,
    val notes: String?,
    val frequency: RecurrenceFrequency,
    val interval: Int = 1,
    val startDate: LocalDate,
    val endDate: LocalDate?,
    val nextRunDate: LocalDate,
    val lastRunDate: LocalDate? = null,
    val occurrencesRemaining: Int? = null,
    val active: Boolean = true,
)
