package com.spentry.app.ui.screens.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spentry.app.data.db.dao.AccountDao
import com.spentry.app.data.db.dao.CategoryDao
import com.spentry.app.data.db.dao.TagDao
import com.spentry.app.data.db.dao.TransactionDao
import com.spentry.app.data.db.entity.AccountEntity
import com.spentry.app.data.db.entity.CategoryEntity
import com.spentry.app.data.db.entity.TagEntity
import com.spentry.app.data.db.entity.TransactionEntity
import com.spentry.app.domain.model.TransactionType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import javax.inject.Inject

data class TxRow(
    val tx: TransactionEntity,
    val category: CategoryEntity?,
    val accountName: String,
    val tagIds: Set<Long>,
)

enum class DatePreset { ALL, THIS_MONTH, LAST_MONTH, THIS_YEAR, CUSTOM }

data class TxFilter(
    val query: String = "",
    val datePreset: DatePreset = DatePreset.ALL,
    val customFrom: LocalDate? = null,
    val customTo: LocalDate? = null,
    val types: Set<TransactionType> = emptySet(),
    val accountIds: Set<Long> = emptySet(),
    val categoryIds: Set<Long> = emptySet(),
    val tagIds: Set<Long> = emptySet(),
    val minAmountMinor: Long? = null,
    val maxAmountMinor: Long? = null,
) {
    val activeCount: Int = run {
        var n = 0
        if (datePreset != DatePreset.ALL) n++
        if (types.isNotEmpty()) n++
        if (accountIds.isNotEmpty()) n++
        if (categoryIds.isNotEmpty()) n++
        if (tagIds.isNotEmpty()) n++
        if (minAmountMinor != null || maxAmountMinor != null) n++
        n
    }
}

data class TransactionsUiState(
    val filter: TxFilter = TxFilter(),
    val rows: List<TxRow> = emptyList(),
    val accounts: List<AccountEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val tags: List<TagEntity> = emptyList(),
)

@HiltViewModel
class TransactionsViewModel @Inject constructor(
    private val transactionDao: TransactionDao,
    categoryDao: CategoryDao,
    accountDao: AccountDao,
    tagDao: TagDao,
) : ViewModel() {

    private val filterFlow = MutableStateFlow(TxFilter())

    fun setQuery(q: String) = filterFlow.update { it.copy(query = q) }
    fun updateFilter(transform: (TxFilter) -> TxFilter) = filterFlow.update(transform)
    fun resetFilter() = filterFlow.update { TxFilter(query = it.query) }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch { transactionDao.delete(id) }
    }

    private data class TagsBundle(
        val tags: List<TagEntity>,
        val tagIdsByTx: Map<Long, Set<Long>>,
    )

    private val tagsBundleFlow = combine(
        tagDao.observeAll(),
        transactionDao.observeAllTagAssignments(),
    ) { tags, xrefs ->
        val tagIdsByTx: Map<Long, Set<Long>> = xrefs
            .groupBy { it.transactionId }
            .mapValues { e -> e.value.map { it.tagId }.toSet() }
        TagsBundle(tags, tagIdsByTx)
    }

    val state: StateFlow<TransactionsUiState> = combine(
        transactionDao.observeRecent(5000),
        categoryDao.observeAll(),
        accountDao.observeAll(),
        tagsBundleFlow,
        filterFlow,
    ) { txs, cats, accounts, bundle, filter ->
        val tags = bundle.tags
        val tagIdsByTx = bundle.tagIdsByTx

        val catById = cats.associateBy { it.id }
        val accountById = accounts.associate { it.id to it.name }

        val (from, to) = resolveDateRange(filter)
        val q = filter.query.trim().lowercase()

        val rows = txs.asSequence()
            .filter { tx ->
                (from == null || tx.date >= from) &&
                    (to == null || tx.date <= to) &&
                    (filter.types.isEmpty() || tx.type in filter.types) &&
                    (filter.accountIds.isEmpty() ||
                        tx.accountId in filter.accountIds ||
                        (tx.transferToAccountId != null && tx.transferToAccountId in filter.accountIds)) &&
                    (filter.categoryIds.isEmpty() || (tx.categoryId != null && tx.categoryId in filter.categoryIds)) &&
                    (filter.minAmountMinor == null || tx.amountMinor >= filter.minAmountMinor) &&
                    (filter.maxAmountMinor == null || tx.amountMinor <= filter.maxAmountMinor) &&
                    (filter.tagIds.isEmpty() || (tagIdsByTx[tx.id]?.any { it in filter.tagIds } == true))
            }
            .map { tx ->
                TxRow(
                    tx = tx,
                    category = tx.categoryId?.let { catById[it] },
                    accountName = accountById[tx.accountId] ?: "",
                    tagIds = tagIdsByTx[tx.id].orEmpty(),
                )
            }
            .filter { row ->
                if (q.isEmpty()) true else
                    row.tx.notes?.lowercase()?.contains(q) == true ||
                        row.category?.name?.lowercase()?.contains(q) == true ||
                        row.accountName.lowercase().contains(q)
            }
            .toList()

        TransactionsUiState(
            filter = filter,
            rows = rows,
            accounts = accounts,
            categories = cats,
            tags = tags,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransactionsUiState())

    private fun resolveDateRange(filter: TxFilter): Pair<LocalDate?, LocalDate?> {
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        return when (filter.datePreset) {
            DatePreset.ALL -> null to null
            DatePreset.THIS_MONTH -> {
                val from = LocalDate(today.year, today.month, 1)
                val to = from.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
                from to to
            }
            DatePreset.LAST_MONTH -> {
                val firstThis = LocalDate(today.year, today.month, 1)
                val from = firstThis.minus(1, DateTimeUnit.MONTH)
                val to = firstThis.minus(1, DateTimeUnit.DAY)
                from to to
            }
            DatePreset.THIS_YEAR -> {
                LocalDate(today.year, 1, 1) to LocalDate(today.year, 12, 31)
            }
            DatePreset.CUSTOM -> filter.customFrom to filter.customTo
        }
    }
}
