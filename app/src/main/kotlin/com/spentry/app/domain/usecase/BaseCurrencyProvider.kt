package com.spentry.app.domain.usecase

import com.spentry.app.data.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class BaseCurrencyProvider @Inject constructor(
    private val settings: SettingsRepository,
) {
    suspend fun current(): String = settings.settings.first().baseCurrency
}
