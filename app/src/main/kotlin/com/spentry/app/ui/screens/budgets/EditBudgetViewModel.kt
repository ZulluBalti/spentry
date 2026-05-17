package com.spentry.app.ui.screens.budgets

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spentry.app.data.db.dao.BudgetDao
import com.spentry.app.data.db.dao.CategoryDao
import com.spentry.app.data.db.dao.CurrencyDao
import com.spentry.app.data.db.entity.BudgetEntity
import com.spentry.app.data.db.entity.CategoryEntity
import com.spentry.app.data.db.entity.CurrencyEntity
import com.spentry.app.data.settings.SettingsRepository
import com.spentry.app.domain.model.BudgetPeriod
import com.spentry.app.domain.model.CategoryKind
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import javax.inject.Inject

data class EditBudgetUiState(
    val loading: Boolean = true,
    val id: Long? = null,
    val categoryId: Long? = null, // null = All expenses
    val period: BudgetPeriod = BudgetPeriod.MONTHLY,
    val amountMinor: Long = 0L,
    val currencyCode: String = "USD",
    val startDate: LocalDate = today(),
    val rollover: Boolean = false,
    val categories: List<CategoryEntity> = emptyList(),
    val currencies: List<CurrencyEntity> = emptyList(),
    val saved: Boolean = false,
) {
    val canSave: Boolean get() = amountMinor > 0
}

private fun today(): LocalDate =
    Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

@HiltViewModel
class EditBudgetViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val budgetDao: BudgetDao,
    private val categoryDao: CategoryDao,
    private val currencyDao: CurrencyDao,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val id: Long? = savedStateHandle.get<String>("id")?.toLongOrNull()
    private val _state = MutableStateFlow(EditBudgetUiState())
    val state: StateFlow<EditBudgetUiState> = _state

    init {
        viewModelScope.launch {
            val cats = categoryDao.observeByKind(CategoryKind.EXPENSE).first()
            val curs = currencyDao.observeEnabled().first()
            val base = settings.settings.first().baseCurrency
            val existing = id?.let { budgetDao.getById(it) }
            _state.value = if (existing != null) {
                EditBudgetUiState(
                    loading = false,
                    id = existing.id,
                    categoryId = existing.categoryId,
                    period = existing.period,
                    amountMinor = existing.amountMinor,
                    currencyCode = existing.currencyCode,
                    startDate = existing.startDate,
                    rollover = existing.rollover,
                    categories = cats,
                    currencies = curs,
                )
            } else {
                EditBudgetUiState(
                    loading = false,
                    currencyCode = base,
                    categories = cats,
                    currencies = curs,
                )
            }
        }
    }

    fun setCategory(id: Long?) = _state.update { it.copy(categoryId = id) }
    fun setPeriod(p: BudgetPeriod) = _state.update { it.copy(period = p) }
    fun setAmount(minor: Long) = _state.update { it.copy(amountMinor = minor) }
    fun setCurrency(code: String) = _state.update { it.copy(currencyCode = code) }
    fun setStartDate(d: LocalDate) = _state.update { it.copy(startDate = d) }
    fun setRollover(v: Boolean) = _state.update { it.copy(rollover = v) }

    fun save() {
        val s = _state.value
        if (!s.canSave) return
        viewModelScope.launch {
            val entity = BudgetEntity(
                id = s.id ?: 0L,
                categoryId = s.categoryId,
                period = s.period,
                amountMinor = s.amountMinor,
                currencyCode = s.currencyCode,
                startDate = s.startDate,
                rollover = s.rollover,
            )
            budgetDao.upsert(entity)
            _state.update { it.copy(saved = true) }
        }
    }

    fun delete() {
        val id = _state.value.id ?: return
        viewModelScope.launch {
            budgetDao.delete(id)
            _state.update { it.copy(saved = true) }
        }
    }
}
