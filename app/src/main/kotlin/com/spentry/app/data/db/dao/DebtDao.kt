package com.spentry.app.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.spentry.app.data.db.entity.DebtEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DebtDao {
    @Upsert
    suspend fun upsert(debt: DebtEntity): Long

    @Query("DELETE FROM debts WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM debts WHERE id = :id")
    suspend fun getById(id: Long): DebtEntity?

    @Query("SELECT * FROM debts WHERE settled = 0 ORDER BY dueDate IS NULL, dueDate")
    fun observeOpen(): Flow<List<DebtEntity>>

    @Query("SELECT * FROM debts ORDER BY settled, dueDate IS NULL, dueDate")
    fun observeAll(): Flow<List<DebtEntity>>
}
