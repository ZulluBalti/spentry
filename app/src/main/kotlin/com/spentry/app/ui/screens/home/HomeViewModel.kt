package com.spentry.app.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spentry.app.core.money.Money
import com.spentry.app.data.db.dao.AccountDao
import com.spentry.app.data.db.dao.AccountWithBalance
import com.spentry.app.data.db.dao.CategoryDao
import com.spentry.app.data.db.dao.TransactionDao
import com.spentry.app.data.db.entity.CategoryEntity
import com.spentry.app.data.db.entity.TransactionEntity
import com.spentry.app.data.settings.SettingsRepository
import com.spentry.app.domain.currency.CurrencyConverter
import com.spentry.app.domain.model.TransactionType
import com.spentry.app.domain.usecase.todayLocal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import javax.inject.Inject

data class HomeUiState(
    val loading: Boolean = true,
    val baseCurrency: String = "USD",
    val totalBalance: Money = Money.zero("USD"),
    val accounts: List<AccountWithBalance> = emptyList(),
    val monthIncome: Money = Money.zero("USD"),
    val monthExpense: Money = Money.zero("USD"),
    val recent: List<TransactionRow> = emptyList(),
    val needsOnboarding: Boolean = false,
)

data class TransactionRow(
    val tx: TransactionEntity,
    val category: CategoryEntity?,
    val accountName: String,
    val transferToName: String?,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val accountDao: AccountDao,
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
    private val settings: SettingsRepository,
    private val converter: CurrencyConverter,
) : ViewModel() {

    val state: StateFlow<HomeUiState> = combine(
        settings.settings,
        accountDao.observeWithBalances(),
        transactionDao.observeRecent(20),
        categoryDao.observeAll(),
    ) { settings, accounts, recent, categories ->
        val base = settings.baseCurrency
        val today = todayLocal()
        val monthStart = LocalDate(today.year, today.month, 1)
        val txByMonth = recent.filter { it.date >= monthStart }

        val accountNameById = accounts.associate { it.id to it.name }
        val categoryById = categories.associateBy { it.id }
        val rows = recent.map { tx ->
            TransactionRow(
                tx = tx,
                category = tx.categoryId?.let { categoryById[it] },
                accountName = accountNameById[tx.accountId] ?: "",
                transferToName = tx.transferToAccountId?.let { accountNameById[it] },
            )
        }

        // Total balance: convert each account balance to base.
        var totalMinor = 0L
        for (a in accounts.filterNot { it.archived }) {
            val converted = converter.convert(
                Money(a.balanceMinor, a.currencyCode),
                base,
            )
            totalMinor += converted.amountMinor
        }

        var incomeMinor = 0L
        var expenseMinor = 0L
        for (tx in txByMonth) {
            val converted = converter.convert(Money(tx.amountMinor, tx.currencyCode), base)
            when (tx.type) {
                TransactionType.INCOME -> incomeMinor += converted.amountMinor
                TransactionType.EXPENSE -> expenseMinor += converted.amountMinor
                TransactionType.TRANSFER -> Unit
            }
        }

        HomeUiState(
            loading = false,
            baseCurrency = base,
            totalBalance = Money(totalMinor, base),
            accounts = accounts.filterNot { it.archived },
            monthIncome = Money(incomeMinor, base),
            monthExpense = Money(expenseMinor, base),
            recent = rows,
            needsOnboarding = !settings.onboardingComplete || accounts.none { !it.archived },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())
}
