package com.spentry.app.data.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.spentry.app.domain.model.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsStore by preferencesDataStore(name = "spentry_settings")

data class AppSettings(
    val baseCurrency: String = "USD",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val firstDayOfWeek: Int = 1, // ISO: 1 = Monday
    val onboardingComplete: Boolean = false,
    val autoBackupUri: String? = null,
    val lastAutoBackupEpochMillis: Long? = null,
)

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val BaseCurrency = stringPreferencesKey("base_currency")
        val Theme = stringPreferencesKey("theme")
        val FirstDayOfWeek = intPreferencesKey("first_day_of_week")
        val OnboardingComplete = booleanPreferencesKey("onboarding_complete")
        val AutoBackupUri = stringPreferencesKey("auto_backup_uri")
        val LastAutoBackupEpochMillis = longPreferencesKey("last_auto_backup_epoch_millis")
    }

    val settings: Flow<AppSettings> = context.settingsStore.data.map { prefs ->
        AppSettings(
            baseCurrency = prefs[Keys.BaseCurrency] ?: "USD",
            themeMode = prefs[Keys.Theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            firstDayOfWeek = prefs[Keys.FirstDayOfWeek] ?: 1,
            onboardingComplete = prefs[Keys.OnboardingComplete] ?: false,
            autoBackupUri = prefs[Keys.AutoBackupUri],
            lastAutoBackupEpochMillis = prefs[Keys.LastAutoBackupEpochMillis],
        )
    }

    suspend fun setBaseCurrency(code: String) {
        context.settingsStore.edit { it[Keys.BaseCurrency] = code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsStore.edit { it[Keys.Theme] = mode.name }
    }

    suspend fun setFirstDayOfWeek(day: Int) {
        context.settingsStore.edit { it[Keys.FirstDayOfWeek] = day }
    }

    suspend fun setOnboardingComplete(done: Boolean) {
        context.settingsStore.edit { it[Keys.OnboardingComplete] = done }
    }

    suspend fun setAutoBackupUri(uri: String?) {
        context.settingsStore.edit { prefs ->
            if (uri == null) prefs.remove(Keys.AutoBackupUri) else prefs[Keys.AutoBackupUri] = uri
        }
    }

    suspend fun setLastAutoBackupEpochMillis(millis: Long?) {
        context.settingsStore.edit { prefs ->
            if (millis == null) prefs.remove(Keys.LastAutoBackupEpochMillis)
            else prefs[Keys.LastAutoBackupEpochMillis] = millis
        }
    }
}
