package com.spentry.app.ui.screens.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spentry.app.core.money.Money
import com.spentry.app.data.db.dao.CategoryDao
import com.spentry.app.data.db.dao.TransactionDao
import com.spentry.app.data.db.entity.CategoryEntity
import com.spentry.app.data.settings.SettingsRepository
import com.spentry.app.domain.currency.CurrencyConverter
import com.spentry.app.domain.model.TransactionType
import com.spentry.app.domain.usecase.todayLocal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import javax.inject.Inject

enum class AnalyticsRange(val label: String) {
    WEEK("Week"),
    MONTH("Month"),
    QUARTER("3 months"),
    YEAR("Year"),
}

data class CategorySlice(
    val category: CategoryEntity?,
    val amount: Money,
    val fraction: Float,
)

data class DailyPoint(
    val date: LocalDate,
    val income: Money,
    val expense: Money,
)

data class AnalyticsUiState(
    val range: AnalyticsRange = AnalyticsRange.MONTH,
    val from: LocalDate = todayLocal(),
    val to: LocalDate = todayLocal(),
    val baseCurrency: String = "USD",
    val totalIncome: Money = Money.zero("USD"),
    val totalExpense: Money = Money.zero("USD"),
    val expenseByCategory: List<CategorySlice> = emptyList(),
    val daily: List<DailyPoint> = emptyList(),
    val loading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val transactionDao: TransactionDao,
    private val categoryDao: CategoryDao,
    private val settings: SettingsRepository,
    private val converter: CurrencyConverter,
) : ViewModel() {

    private val range = MutableStateFlow(AnalyticsRange.MONTH)

    val state: StateFlow<AnalyticsUiState> = range.flatMapLatest { r ->
        val today = todayLocal()
        val (from, to) = rangeBounds(r, today)
        combine(
            settings.settings,
            transactionDao.observeBetween(from, to),
            categoryDao.observeAll(),
        ) { s, tx, categories ->
            val base = s.baseCurrency
            val catById = categories.associateBy { it.id }

            var incomeMinor = 0L
            var expenseMinor = 0L
            val expenseByCatMinor = HashMap<Long?, Long>()
            val incomeByDate = HashMap<LocalDate, Long>()
            val expenseByDate = HashMap<LocalDate, Long>()
            for (t in tx) {
                val converted = converter.convert(Money(t.amountMinor, t.currencyCode), base)
                when (t.type) {
                    TransactionType.INCOME -> {
                        incomeMinor += converted.amountMinor
                        incomeByDate.merge(t.date, converted.amountMinor) { a, b -> a + b }
                    }
                    TransactionType.EXPENSE -> {
                        expenseMinor += converted.amountMinor
                        expenseByCatMinor.merge(t.categoryId, converted.amountMinor) { a, b -> a + b }
                        expenseByDate.merge(t.date, converted.amountMinor) { a, b -> a + b }
                    }
                    TransactionType.TRANSFER -> Unit
                }
            }

            val slices = if (expenseMinor == 0L) emptyList() else expenseByCatMinor.entries
                .sortedByDescending { it.value }
                .map { (catId, amt) ->
                    CategorySlice(
                        category = catId?.let { catById[it] },
                        amount = Money(amt, base),
                        fraction = amt.toFloat() / expenseMinor.toFloat(),
                    )
                }

            val pointDates = (incomeByDate.keys + expenseByDate.keys).sorted()
            val points = pointDates.map { d ->
                DailyPoint(
                    date = d,
                    income = Money(incomeByDate[d] ?: 0L, base),
                    expense = Money(expenseByDate[d] ?: 0L, base),
                )
            }

            AnalyticsUiState(
                range = r,
                from = from,
                to = to,
                baseCurrency = base,
                totalIncome = Money(incomeMinor, base),
                totalExpense = Money(expenseMinor, base),
                expenseByCategory = slices,
                daily = points,
                loading = false,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalyticsUiState())

    fun setRange(r: AnalyticsRange) {
        range.value = r
    }

    private fun rangeBounds(r: AnalyticsRange, today: LocalDate): Pair<LocalDate, LocalDate> = when (r) {
        AnalyticsRange.WEEK -> today.minus(6, DateTimeUnit.DAY) to today
        AnalyticsRange.MONTH -> {
            val start = LocalDate(today.year, today.month, 1)
            start to today
        }
        AnalyticsRange.QUARTER -> today.minus(3, DateTimeUnit.MONTH).plus(1, DateTimeUnit.DAY) to today
        AnalyticsRange.YEAR -> LocalDate(today.year, 1, 1) to today
    }
}
