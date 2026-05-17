package com.spentry.app.ui.screens.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spentry.app.core.money.Money
import com.spentry.app.data.db.dao.AccountDao
import com.spentry.app.data.db.dao.CategoryDao
import com.spentry.app.data.db.dao.TransactionDao
import com.spentry.app.data.db.entity.CategoryEntity
import com.spentry.app.data.db.entity.TransactionEntity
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
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import javax.inject.Inject

data class DayCell(
    val date: LocalDate,
    val inMonth: Boolean,
    val isToday: Boolean,
    val incomeMinor: Long,
    val expenseMinor: Long,
) {
    val hasActivity: Boolean get() = incomeMinor > 0L || expenseMinor > 0L
    val netMinor: Long get() = incomeMinor - expenseMinor
}

data class CalendarTxRow(
    val tx: TransactionEntity,
    val category: CategoryEntity?,
    val accountName: String,
)

data class CalendarUiState(
    val visibleMonth: LocalDate = LocalDate(todayLocal().year, todayLocal().month, 1),
    val today: LocalDate = todayLocal(),
    val firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    val weekdayHeaders: List<String> = listOf("M", "T", "W", "T", "F", "S", "S"),
    val cells: List<DayCell> = emptyList(),
    val monthIncome: Money = Money.zero("USD"),
    val monthExpense: Money = Money.zero("USD"),
    val baseCurrency: String = "USD",
    val selectedDate: LocalDate = todayLocal(),
    val selectedRows: List<CalendarTxRow> = emptyList(),
    val loading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val transactionDao: TransactionDao,
    private val categoryDao: CategoryDao,
    private val accountDao: AccountDao,
    private val settings: SettingsRepository,
    private val converter: CurrencyConverter,
) : ViewModel() {

    private val visibleMonth = MutableStateFlow(monthStart(todayLocal()))
    private val selectedDate = MutableStateFlow(todayLocal())

    val state: StateFlow<CalendarUiState> = visibleMonth.flatMapLatest { month ->
        val gridStart = gridStartFor(month, DayOfWeek.MONDAY)
        val gridEndExclusive = gridStart.plus(42, DateTimeUnit.DAY)
        val gridEndInclusive = gridEndExclusive.minus(1, DateTimeUnit.DAY)
        combine(
            settings.settings,
            transactionDao.observeBetween(gridStart, gridEndInclusive),
            categoryDao.observeAll(),
            accountDao.observeAll(),
            selectedDate,
        ) { s, txs, categories, accounts, selected ->
            val fdow = isoToDayOfWeek(s.firstDayOfWeek)
            val today = todayLocal()
            val realGridStart = gridStartFor(month, fdow)
            val nextMonth = month.plus(1, DateTimeUnit.MONTH)

            val perDayIncome = HashMap<LocalDate, Long>(42)
            val perDayExpense = HashMap<LocalDate, Long>(42)
            var monthIncomeMinor = 0L
            var monthExpenseMinor = 0L

            for (tx in txs) {
                if (tx.type == TransactionType.TRANSFER) continue
                val converted = converter.convert(Money(tx.amountMinor, tx.currencyCode), s.baseCurrency)
                when (tx.type) {
                    TransactionType.INCOME -> {
                        perDayIncome.merge(tx.date, converted.amountMinor) { a, b -> a + b }
                        if (tx.date >= month && tx.date < nextMonth) monthIncomeMinor += converted.amountMinor
                    }
                    TransactionType.EXPENSE -> {
                        perDayExpense.merge(tx.date, converted.amountMinor) { a, b -> a + b }
                        if (tx.date >= month && tx.date < nextMonth) monthExpenseMinor += converted.amountMinor
                    }
                    TransactionType.TRANSFER -> Unit
                }
            }

            val cells = (0 until 42).map { i ->
                val date = realGridStart.plus(i, DateTimeUnit.DAY)
                DayCell(
                    date = date,
                    inMonth = date >= month && date < nextMonth,
                    isToday = date == today,
                    incomeMinor = perDayIncome[date] ?: 0L,
                    expenseMinor = perDayExpense[date] ?: 0L,
                )
            }

            val accountById = accounts.associate { it.id to it.name }
            val categoryById = categories.associateBy { it.id }
            val selectedRows = txs
                .filter { it.date == selected }
                .map { tx ->
                    CalendarTxRow(
                        tx = tx,
                        category = tx.categoryId?.let { categoryById[it] },
                        accountName = accountById[tx.accountId] ?: "",
                    )
                }

            CalendarUiState(
                visibleMonth = month,
                today = today,
                firstDayOfWeek = fdow,
                weekdayHeaders = weekdayHeadersFor(fdow),
                cells = cells,
                monthIncome = Money(monthIncomeMinor, s.baseCurrency),
                monthExpense = Money(monthExpenseMinor, s.baseCurrency),
                baseCurrency = s.baseCurrency,
                selectedDate = selected,
                selectedRows = selectedRows,
                loading = false,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarUiState())

    fun showPreviousMonth() {
        visibleMonth.value = visibleMonth.value.minus(1, DateTimeUnit.MONTH)
    }

    fun showNextMonth() {
        visibleMonth.value = visibleMonth.value.plus(1, DateTimeUnit.MONTH)
    }

    fun jumpToToday() {
        val today = todayLocal()
        visibleMonth.value = monthStart(today)
        selectedDate.value = today
    }

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
        val ms = monthStart(date)
        if (ms != visibleMonth.value) visibleMonth.value = ms
    }

    private fun monthStart(d: LocalDate) = LocalDate(d.year, d.month, 1)

    private fun gridStartFor(monthFirst: LocalDate, firstDayOfWeek: DayOfWeek): LocalDate {
        val offset = ((monthFirst.dayOfWeek.ordinal - firstDayOfWeek.ordinal) + 7) % 7
        return monthFirst.minus(offset, DateTimeUnit.DAY)
    }

    private fun isoToDayOfWeek(iso: Int): DayOfWeek = when (iso.coerceIn(1, 7)) {
        1 -> DayOfWeek.MONDAY
        2 -> DayOfWeek.TUESDAY
        3 -> DayOfWeek.WEDNESDAY
        4 -> DayOfWeek.THURSDAY
        5 -> DayOfWeek.FRIDAY
        6 -> DayOfWeek.SATURDAY
        else -> DayOfWeek.SUNDAY
    }

    private fun weekdayHeadersFor(firstDayOfWeek: DayOfWeek): List<String> {
        val names = listOf("M", "T", "W", "T", "F", "S", "S")
        val start = firstDayOfWeek.ordinal
        return (0 until 7).map { names[(start + it) % 7] }
    }
}
