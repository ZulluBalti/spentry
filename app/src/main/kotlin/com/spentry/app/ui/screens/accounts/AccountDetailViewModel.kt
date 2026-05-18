package com.spentry.app.ui.screens.accounts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spentry.app.data.db.dao.AccountDao
import com.spentry.app.data.db.dao.AccountWithBalance
import com.spentry.app.data.db.dao.CategoryDao
import com.spentry.app.data.db.dao.TransactionDao
import com.spentry.app.data.db.entity.CategoryEntity
import com.spentry.app.data.db.entity.TransactionEntity
import com.spentry.app.domain.model.TransactionType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class AccountTxRow(
    val tx: TransactionEntity,
    val category: CategoryEntity?,
    val otherAccountName: String?,
    val incomingForThisAccount: Boolean,
)

data class AccountDetailUiState(
    val loading: Boolean = true,
    val account: AccountWithBalance? = null,
    val transactions: List<AccountTxRow> = emptyList(),
)

@HiltViewModel
class AccountDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val accountDao: AccountDao,
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
) : ViewModel() {

    private val accountId: Long = savedStateHandle.get<String>("id")?.toLongOrNull() ?: 0L

    val state: StateFlow<AccountDetailUiState> = combine(
        accountDao.observeWithBalances(),
        transactionDao.observeForAccount(accountId),
        categoryDao.observeAll(),
    ) { accounts, txs, categories ->
        val acct = accounts.firstOrNull { it.id == accountId }
        val accountNameById = accounts.associate { it.id to it.name }
        val categoryById = categories.associateBy { it.id }
        val rows = txs.map { tx ->
            val other = when (tx.type) {
                TransactionType.TRANSFER ->
                    if (tx.accountId == accountId) tx.transferToAccountId else tx.accountId
                else -> null
            }
            AccountTxRow(
                tx = tx,
                category = tx.categoryId?.let { categoryById[it] },
                otherAccountName = other?.let { accountNameById[it] },
                incomingForThisAccount = tx.type == TransactionType.TRANSFER && tx.transferToAccountId == accountId,
            )
        }
        AccountDetailUiState(loading = false, account = acct, transactions = rows)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AccountDetailUiState())
}
