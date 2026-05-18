package com.spentry.app.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spentry.app.data.db.dao.CurrencyDao
import com.spentry.app.data.db.dao.FxRateDao
import com.spentry.app.data.db.entity.CurrencyEntity
import com.spentry.app.data.db.entity.FxRateEntity
import com.spentry.app.data.settings.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FxRateRow(
    val quote: CurrencyEntity,
    val rate: Double,
    val userOverride: Boolean,
    val updatedAt: Long,
)

data class FxRatesUiState(
    val baseCode: String = "USD",
    val currencies: List<CurrencyEntity> = emptyList(),
    val rows: List<FxRateRow> = emptyList(),
)

@HiltViewModel
class FxRatesViewModel @Inject constructor(
    private val fxRateDao: FxRateDao,
    private val currencyDao: CurrencyDao,
    settings: SettingsRepository,
) : ViewModel() {

    private val baseFlow = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            baseFlow.value = settings.settings.first().baseCurrency
        }
    }

    fun setBase(code: String) = baseFlow.update { code }

    val state: StateFlow<FxRatesUiState> = combine(
        currencyDao.observeEnabled(),
        fxRateDao.observeAll(),
        baseFlow,
    ) { currencies, rates, base ->
        val resolvedBase = base ?: currencies.firstOrNull()?.code ?: "USD"
        val byQuote = rates.filter { it.baseCode == resolvedBase }
            .associateBy { it.quoteCode }
        val rows = currencies
            .filter { it.code != resolvedBase }
            .mapNotNull { quote ->
                val r = byQuote[quote.code] ?: return@mapNotNull null
                FxRateRow(
                    quote = quote,
                    rate = r.rate,
                    userOverride = r.userOverride,
                    updatedAt = r.updatedAt,
                )
            }
        FxRatesUiState(baseCode = resolvedBase, currencies = currencies, rows = rows)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FxRatesUiState())

    fun setRate(quoteCode: String, newRate: Double) {
        if (newRate <= 0.0 || !newRate.isFinite()) return
        val base = state.value.baseCode
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            fxRateDao.upsert(
                FxRateEntity(
                    baseCode = base,
                    quoteCode = quoteCode,
                    rate = newRate,
                    updatedAt = now,
                    userOverride = true,
                ),
            )
            // Mirror the inverse so the reverse lookup matches and stays consistent.
            fxRateDao.upsert(
                FxRateEntity(
                    baseCode = quoteCode,
                    quoteCode = base,
                    rate = 1.0 / newRate,
                    updatedAt = now,
                    userOverride = true,
                ),
            )
        }
    }
}
