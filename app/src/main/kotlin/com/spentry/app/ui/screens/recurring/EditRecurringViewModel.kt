package com.spentry.app.ui.screens.recurring

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spentry.app.data.db.dao.AccountDao
import com.spentry.app.data.db.dao.CategoryDao
import com.spentry.app.data.db.dao.RecurringDao
import com.spentry.app.data.db.entity.AccountEntity
import com.spentry.app.data.db.entity.CategoryEntity
import com.spentry.app.data.db.entity.RecurringRuleEntity
import com.spentry.app.data.settings.SettingsRepository
import com.spentry.app.domain.model.RecurrenceFrequency
import com.spentry.app.domain.model.TransactionType
import com.spentry.app.domain.usecase.todayLocal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import javax.inject.Inject

data class EditRecurringUiState(
    val loading: Boolean = true,
    val id: Long? = null,
    val name: String = "",
    val type: TransactionType = TransactionType.EXPENSE,
    val amountMinor: Long = 0L,
    val currencyCode: String = "USD",
    val accountId: Long? = null,
    val transferToAccountId: Long? = null,
    val categoryId: Long? = null,
    val frequency: RecurrenceFrequency = RecurrenceFrequency.MONTHLY,
    val interval: Int = 1,
    val startDate: LocalDate = todayLocal(),
    val endDate: LocalDate? = null,
    val active: Boolean = true,
    val accounts: List<AccountEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val saved: Boolean = false,
) {
    val canSave: Boolean
        get() = name.isNotBlank() &&
            amountMinor > 0 &&
            accountId != null &&
            (type != TransactionType.TRANSFER || (transferToAccountId != null && transferToAccountId != accountId)) &&
            interval >= 1
}

@HiltViewModel
class EditRecurringViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val recurringDao: RecurringDao,
    private val accountDao: AccountDao,
    private val categoryDao: CategoryDao,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val ruleId: Long? = savedStateHandle.get<String>("id")?.toLongOrNull()
    private val _state = MutableStateFlow(EditRecurringUiState())
    val state: StateFlow<EditRecurringUiState> = _state

    init {
        viewModelScope.launch {
            val accts = accountDao.observeActive().first()
            val cats = categoryDao.observeAll().first()
            val base = settings.settings.first().baseCurrency
            val existing = ruleId?.let { recurringDao.getById(it) }
            _state.value = if (existing != null) {
                EditRecurringUiState(
                    loading = false,
                    id = existing.id,
                    name = existing.name,
                    type = existing.type,
                    amountMinor = existing.amountMinor,
                    currencyCode = existing.currencyCode,
                    accountId = existing.accountId,
                    transferToAccountId = existing.transferToAccountId,
                    categoryId = existing.categoryId,
                    frequency = existing.frequency,
                    interval = existing.interval,
                    startDate = existing.startDate,
                    endDate = existing.endDate,
                    active = existing.active,
                    accounts = accts,
                    categories = cats,
                )
            } else {
                EditRecurringUiState(
                    loading = false,
                    currencyCode = accts.firstOrNull()?.currencyCode ?: base,
                    accountId = accts.firstOrNull()?.id,
                    accounts = accts,
                    categories = cats,
                )
            }
        }
    }

    fun setName(v: String) = _state.update { it.copy(name = v) }
    fun setType(v: TransactionType) = _state.update {
        if (v == TransactionType.TRANSFER) it.copy(type = v, categoryId = null)
        else it.copy(type = v, transferToAccountId = null)
    }
    fun setAmount(minor: Long) = _state.update { it.copy(amountMinor = minor.coerceAtLeast(0L)) }
    fun setCurrency(code: String) = _state.update { it.copy(currencyCode = code) }
    fun setAccount(id: Long) = _state.update {
        val acct = it.accounts.find { a -> a.id == id }
        it.copy(
            accountId = id,
            currencyCode = acct?.currencyCode ?: it.currencyCode,
            transferToAccountId = if (it.transferToAccountId == id) null else it.transferToAccountId,
        )
    }
    fun setTransferTo(id: Long?) = _state.update {
        if (id != null && id == it.accountId) it else it.copy(transferToAccountId = id)
    }
    fun setCategory(id: Long?) = _state.update { it.copy(categoryId = id) }
    fun setFrequency(f: RecurrenceFrequency) = _state.update { it.copy(frequency = f) }
    fun setInterval(i: Int) = _state.update { it.copy(interval = i.coerceAtLeast(1)) }
    fun setStartDate(d: LocalDate) = _state.update { it.copy(startDate = d) }
    fun setEndDate(d: LocalDate?) = _state.update { it.copy(endDate = d) }
    fun setActive(v: Boolean) = _state.update { it.copy(active = v) }

    fun save() {
        val s = _state.value
        val accountId = s.accountId
        if (!s.canSave || accountId == null) return
        viewModelScope.launch {
            val existing = ruleId?.let { recurringDao.getById(it) }
            val entity = RecurringRuleEntity(
                id = s.id ?: 0L,
                name = s.name.trim(),
                type = s.type,
                amountMinor = s.amountMinor,
                currencyCode = s.currencyCode,
                accountId = accountId,
                categoryId = if (s.type == TransactionType.TRANSFER) null else s.categoryId,
                transferToAccountId = if (s.type == TransactionType.TRANSFER) s.transferToAccountId else null,
                notes = existing?.notes,
                frequency = s.frequency,
                interval = s.interval,
                startDate = s.startDate,
                endDate = s.endDate,
                nextRunDate = existing?.nextRunDate ?: s.startDate,
                lastRunDate = existing?.lastRunDate,
                occurrencesRemaining = existing?.occurrencesRemaining,
                active = s.active,
            )
            recurringDao.upsert(entity)
            _state.update { it.copy(saved = true) }
        }
    }

    fun delete() {
        val id = _state.value.id ?: return
        viewModelScope.launch {
            recurringDao.delete(id)
            _state.update { it.copy(saved = true) }
        }
    }
}
