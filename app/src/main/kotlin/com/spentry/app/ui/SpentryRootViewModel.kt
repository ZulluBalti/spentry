package com.spentry.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spentry.app.data.db.dao.AccountDao
import com.spentry.app.data.settings.SettingsRepository
import com.spentry.app.domain.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class RootUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    // null = still loading. Once known, true/false.
    val needsOnboarding: Boolean? = null,
)

@HiltViewModel
class SpentryRootViewModel @Inject constructor(
    settings: SettingsRepository,
    accountDao: AccountDao,
) : ViewModel() {

    val state: StateFlow<RootUiState> = combine(
        settings.settings,
        accountDao.observeActive(),
    ) { s, accounts ->
        RootUiState(
            themeMode = s.themeMode,
            needsOnboarding = !s.onboardingComplete || accounts.isEmpty(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RootUiState())
}
