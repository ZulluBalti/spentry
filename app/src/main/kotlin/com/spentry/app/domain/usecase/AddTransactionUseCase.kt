package com.spentry.app.domain.usecase

import androidx.room.withTransaction
import com.spentry.app.data.db.AppDatabase
import com.spentry.app.data.db.dao.TagDao
import com.spentry.app.data.db.dao.TransactionDao
import com.spentry.app.data.db.entity.TagEntity
import com.spentry.app.data.db.entity.TransactionEntity
import com.spentry.app.domain.currency.CurrencyConverter
import com.spentry.app.domain.model.TransactionType
import kotlinx.datetime.LocalDate
import javax.inject.Inject

data class TransactionDraft(
    val id: Long = 0L,
    val type: TransactionType,
    val amountMinor: Long,
    val currencyCode: String,
    val accountId: Long,
    val categoryId: Long?,
    val transferToAccountId: Long?,
    val date: LocalDate,
    val notes: String?,
    val tagNames: List<String> = emptyList(),
    val recurringRuleId: Long? = null,
)

class AddTransactionUseCase @Inject constructor(
    private val db: AppDatabase,
    private val transactionDao: TransactionDao,
    private val tagDao: TagDao,
    private val converter: CurrencyConverter,
    private val baseCurrencyProvider: BaseCurrencyProvider,
) {
    suspend operator fun invoke(draft: TransactionDraft): Long {
        require(draft.amountMinor > 0) { "Amount must be positive" }
        if (draft.type == TransactionType.TRANSFER) {
            requireNotNull(draft.transferToAccountId) { "Transfer needs target account" }
            require(draft.transferToAccountId != draft.accountId) { "Cannot transfer to same account" }
        }

        val fxRate = if (draft.type == TransactionType.TRANSFER) {
            null
        } else {
            val base = baseCurrencyProvider.current()
            if (base != draft.currencyCode) converter.rate(draft.currencyCode, base) else null
        }

        val entity = TransactionEntity(
            id = draft.id,
            type = draft.type,
            amountMinor = draft.amountMinor,
            currencyCode = draft.currencyCode,
            accountId = draft.accountId,
            categoryId = if (draft.type == TransactionType.TRANSFER) null else draft.categoryId,
            transferToAccountId = if (draft.type == TransactionType.TRANSFER) draft.transferToAccountId else null,
            date = draft.date,
            notes = draft.notes,
            fxRateToBase = fxRate,
            recurringRuleId = draft.recurringRuleId,
        )

        return db.withTransaction {
            val id = transactionDao.upsert(entity)
            val tagIds = draft.tagNames
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .map { name ->
                    tagDao.findByName(name)?.id ?: tagDao.upsert(TagEntity(name = name))
                }
            transactionDao.replaceTags(id, tagIds)
            id
        }
    }
}
