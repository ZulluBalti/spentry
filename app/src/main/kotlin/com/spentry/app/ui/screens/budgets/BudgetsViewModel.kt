package com.spentry.app.ui.screens.budgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spentry.app.core.time.PeriodBoundaries
import com.spentry.app.data.db.dao.BudgetDao
import com.spentry.app.data.db.dao.CategoryDao
import com.spentry.app.data.db.dao.TransactionDao
import com.spentry.app.data.db.entity.BudgetEntity
import com.spentry.app.data.db.entity.CategoryEntity
import com.spentry.app.data.settings.SettingsRepository
import com.spentry.app.domain.model.BudgetPeriod
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import javax.inject.Inject

data class BudgetRow(
    val budget: BudgetEntity,
    val category: CategoryEntity?,
    val periodFrom: LocalDate,
    val periodToInclusive: LocalDate,
    val spentMinor: Long,
) {
    val limitMinor: Long get() = budget.amountMinor
    val remainingMinor: Long get() = (limitMinor - spentMinor).coerceAtLeast(0L)
    val progress: Float
        get() = if (limitMinor <= 0L) 0f else (spentMinor.toFloat() / limitMinor.toFloat()).coerceIn(0f, 1f)
    val overBudget: Boolean get() = spentMinor > limitMinor
}

data class BudgetsUiState(
    val rows: List<BudgetRow> = emptyList(),
    val loading: Boolean = true,
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class BudgetsViewModel @Inject constructor(
    private val budgetDao: BudgetDao,
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
    private val settings: SettingsRepository,
) : ViewModel() {

    val state: StateFlow<BudgetsUiState> = combine(
        budgetDao.observeActive(),
        categoryDao.observeAll(),
        settings.settings,
    ) { budgets, categories, s ->
        Triple(budgets, categories.associateBy { it.id }, s.firstDayOfWeek)
    }.flatMapLatest { (budgets, catById, firstDow) ->
        if (budgets.isEmpty()) flowOf(BudgetsUiState(rows = emptyList(), loading = false))
        else {
            val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
            val dow = DayOfWeek.of(firstDow.coerceIn(1, 7))
            val rowFlows = budgets.map { b ->
                val period = PeriodBoundaries.currentPeriod(b.period, today, dow)
                val spentFlow = if (b.categoryId == null) {
                    transactionDao.observeTotalSpendInPeriod(b.currencyCode, period.from, period.toInclusive)
                } else {
                    transactionDao.observeCategorySpendInPeriod(b.categoryId, b.currencyCode, period.from, period.toInclusive)
                }
                spentFlow.map { spent ->
                    BudgetRow(
                        budget = b,
                        category = b.categoryId?.let { catById[it] },
                        periodFrom = period.from,
                        periodToInclusive = period.toInclusive,
                        spentMinor = spent,
                    )
                }
            }
            combine(rowFlows) { arr -> BudgetsUiState(rows = arr.toList(), loading = false) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BudgetsUiState())

    fun delete(id: Long) {
        viewModelScope.launch { budgetDao.delete(id) }
    }
}
