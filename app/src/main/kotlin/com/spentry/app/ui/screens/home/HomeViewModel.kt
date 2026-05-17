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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.LocalDate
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

    private val todayFlow: Flow<LocalDate> = flow {
        var last = todayLocal()
        emit(last)
        while (true) {
            delay(60_000L)
            val current = todayLocal()
            if (current != last) {
                last = current
                emit(current)
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<HomeUiState> = todayFlow.flatMapLatest { today ->
        val monthStart = LocalDate(today.year, today.month, 1)
        combine(
            settings.settings,
            accountDao.observeWithBalances(),
            transactionDao.observeRecent(20),
            categoryDao.observeAll(),
            transactionDao.observeBetween(monthStart, today),
        ) { settings, accounts, recent, categories, monthTx ->
        val base = settings.baseCurrency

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

        var totalMinor = 0L
        for (a in accounts.filterNot { it.archived }) {
            val converted = converter.convert(Money(a.balanceMinor, a.currencyCode), base)
            totalMinor += converted.amountMinor
        }

        var incomeMinor = 0L
        var expenseMinor = 0L
        for (tx in monthTx) {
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
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())
}
