package com.spentry.app.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.spentry.app.domain.model.TransactionType
import kotlinx.datetime.LocalDate

@Entity(
    tableName = "transactions",
    indices = [
        Index("date"),
        Index("accountId"),
        Index("categoryId"),
        Index("type"),
        Index("transferToAccountId"),
        Index("recurringRuleId"),
    ],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: TransactionType,
    val amountMinor: Long,
    val currencyCode: String,
    val accountId: Long,
    val categoryId: Long? = null,
    val transferToAccountId: Long? = null,
    val date: LocalDate,
    val notes: String? = null,
    val fxRateToBase: Double? = null,
    val recurringRuleId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
)
