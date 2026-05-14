package com.spentry.app.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spentry.app.data.db.dao.CurrencyDao
import com.spentry.app.data.db.entity.CurrencyEntity
import com.spentry.app.data.settings.SettingsRepository
import com.spentry.app.domain.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val baseCurrency: String = "USD",
    val currencies: List<CurrencyEntity> = emptyList(),
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: SettingsRepository,
    currencyDao: CurrencyDao,
) : ViewModel() {

    val state: StateFlow<SettingsUiState> = combine(
        settings.settings,
        currencyDao.observeEnabled(),
    ) { s, currencies ->
        SettingsUiState(s.themeMode, s.baseCurrency, currencies)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    fun setBaseCurrency(code: String) {
        viewModelScope.launch { settings.setBaseCurrency(code) }
    }
}
