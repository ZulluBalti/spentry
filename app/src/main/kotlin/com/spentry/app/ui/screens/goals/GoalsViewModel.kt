package com.spentry.app.ui.screens.goals

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spentry.app.data.db.dao.CurrencyDao
import com.spentry.app.data.db.dao.GoalDao
import com.spentry.app.data.db.entity.CurrencyEntity
import com.spentry.app.data.db.entity.GoalEntity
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
import kotlinx.datetime.LocalDate
import javax.inject.Inject

data class GoalsUiState(val goals: List<GoalEntity> = emptyList())

@HiltViewModel
class GoalsViewModel @Inject constructor(
    private val goalDao: GoalDao,
) : ViewModel() {
    val state: StateFlow<GoalsUiState> = goalDao.observeActive()
        .map { GoalsUiState(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GoalsUiState())

    fun contribute(goalId: Long, amountMinor: Long) {
        if (amountMinor <= 0L) return
        viewModelScope.launch {
            val goal = goalDao.getById(goalId) ?: return@launch
            val newSaved = (goal.savedAmountMinor + amountMinor).coerceAtLeast(0L)
            goalDao.upsert(goal.copy(savedAmountMinor = newSaved))
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { goalDao.delete(id) }
    }
}

data class EditGoalUiState(
    val loading: Boolean = true,
    val id: Long? = null,
    val name: String = "",
    val icon: String = "Savings",
    val colorArgb: Int = 0xFF3DDC97.toInt(),
    val targetAmountMinor: Long = 0L,
    val savedAmountMinor: Long = 0L,
    val currencyCode: String = "USD",
    val deadline: LocalDate? = null,
    val notes: String = "",
    val currencies: List<CurrencyEntity> = emptyList(),
    val saved: Boolean = false,
) {
    val canSave: Boolean get() = name.isNotBlank() && targetAmountMinor > 0
    val progress: Float
        get() = if (targetAmountMinor <= 0L) 0f
        else (savedAmountMinor.toFloat() / targetAmountMinor.toFloat()).coerceIn(0f, 1f)
}

@HiltViewModel
class EditGoalViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val goalDao: GoalDao,
    private val currencyDao: CurrencyDao,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val id: Long? = savedStateHandle.get<String>("id")?.toLongOrNull()
    private val _state = MutableStateFlow(EditGoalUiState())
    val state: StateFlow<EditGoalUiState> = _state

    init {
        viewModelScope.launch {
            val curs = currencyDao.observeEnabled().first()
            val base = settings.settings.first().baseCurrency
            val existing = id?.let { goalDao.getById(it) }
            _state.value = if (existing != null) {
                EditGoalUiState(
                    loading = false,
                    id = existing.id,
                    name = existing.name,
                    icon = existing.icon,
                    colorArgb = existing.colorArgb,
                    targetAmountMinor = existing.targetAmountMinor,
                    savedAmountMinor = existing.savedAmountMinor,
                    currencyCode = existing.currencyCode,
                    deadline = existing.deadline,
                    notes = existing.notes.orEmpty(),
                    currencies = curs,
                )
            } else {
                EditGoalUiState(loading = false, currencyCode = base, currencies = curs)
            }
        }
    }

    fun setName(v: String) = _state.update { it.copy(name = v) }
    fun setIcon(v: String) = _state.update { it.copy(icon = v) }
    fun setColor(v: Int) = _state.update { it.copy(colorArgb = v) }
    fun setTarget(minor: Long) = _state.update { it.copy(targetAmountMinor = minor) }
    fun setSaved(minor: Long) = _state.update { it.copy(savedAmountMinor = minor) }
    fun setCurrency(c: String) = _state.update { it.copy(currencyCode = c) }
    fun setDeadline(d: LocalDate?) = _state.update { it.copy(deadline = d) }
    fun setNotes(v: String) = _state.update { it.copy(notes = v) }

    fun save() {
        val s = _state.value
        if (!s.canSave) return
        viewModelScope.launch {
            val entity = GoalEntity(
                id = s.id ?: 0L,
                name = s.name.trim(),
                icon = s.icon,
                colorArgb = s.colorArgb,
                targetAmountMinor = s.targetAmountMinor,
                savedAmountMinor = s.savedAmountMinor,
                currencyCode = s.currencyCode,
                deadline = s.deadline,
                notes = s.notes.ifBlank { null },
            )
            goalDao.upsert(entity)
            _state.update { it.copy(saved = true) }
        }
    }

    fun delete() {
        val id = _state.value.id ?: return
        viewModelScope.launch {
            goalDao.delete(id)
            _state.update { it.copy(saved = true) }
        }
    }
}
