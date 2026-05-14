package com.spentry.app.ui.screens.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spentry.app.data.db.dao.AccountDao
import com.spentry.app.data.db.dao.CategoryDao
import com.spentry.app.data.db.dao.TransactionDao
import com.spentry.app.data.db.entity.CategoryEntity
import com.spentry.app.data.db.entity.TransactionEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class TxRow(
    val tx: TransactionEntity,
    val category: CategoryEntity?,
    val accountName: String,
)

data class TransactionsUiState(
    val query: String = "",
    val rows: List<TxRow> = emptyList(),
)

@HiltViewModel
class TransactionsViewModel @Inject constructor(
    transactionDao: TransactionDao,
    categoryDao: CategoryDao,
    accountDao: AccountDao,
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")

    fun setQuery(q: String) { queryFlow.value = q }

    val state: StateFlow<TransactionsUiState> = combine(
        transactionDao.observeRecent(500),
        categoryDao.observeAll(),
        accountDao.observeAll(),
        queryFlow,
    ) { txs, cats, accounts, query ->
        val accountById = accounts.associate { it.id to it.name }
        val catById = cats.associateBy { it.id }
        val rows = txs.map { tx ->
            TxRow(
                tx = tx,
                category = tx.categoryId?.let { catById[it] },
                accountName = accountById[tx.accountId] ?: "",
            )
        }
        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) rows else rows.filter { row ->
            row.tx.notes?.lowercase()?.contains(q) == true ||
                row.category?.name?.lowercase()?.contains(q) == true ||
                row.accountName.lowercase().contains(q)
        }
        TransactionsUiState(query, filtered)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransactionsUiState())
}
