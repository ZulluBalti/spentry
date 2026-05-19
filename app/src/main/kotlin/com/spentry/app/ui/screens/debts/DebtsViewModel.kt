package com.spentry.app.ui.screens.debts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spentry.app.data.db.dao.CurrencyDao
import com.spentry.app.data.db.dao.DebtDao
import com.spentry.app.data.db.entity.CurrencyEntity
import com.spentry.app.data.db.entity.DebtEntity
import com.spentry.app.data.settings.SettingsRepository
import com.spentry.app.domain.model.DebtDirection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import javax.inject.Inject

data class DebtsUiState(val debts: List<DebtEntity> = emptyList())

@HiltViewModel
class DebtsViewModel @Inject constructor(
    private val debtDao: DebtDao,
) : ViewModel() {
    val state: StateFlow<DebtsUiState> = debtDao.observeAll()
        .map { DebtsUiState(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DebtsUiState())

    fun recordPayment(debtId: Long, amountMinor: Long) {
        if (amountMinor <= 0L) return
        viewModelScope.launch {
            val debt = debtDao.getById(debtId) ?: return@launch
            val newPaid = (debt.paidAmountMinor + amountMinor).coerceAtMost(debt.totalAmountMinor)
            debtDao.upsert(
                debt.copy(
                    paidAmountMinor = newPaid,
                    settled = debt.settled || newPaid >= debt.totalAmountMinor,
                ),
            )
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { debtDao.delete(id) }
    }
}

data class EditDebtUiState(
    val loading: Boolean = true,
    val id: Long? = null,
    val personName: String = "",
    val direction: DebtDirection = DebtDirection.OWED_TO_ME,
    val totalAmountMinor: Long = 0L,
    val paidAmountMinor: Long = 0L,
    val currencyCode: String = "USD",
    val dueDate: LocalDate? = null,
    val notes: String = "",
    val settled: Boolean = false,
    val currencies: List<CurrencyEntity> = emptyList(),
    val saved: Boolean = false,
) {
    val canSave: Boolean get() = personName.isNotBlank() && totalAmountMinor > 0
}

@HiltViewModel
class EditDebtViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val debtDao: DebtDao,
    private val currencyDao: CurrencyDao,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val id: Long? = savedStateHandle.get<String>("id")?.toLongOrNull()
    private val _state = MutableStateFlow(EditDebtUiState())
    val state: StateFlow<EditDebtUiState> = _state

    init {
        viewModelScope.launch {
            val curs = currencyDao.observeEnabled().first()
            val base = settings.settings.first().baseCurrency
            val existing = id?.let { debtDao.getById(it) }
            _state.value = if (existing != null) {
                EditDebtUiState(
                    loading = false,
                    id = existing.id,
                    personName = existing.personName,
                    direction = existing.direction,
                    totalAmountMinor = existing.totalAmountMinor,
                    paidAmountMinor = existing.paidAmountMinor,
                    currencyCode = existing.currencyCode,
                    dueDate = existing.dueDate,
                    notes = existing.notes.orEmpty(),
                    settled = existing.settled,
                    currencies = curs,
                )
            } else {
                EditDebtUiState(loading = false, currencyCode = base, currencies = curs)
            }
        }
    }

    fun setName(v: String) = _state.update { it.copy(personName = v) }
    fun setDirection(d: DebtDirection) = _state.update { it.copy(direction = d) }
    fun setTotal(minor: Long) = _state.update { it.copy(totalAmountMinor = minor) }
    fun setPaid(minor: Long) = _state.update { it.copy(paidAmountMinor = minor) }
    fun setCurrency(c: String) = _state.update { it.copy(currencyCode = c) }
    fun setNotes(v: String) = _state.update { it.copy(notes = v) }
    fun setSettled(v: Boolean) = _state.update { it.copy(settled = v) }

    fun save() {
        val s = _state.value
        if (!s.canSave) return
        viewModelScope.launch {
            val entity = DebtEntity(
                id = s.id ?: 0L,
                personName = s.personName.trim(),
                direction = s.direction,
                totalAmountMinor = s.totalAmountMinor,
                paidAmountMinor = s.paidAmountMinor,
                currencyCode = s.currencyCode,
                dueDate = s.dueDate,
                notes = s.notes.ifBlank { null },
                settled = s.settled || s.paidAmountMinor >= s.totalAmountMinor,
            )
            debtDao.upsert(entity)
            _state.update { it.copy(saved = true) }
        }
    }

    fun delete() {
        val id = _state.value.id ?: return
        viewModelScope.launch {
            debtDao.delete(id)
            _state.update { it.copy(saved = true) }
        }
    }
}
