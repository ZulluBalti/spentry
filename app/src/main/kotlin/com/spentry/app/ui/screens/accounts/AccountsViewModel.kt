package com.spentry.app.ui.screens.accounts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spentry.app.data.db.dao.AccountDao
import com.spentry.app.data.db.dao.AccountWithBalance
import com.spentry.app.data.db.dao.CurrencyDao
import com.spentry.app.data.db.entity.AccountEntity
import com.spentry.app.data.db.entity.CurrencyEntity
import com.spentry.app.data.settings.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AccountsUiState(
    val accounts: List<AccountWithBalance> = emptyList(),
)

@HiltViewModel
class AccountsViewModel @Inject constructor(
    private val accountDao: AccountDao,
) : ViewModel() {
    val state: StateFlow<AccountsUiState> = accountDao.observeWithBalances()
        .map { AccountsUiState(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AccountsUiState())

    fun toggleArchived(id: Long, archived: Boolean) {
        viewModelScope.launch { accountDao.setArchived(id, archived) }
    }

    fun moveUp(id: Long) = swap(id, -1)
    fun moveDown(id: Long) = swap(id, +1)

    private fun swap(id: Long, delta: Int) {
        val active = state.value.accounts.filter { !it.archived }
        val idx = active.indexOfFirst { it.id == id }
        val target = idx + delta
        if (idx < 0 || target !in active.indices) return
        val reordered = active.toMutableList().apply {
            val tmp = this[idx]
            this[idx] = this[target]
            this[target] = tmp
        }
        viewModelScope.launch {
            reordered.forEachIndexed { i, acc ->
                if (acc.sortOrder != i) accountDao.setSortOrder(acc.id, i)
            }
        }
    }
}

data class EditAccountUiState(
    val loading: Boolean = true,
    val id: Long? = null,
    val name: String = "",
    val icon: String = "Wallet",
    val colorArgb: Int = 0xFF7C5CFF.toInt(),
    val currencyCode: String = "USD",
    val initialBalanceMinor: Long = 0L,
    val currencies: List<CurrencyEntity> = emptyList(),
    val saved: Boolean = false,
    val error: String? = null,
) {
    val canSave: Boolean get() = name.isNotBlank()
}

@HiltViewModel
class EditAccountViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val accountDao: AccountDao,
    private val currencyDao: CurrencyDao,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val id: Long? = savedStateHandle.get<String>("id")?.toLongOrNull()
    private val _state = MutableStateFlow(EditAccountUiState())
    val state: StateFlow<EditAccountUiState> = _state

    init {
        viewModelScope.launch {
            val curs = currencyDao.observeEnabled().first()
            val base = settings.settings.first().baseCurrency
            val existing = id?.let { accountDao.getById(it) }
            _state.value = if (existing != null) {
                EditAccountUiState(
                    loading = false,
                    id = existing.id,
                    name = existing.name,
                    icon = existing.icon,
                    colorArgb = existing.colorArgb,
                    currencyCode = existing.currencyCode,
                    initialBalanceMinor = existing.initialBalanceMinor,
                    currencies = curs,
                )
            } else {
                EditAccountUiState(loading = false, currencyCode = base, currencies = curs)
            }
        }
    }

    fun setName(name: String) = _state.update { it.copy(name = name) }
    fun setIcon(icon: String) = _state.update { it.copy(icon = icon) }
    fun setColor(c: Int) = _state.update { it.copy(colorArgb = c) }
    fun setCurrency(c: String) = _state.update { it.copy(currencyCode = c) }
    fun setInitialBalance(minor: Long) = _state.update { it.copy(initialBalanceMinor = minor) }

    fun save() {
        val s = _state.value
        if (!s.canSave) return
        viewModelScope.launch {
            val entity = AccountEntity(
                id = s.id ?: 0L,
                name = s.name.trim(),
                icon = s.icon,
                colorArgb = s.colorArgb,
                currencyCode = s.currencyCode,
                initialBalanceMinor = s.initialBalanceMinor,
            )
            runCatching { accountDao.upsert(entity) }
                .onSuccess { _state.update { it.copy(saved = true) } }
                .onFailure { e -> _state.update { it.copy(error = e.message) } }
        }
    }

    fun delete() {
        val id = _state.value.id ?: return
        viewModelScope.launch {
            accountDao.delete(id)
            _state.update { it.copy(saved = true) }
        }
    }
}
