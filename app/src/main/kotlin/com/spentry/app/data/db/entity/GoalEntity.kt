package com.spentry.app.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.datetime.LocalDate

@Entity(
    tableName = "goals",
    indices = [Index("archived")],
)
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String,
    val colorArgb: Int,
    val targetAmountMinor: Long,
    val savedAmountMinor: Long = 0L,
    val currencyCode: String,
    val deadline: LocalDate? = null,
    val notes: String? = null,
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)
