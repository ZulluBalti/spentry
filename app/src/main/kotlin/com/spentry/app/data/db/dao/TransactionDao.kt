package com.spentry.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Transaction
import androidx.room.Upsert
import androidx.sqlite.db.SupportSQLiteQuery
import com.spentry.app.data.db.entity.TransactionEntity
import com.spentry.app.data.db.entity.TransactionTagCrossRef
import com.spentry.app.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

data class CategorySpend(
    val categoryId: Long?,
    val amountMinor: Long,
)

data class DailyTotal(
    val date: LocalDate,
    val incomeMinor: Long,
    val expenseMinor: Long,
)

@Dao
interface TransactionDao {

    @Upsert
    suspend fun upsert(tx: TransactionEntity): Long

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): TransactionEntity?

    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<TransactionEntity>>

    @Query("""
        SELECT * FROM transactions
        WHERE date BETWEEN :from AND :to
        ORDER BY date DESC, id DESC
    """)
    fun observeBetween(from: LocalDate, to: LocalDate): Flow<List<TransactionEntity>>

    @Query("""
        SELECT * FROM transactions
        WHERE accountId = :accountId OR transferToAccountId = :accountId
        ORDER BY date DESC, id DESC
    """)
    fun observeForAccount(accountId: Long): Flow<List<TransactionEntity>>

    @Query("""
        SELECT categoryId AS categoryId, COALESCE(SUM(amountMinor), 0) AS amountMinor
        FROM transactions
        WHERE type = :type AND date BETWEEN :from AND :to
        GROUP BY categoryId
    """)
    fun observeCategorySpend(
        type: TransactionType,
        from: LocalDate,
        to: LocalDate,
    ): Flow<List<CategorySpend>>

    @Query("""
        SELECT date AS date,
            COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amountMinor ELSE 0 END), 0) AS incomeMinor,
            COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amountMinor ELSE 0 END), 0) AS expenseMinor
        FROM transactions
        WHERE date BETWEEN :from AND :to
        GROUP BY date
        ORDER BY date
    """)
    fun observeDailyTotals(from: LocalDate, to: LocalDate): Flow<List<DailyTotal>>

    @Query("""
        SELECT COALESCE(SUM(amountMinor), 0) FROM transactions
        WHERE categoryId = :categoryId AND type = 'EXPENSE'
          AND currencyCode = :currencyCode AND date BETWEEN :from AND :to
    """)
    fun observeCategorySpendInPeriod(
        categoryId: Long?,
        currencyCode: String,
        from: LocalDate,
        to: LocalDate,
    ): Flow<Long>

    @Query("""
        SELECT COALESCE(SUM(amountMinor), 0) FROM transactions
        WHERE type = 'EXPENSE' AND currencyCode = :currencyCode AND date BETWEEN :from AND :to
    """)
    fun observeTotalSpendInPeriod(currencyCode: String, from: LocalDate, to: LocalDate): Flow<Long>

    @RawQuery(observedEntities = [TransactionEntity::class])
    fun searchRaw(query: SupportSQLiteQuery): Flow<List<TransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addTag(crossRef: TransactionTagCrossRef)

    @Query("DELETE FROM transaction_tag_cross_ref WHERE transactionId = :transactionId")
    suspend fun clearTags(transactionId: Long)

    @Transaction
    suspend fun replaceTags(transactionId: Long, tagIds: List<Long>) {
        clearTags(transactionId)
        tagIds.forEach { addTag(TransactionTagCrossRef(transactionId, it)) }
    }

    @Query("""
        SELECT t.* FROM tags t
        INNER JOIN transaction_tag_cross_ref x ON x.tagId = t.id
        WHERE x.transactionId = :transactionId
    """)
    fun observeTagsForTransaction(transactionId: Long): Flow<List<com.spentry.app.data.db.entity.TagEntity>>

    @Query("SELECT * FROM transaction_tag_cross_ref")
    fun observeAllTagAssignments(): Flow<List<TransactionTagCrossRef>>
}
