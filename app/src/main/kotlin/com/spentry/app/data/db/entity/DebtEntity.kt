package com.spentry.app.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.spentry.app.domain.model.DebtDirection
import kotlinx.datetime.LocalDate

@Entity(
    tableName = "debts",
    indices = [Index("direction"), Index("settled")],
)
data class DebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personName: String,
    val direction: DebtDirection,
    val totalAmountMinor: Long,
    val paidAmountMinor: Long = 0L,
    val currencyCode: String,
    val dueDate: LocalDate? = null,
    val notes: String? = null,
    val settled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)
