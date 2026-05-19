package com.spentry.app.ui.screens.recurring

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spentry.app.data.db.dao.AccountDao
import com.spentry.app.data.db.dao.CategoryDao
import com.spentry.app.data.db.dao.RecurringDao
import com.spentry.app.data.db.entity.AccountEntity
import com.spentry.app.data.db.entity.CategoryEntity
import com.spentry.app.data.db.entity.RecurringRuleEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RecurringRow(
    val rule: RecurringRuleEntity,
    val account: AccountEntity?,
    val transferToAccount: AccountEntity?,
    val category: CategoryEntity?,
)

data class RecurringUiState(
    val rows: List<RecurringRow> = emptyList(),
    val loading: Boolean = true,
)

@HiltViewModel
class RecurringViewModel @Inject constructor(
    private val recurringDao: RecurringDao,
    accountDao: AccountDao,
    categoryDao: CategoryDao,
) : ViewModel() {

    val state: StateFlow<RecurringUiState> = combine(
        recurringDao.observeAll(),
        accountDao.observeAll(),
        categoryDao.observeAll(),
    ) { rules, accounts, categories ->
        val accountById = accounts.associateBy { it.id }
        val categoryById = categories.associateBy { it.id }
        RecurringUiState(
            loading = false,
            rows = rules.map { r ->
                RecurringRow(
                    rule = r,
                    account = accountById[r.accountId],
                    transferToAccount = r.transferToAccountId?.let { accountById[it] },
                    category = r.categoryId?.let { categoryById[it] },
                )
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecurringUiState())

    fun setActive(id: Long, active: Boolean) {
        viewModelScope.launch {
            val existing = recurringDao.getById(id) ?: return@launch
            recurringDao.upsert(existing.copy(active = active))
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { recurringDao.delete(id) }
    }
}
