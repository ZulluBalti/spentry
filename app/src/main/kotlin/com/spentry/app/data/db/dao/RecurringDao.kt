package com.spentry.app.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.spentry.app.data.db.entity.RecurringRuleEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

@Dao
interface RecurringDao {

    @Upsert
    suspend fun upsert(rule: RecurringRuleEntity): Long

    @Query("DELETE FROM recurring_rules WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM recurring_rules WHERE id = :id")
    suspend fun getById(id: Long): RecurringRuleEntity?

    @Query("SELECT * FROM recurring_rules WHERE active = 1 AND nextRunDate <= :on ORDER BY nextRunDate")
    suspend fun getDueOn(on: LocalDate): List<RecurringRuleEntity>

    @Query("SELECT * FROM recurring_rules ORDER BY active DESC, nextRunDate")
    fun observeAll(): Flow<List<RecurringRuleEntity>>
}
