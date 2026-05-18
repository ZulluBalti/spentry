package com.spentry.app.ui.screens.more

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spentry.app.data.db.dao.AccountDao
import com.spentry.app.data.db.dao.BudgetDao
import com.spentry.app.data.db.dao.CategoryDao
import com.spentry.app.data.db.dao.DebtDao
import com.spentry.app.data.db.dao.GoalDao
import com.spentry.app.data.db.dao.RecurringDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class MoreCounts(
    val accounts: Int = 0,
    val categories: Int = 0,
    val budgets: Int = 0,
    val goals: Int = 0,
    val debts: Int = 0,
    val recurring: Int = 0,
)

@HiltViewModel
class MoreViewModel @Inject constructor(
    accountDao: AccountDao,
    categoryDao: CategoryDao,
    budgetDao: BudgetDao,
    goalDao: GoalDao,
    debtDao: DebtDao,
    recurringDao: RecurringDao,
) : ViewModel() {

    val counts: StateFlow<MoreCounts> = combine(
        accountDao.observeActive().map { it.size },
        categoryDao.observeAll().map { list -> list.count { !it.archived } },
        budgetDao.observeActive().map { it.size },
        combine(
            goalDao.observeActive().map { it.size },
            debtDao.observeOpen().map { it.size },
            recurringDao.observeAll().map { list -> list.count { it.active } },
        ) { goals, debts, recurring -> Triple(goals, debts, recurring) },
    ) { accounts, categories, budgets, gdrTriple ->
        val (goals, debts, recurring) = gdrTriple
        MoreCounts(
            accounts = accounts,
            categories = categories,
            budgets = budgets,
            goals = goals,
            debts = debts,
            recurring = recurring,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MoreCounts())
}
