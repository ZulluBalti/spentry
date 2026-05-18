package com.spentry.app.ui.screens.categories

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spentry.app.data.db.dao.CategoryDao
import com.spentry.app.data.db.entity.CategoryEntity
import com.spentry.app.domain.model.CategoryKind
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EditCategoryUiState(
    val loading: Boolean = true,
    val id: Long? = null,
    val name: String = "",
    val icon: String = "MoreHoriz",
    val colorArgb: Int = 0xFF7C5CFF.toInt(),
    val kind: CategoryKind = CategoryKind.EXPENSE,
    val archived: Boolean = false,
    val saved: Boolean = false,
) {
    val canSave: Boolean get() = name.isNotBlank()
}

@HiltViewModel
class EditCategoryViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val categoryDao: CategoryDao,
) : ViewModel() {

    private val id: Long? = savedStateHandle.get<String>("id")?.toLongOrNull()
    private val initialKind: CategoryKind = savedStateHandle.get<String>("kind")
        ?.let { runCatching { CategoryKind.valueOf(it) }.getOrNull() }
        ?: CategoryKind.EXPENSE

    private val _state = MutableStateFlow(EditCategoryUiState(kind = initialKind))
    val state: StateFlow<EditCategoryUiState> = _state

    init {
        viewModelScope.launch {
            val existing = id?.let { categoryDao.getById(it) }
            _state.value = if (existing != null) {
                EditCategoryUiState(
                    loading = false,
                    id = existing.id,
                    name = existing.name,
                    icon = existing.icon,
                    colorArgb = existing.colorArgb,
                    kind = existing.kind,
                    archived = existing.archived,
                )
            } else {
                _state.value.copy(loading = false)
            }
        }
    }

    fun setName(name: String) = _state.update { it.copy(name = name) }
    fun setIcon(icon: String) = _state.update { it.copy(icon = icon) }
    fun setColor(c: Int) = _state.update { it.copy(colorArgb = c) }
    fun setKind(k: CategoryKind) = _state.update { it.copy(kind = k) }
    fun setArchived(v: Boolean) = _state.update { it.copy(archived = v) }

    fun save() {
        val s = _state.value
        if (!s.canSave) return
        viewModelScope.launch {
            val entity = CategoryEntity(
                id = s.id ?: 0L,
                name = s.name.trim(),
                icon = s.icon,
                colorArgb = s.colorArgb,
                kind = s.kind,
                archived = s.archived,
            )
            categoryDao.upsert(entity)
            _state.update { it.copy(saved = true) }
        }
    }

    fun delete() {
        val id = _state.value.id ?: return
        viewModelScope.launch {
            categoryDao.delete(id)
            _state.update { it.copy(saved = true) }
        }
    }
}
