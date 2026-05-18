package com.spentry.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.spentry.app.data.db.entity.AccountEntity
import kotlinx.coroutines.flow.Flow

data class AccountWithBalance(
    val id: Long,
    val name: String,
    val icon: String,
    val colorArgb: Int,
    val currencyCode: String,
    val sortOrder: Int,
    val archived: Boolean,
    val initialBalanceMinor: Long,
    val incomeMinor: Long,
    val expenseMinor: Long,
    val transferInMinor: Long,
    val transferOutMinor: Long,
) {
    val balanceMinor: Long
        get() = initialBalanceMinor + incomeMinor - expenseMinor + transferInMinor - transferOutMinor
}

@Dao
interface AccountDao {

    @Upsert
    suspend fun upsert(account: AccountEntity): Long

    @Update
    suspend fun update(account: AccountEntity)

    @Query("UPDATE accounts SET archived = :archived WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean)

    @Query("UPDATE accounts SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun setSortOrder(id: Long, sortOrder: Int)

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun getById(id: Long): AccountEntity?

    @Query("SELECT * FROM accounts ORDER BY sortOrder, name")
    fun observeAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE archived = 0 ORDER BY sortOrder, name")
    fun observeActive(): Flow<List<AccountEntity>>

    @Query("""
        SELECT a.id AS id, a.name AS name, a.icon AS icon, a.colorArgb AS colorArgb,
               a.currencyCode AS currencyCode, a.sortOrder AS sortOrder, a.archived AS archived,
               a.initialBalanceMinor AS initialBalanceMinor,
               COALESCE(SUM(CASE WHEN t.type = 'INCOME' AND t.accountId = a.id THEN t.amountMinor ELSE 0 END), 0) AS incomeMinor,
               COALESCE(SUM(CASE WHEN t.type = 'EXPENSE' AND t.accountId = a.id THEN t.amountMinor ELSE 0 END), 0) AS expenseMinor,
               COALESCE(SUM(CASE WHEN t.type = 'TRANSFER' AND t.transferToAccountId = a.id THEN t.amountMinor ELSE 0 END), 0) AS transferInMinor,
               COALESCE(SUM(CASE WHEN t.type = 'TRANSFER' AND t.accountId = a.id THEN t.amountMinor ELSE 0 END), 0) AS transferOutMinor
        FROM accounts a
        LEFT JOIN transactions t ON (t.accountId = a.id OR t.transferToAccountId = a.id)
        GROUP BY a.id
        ORDER BY a.archived, a.sortOrder, a.name
    """)
    fun observeWithBalances(): Flow<List<AccountWithBalance>>

    @Query("SELECT COUNT(*) FROM accounts WHERE archived = 0")
    suspend fun activeCount(): Int
}
