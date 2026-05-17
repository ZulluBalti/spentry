package com.spentry.app.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.spentry.app.domain.model.BudgetPeriod
import kotlinx.datetime.LocalDate

@Entity(
    tableName = "budgets",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("categoryId"), Index("archived")],
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long?,
    val period: BudgetPeriod,
    val amountMinor: Long,
    val currencyCode: String,
    val startDate: LocalDate,
    val rollover: Boolean = false,
    val archived: Boolean = false,
)
