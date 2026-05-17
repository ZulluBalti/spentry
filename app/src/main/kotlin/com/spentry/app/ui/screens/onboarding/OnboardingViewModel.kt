package com.spentry.app.ui.screens.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spentry.app.data.db.dao.AccountDao
import com.spentry.app.data.db.dao.CurrencyDao
import com.spentry.app.data.db.entity.AccountEntity
import com.spentry.app.data.db.entity.CurrencyEntity
import com.spentry.app.data.settings.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnboardingUiState(
    val currencies: List<CurrencyEntity> = emptyList(),
    val baseCurrency: String = "USD",
    val accountName: String = "Cash",
    val initialBalanceMinor: Long = 0L,
    val done: Boolean = false,
    val error: String? = null,
) {
    val canFinish: Boolean get() = accountName.isNotBlank()
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val accountDao: AccountDao,
    private val currencyDao: CurrencyDao,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingUiState())
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val curs = currencyDao.observeEnabled().first()
            val base = settings.settings.first().baseCurrency
            _state.update { it.copy(currencies = curs, baseCurrency = base) }
        }
    }

    fun setBaseCurrency(code: String) = _state.update { it.copy(baseCurrency = code) }
    fun setAccountName(name: String) = _state.update { it.copy(accountName = name) }
    fun setInitialBalance(minor: Long) = _state.update { it.copy(initialBalanceMinor = minor) }

    fun finish() {
        val s = _state.value
        if (!s.canFinish) return
        viewModelScope.launch {
            runCatching {
                accountDao.upsert(
                    AccountEntity(
                        name = s.accountName.trim(),
                        icon = "Wallet",
                        colorArgb = 0xFF7C5CFF.toInt(),
                        currencyCode = s.baseCurrency,
                        initialBalanceMinor = s.initialBalanceMinor,
                    )
                )
                settings.setBaseCurrency(s.baseCurrency)
                settings.setOnboardingComplete(true)
            }.fold(
                onSuccess = { _state.update { it.copy(done = true, error = null) } },
                onFailure = { e -> _state.update { it.copy(error = e.message ?: "Couldn't finish setup") } },
            )
        }
    }

    fun consumeError() = _state.update { it.copy(error = null) }
}
