package com.spentry.app.data.db.entity

import androidx.room.Entity

@Entity(
    tableName = "fx_rates",
    primaryKeys = ["baseCode", "quoteCode"],
)
data class FxRateEntity(
    val baseCode: String,
    val quoteCode: String,
    val rate: Double,
    val updatedAt: Long = System.currentTimeMillis(),
    val userOverride: Boolean = false,
)
